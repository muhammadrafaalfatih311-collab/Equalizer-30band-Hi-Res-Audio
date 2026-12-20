import 'dotenv/config';
import express from 'express';
import type { Request, Response } from 'express';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import JSZip from 'jszip';
import { GoogleGenAI } from '@google/genai';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT_DIR = __dirname;
const PORT = Number(process.env.PORT) || 3000;

const ISO_30_BAND_LABELS = [
  '25', '31.5', '40', '50', '63', '80', '100', '125', '160', '200',
  '250', '315', '400', '500', '630', '800', '1k', '1.25k', '1.6k', '2k',
  '2.5k', '3.15k', '4k', '5k', '6.3k', '8k', '10k', '12.5k', '16k', '20k',
];

const ANDROID_SINGLE_FILES = [
  'build.gradle.kts',
  'settings.gradle.kts',
  'gradle.properties',
  'setup-api-key.sh',
  'setup-api-key.bat',
  'sync-readme.sh',
  'sync-readme.bat',
  'README.md',
  '.github/workflows/auto-build-release.yml',
];

const ANDROID_DIRECTORIES = ['app', 'gradle'];

const ANDROID_GITIGNORE_CONTENT = `*.iml
.gradle/
/local.properties
local.properties
/.idea/
.DS_Store
/build/
app/build/
captures/
.externalNativeBuild/
.cxx/
*.jks
*.keystore
*.apk
*.aab
`;

function collectFilesRecursively(baseDir: string, relDir: string, out: string[]): void {
  const absDir = path.join(baseDir, relDir);
  if (!fs.existsSync(absDir)) return;
  const entries = fs.readdirSync(absDir, { withFileTypes: true });
  for (const entry of entries) {
    const relPath = path.posix.join(relDir.replace(/\\/g, '/'), entry.name);
    if (entry.isDirectory()) {
      if (entry.name === 'build' || entry.name === '.gradle') continue;
      collectFilesRecursively(baseDir, relPath, out);
    } else if (entry.isFile()) {
      out.push(relPath);
    }
  }
}

function listAndroidProjectFiles(): Array<{ path: string; content: string; category: string; sizeBytes: number }> {
  const relPaths: string[] = [];

  for (const single of ANDROID_SINGLE_FILES) {
    const abs = path.join(ROOT_DIR, single);
    if (fs.existsSync(abs) && fs.statSync(abs).isFile()) {
      relPaths.push(single);
    }
  }
  for (const dir of ANDROID_DIRECTORIES) {
    collectFilesRecursively(ROOT_DIR, dir, relPaths);
  }

  relPaths.sort((a, b) => a.localeCompare(b));

  const files = relPaths.map((relPath) => {
    const abs = path.join(ROOT_DIR, relPath);
    const content = fs.readFileSync(abs, 'utf8');
    return {
      path: relPath,
      content,
      category: categorizePath(relPath),
      sizeBytes: Buffer.byteLength(content, 'utf8'),
    };
  });

  files.push({
    path: '.gitignore',
    content: ANDROID_GITIGNORE_CONTENT,
    category: 'Automation & CI',
    sizeBytes: Buffer.byteLength(ANDROID_GITIGNORE_CONTENT, 'utf8'),
  });

  return files;
}

function categorizePath(relPath: string): string {
  if (relPath.includes('/dsp/') || relPath.includes('/service/')) return 'DSP Engine & Service';
  if (relPath.includes('/ui/')) return 'Jetpack Compose UI';
  if (relPath.includes('/model/') || relPath.includes('/data/') || relPath.endsWith('MainActivity.kt')) {
    return 'App Core & Models';
  }
  if (relPath.endsWith('.gradle.kts') || relPath.startsWith('gradle') || relPath.endsWith('.xml') || relPath.endsWith('.pro')) {
    return 'Gradle & Manifest';
  }
  return 'Automation & CI';
}

function clamp(num: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, num));
}

function getGeminiClient(): GoogleGenAI | null {
  const apiKey = process.env.GEMINI_API_KEY?.trim();
  if (!apiKey) return null;
  return new GoogleGenAI({
    apiKey,
    httpOptions: { headers: { 'User-Agent': 'aistudio-build' } },
  });
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '1mb' }));

  const aiRateLimit = new Map<string, { count: number; resetAt: number }>();
  const globalRateLimit = {
    count: 0,
    resetAt: Date.now() + 60 * 60 * 1000,
  };

  app.get('/api/android-files', (_req: Request, res: Response) => {
    try {
      const files = listAndroidProjectFiles();
      res.json({
        projectName: 'PRO 30-BAND GLOBAL DSP',
        applicationId: 'com.rafa.pro30banddsp',
        versionName: '1.0.0',
        versionCode: 1,
        compileSdk: 35,
        minSdk: 28,
        targetSdk: 35,
        totalFiles: files.length,
        files,
      });
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Gagal membaca berkas proyek Android.';
      res.status(500).json({ error: message });
    }
  });

  app.get('/api/download-android-project', async (_req: Request, res: Response) => {
    try {
      const zip = new JSZip();
      const rootFolder = zip.folder('PRO-30-BAND-GLOBAL-DSP');
      if (!rootFolder) {
        res.status(500).json({ error: 'Gagal membuat arsip proyek.' });
        return;
      }

      const files = listAndroidProjectFiles();
      for (const file of files) {
        rootFolder.file(file.path, file.content);
      }

      const buffer = await zip.generateAsync({ type: 'nodebuffer', compression: 'DEFLATE' });
      res.setHeader('Content-Type', 'application/zip');
      res.setHeader('Content-Disposition', 'attachment; filename="PRO-30-BAND-GLOBAL-DSP-v1.0.0.zip"');
      res.setHeader('Content-Length', buffer.length);
      res.send(buffer);
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Gagal mengemas arsip ZIP.';
      res.status(500).json({ error: message });
    }
  });

  app.post('/api/ai-eq', async (req: Request, res: Response) => {
    try {
      const rawPrompt = typeof req.body?.prompt === 'string' ? req.body.prompt.trim() : '';
      if (!rawPrompt) {
        res.status(400).json({ error: 'Masukkan deskripsi karakter suara terlebih dahulu.' });
        return;
      }
      if (rawPrompt.length > 500) {
        res.status(400).json({ error: 'Deskripsi maksimal 500 karakter.' });
        return;
      }

      const ai = getGeminiClient();
      if (!ai) {
        res.status(503).json({
          error: 'GEMINI_API_KEY belum tersedia di server. Silakan atur kunci di panel Settings > Secrets untuk mengaktifkan AI Smart EQ.',
        });
        return;
      }

      const now = Date.now();
      const clientIp = req.ip || req.socket.remoteAddress || 'unknown';
      const clientWindowMs = 15 * 60 * 1000;
      const clientLimit = Number(process.env.AI_PROXY_RATE_LIMIT) || 20;
      const globalWindowMs = 60 * 60 * 1000;
      const globalLimit = Number(process.env.AI_PROXY_GLOBAL_RATE_LIMIT) || 100;
      for (const [ip, state] of aiRateLimit) {
        if (state.resetAt <= now) aiRateLimit.delete(ip);
      }

      const clientState = aiRateLimit.get(clientIp);
      if (clientState && clientState.resetAt > now && clientState.count >= clientLimit) {
        res.setHeader('Retry-After', Math.ceil((clientState.resetAt - now) / 1000));
        res.status(429).json({ error: 'Terlalu banyak permintaan AI. Silakan coba lagi nanti.' });
        return;
      }
      if (globalRateLimit.resetAt <= now) {
        globalRateLimit.count = 0;
        globalRateLimit.resetAt = now + globalWindowMs;
      }
      if (globalRateLimit.count >= globalLimit) {
        res.setHeader('Retry-After', Math.ceil((globalRateLimit.resetAt - now) / 1000));
        res.status(429).json({ error: 'Kuota permintaan AI sementara telah tercapai. Silakan coba lagi nanti.' });
        return;
      }

      if (!clientState || clientState.resetAt <= now) {
        aiRateLimit.set(clientIp, { count: 1, resetAt: now + clientWindowMs });
      } else {
        clientState.count += 1;
      }
      globalRateLimit.count += 1;

      const systemInstruction = `Anda adalah Senior Android Audio & Mastering DSP Engineer.
Rancang kurva Equalizer 30-band ISO 1/3 oktaf untuk pita frekuensi berikut (Hz):
${ISO_30_BAND_LABELS.join(', ')}.
Aturan akustik wajib:
- Kembalikan tepat 30 nilai desimal gain dB pada array bandGainsDb (rentang -15.0 hingga +15.0).
- Pastikan transisi antar pita halus dan musikal.
- Turunkan preAmpDb (-12.0 hingga +12.0) untuk mencegah clipping ketika banyak pita diberi boost.
- Setel limiterThresholdDb antara -12.0 dan 0.0 (rekomendasi aman -0.5 hingga -1.5).
- Tulis presetName singkat dan description 1 kalimat dalam Bahasa Indonesia.`;

      const interaction = await ai.interactions.create({
        model: 'gemini-helium',
        system_instruction: systemInstruction,
        input: `Karakter suara yang diinginkan: ${rawPrompt}`,
        store: false,
        response_format: {
          type: 'text',
          mime_type: 'application/json',
          schema: {
            type: 'object',
            properties: {
              presetName: { type: 'string', description: 'Short descriptive preset name.' },
              description: { type: 'string', description: 'One sentence explanation in Indonesian.' },
              bandGainsDb: {
                type: 'array',
                items: { type: 'number' },
                description: 'Exactly 30 numeric dB values from -15.0 to 15.0.',
              },
              preAmpDb: { type: 'number', description: 'Recommended pre-amp gain in dB (-12.0 to 12.0).' },
              limiterThresholdDb: { type: 'number', description: 'Recommended limiter threshold in dB (-12.0 to 0.0).' },
            },
            required: ['presetName', 'description', 'bandGainsDb', 'preAmpDb', 'limiterThresholdDb'],
          },
        },
      });

      const outputText = interaction.output_text?.trim();
      if (!outputText) {
        res.status(502).json({ error: 'Respons AI kosong. Silakan coba lagi.' });
        return;
      }

      const parsed = JSON.parse(outputText) as {
        presetName?: string;
        description?: string;
        bandGainsDb?: number[];
        preAmpDb?: number;
        limiterThresholdDb?: number;
      };

      if (!Array.isArray(parsed.bandGainsDb) || parsed.bandGainsDb.length !== 30) {
        res.status(502).json({ error: 'Format respons AI tidak berisi tepat 30 pita EQ.' });
        return;
      }

      const bandGainsDb = parsed.bandGainsDb.map((v) =>
        Math.round(clamp(Number(v) || 0, -15, 15) * 10) / 10
      );
      const preAmpDb = Math.round(clamp(Number(parsed.preAmpDb) || 0, -12, 12) * 10) / 10;
      const limiterThresholdDb = Math.round(clamp(Number(parsed.limiterThresholdDb) ?? -0.5, -12, 0) * 10) / 10;

      res.json({
        presetName: (parsed.presetName || 'AI Smart Curve').slice(0, 48),
        description: (parsed.description || 'Kurva 30-band hasil optimasi AI.').slice(0, 220),
        bandGainsDb,
        preAmpDb,
        limiterThresholdDb,
      });
    } catch (error) {
      console.error('AI Smart EQ request failed:', error);
      res.status(500).json({ error: 'Gagal memproses permintaan AI Smart EQ.' });
    }
  });

  const isProd = process.env.NODE_ENV === 'production';
  if (!isProd) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(ROOT_DIR, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req: Request, res: Response) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`PRO 30-BAND GLOBAL DSP server running at http://localhost:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
