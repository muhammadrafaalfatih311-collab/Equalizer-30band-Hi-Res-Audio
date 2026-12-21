import { useEffect, useMemo, useState } from 'react';
import { Check, Copy, Download, FileCode2, Search, FolderGit2 } from 'lucide-react';

interface AndroidFileEntry {
  path: string;
  content: string;
  category: string;
  sizeBytes: number;
}

interface AndroidProjectPayload {
  projectName: string;
  applicationId: string;
  versionName: string;
  versionCode: number;
  compileSdk: number;
  minSdk: number;
  targetSdk: number;
  totalFiles: number;
  files: AndroidFileEntry[];
}

const CATEGORIES = [
  'Semua',
  'DSP Engine & Service',
  'Jetpack Compose UI',
  'App Core & Models',
  'Gradle & Manifest',
  'Automation & CI',
];

export function AndroidProjectExplorer() {
  const [payload, setPayload] = useState<AndroidProjectPayload | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedPath, setSelectedPath] = useState<string>('app/src/main/java/com/rafa/pro30banddsp/dsp/GlobalDsp30Engine.kt');
  const [category, setCategory] = useState('Semua');
  const [query, setQuery] = useState('');
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    let active = true;
    setLoading(true);
    fetch('/api/android-files')
      .then(async (res) => {
        if (!res.ok) throw new Error('Gagal memuat berkas proyek Android.');
        return res.json() as Promise<AndroidProjectPayload>;
      })
      .then((data) => {
        if (!active) return;
        setPayload(data);
        if (!data.files.some((f) => f.path === selectedPath) && data.files.length > 0) {
          setSelectedPath(data.files[0].path);
        }
      })
      .catch((err) => {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'Gagal memuat data.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const filteredFiles = useMemo(() => {
    if (!payload) return [];
    const q = query.trim().toLowerCase();
    return payload.files.filter((f) => {
      const catOk = category === 'Semua' || f.category === category;
      const qOk = !q || f.path.toLowerCase().includes(q) || f.category.toLowerCase().includes(q);
      return catOk && qOk;
    });
  }, [payload, category, query]);

  const activeFile = useMemo(() => {
    if (!payload) return null;
    return payload.files.find((f) => f.path === selectedPath) ?? filteredFiles[0] ?? null;
  }, [payload, selectedPath, filteredFiles]);

  const handleCopy = async () => {
    if (!activeFile) return;
    await navigator.clipboard.writeText(activeFile.content);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  };

  if (loading) {
    return (
      <div className="rounded-2xl bg-[#0F131D] border border-[#202A3D] p-8 text-center text-sm text-[#93A4C3]">
        Memuat berkas proyek Android Kotlin & Jetpack Compose...
      </div>
    );
  }

  if (error || !payload) {
    return (
      <div className="rounded-2xl bg-[#0F131D] border border-[#FF1744]/40 p-6 text-sm text-[#FF7A94]">
        {error ?? 'Data proyek tidak tersedia.'}
      </div>
    );
  }

  const lines = activeFile ? activeFile.content.split('\n') : [];

  return (
    <section className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-[#0F131D] border border-[#202A3D] p-4 sm:p-5">
        <div className="flex items-start gap-3">
          <div className="w-10 h-10 rounded-xl bg-[#00F3FF]/12 border border-[#00F3FF]/35 flex items-center justify-center text-[#00F3FF] shrink-0">
            <FolderGit2 className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-base font-bold text-[#EAF2FF]">
              Proyek Android Lengkap ({payload.totalFiles} File)
            </h2>
            <p className="text-xs font-mono text-[#93A4C3] mt-0.5 tabular-nums">
              {payload.applicationId} · v{payload.versionName} · compileSdk {payload.compileSdk} · minSdk {payload.minSdk}
            </p>
          </div>
        </div>

        <a
          href="/api/download-android-project"
          className="inline-flex items-center gap-2 px-4 py-2.5 text-xs font-semibold rounded-lg bg-[#00F3FF] text-[#06080D] hover:bg-[#49F6FF] transition-colors whitespace-nowrap shrink-0"
        >
          <Download className="w-4 h-4" />
          <span>Download ZIP Proyek Android</span>
        </a>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        {CATEGORIES.map((cat) => (
          <button
            key={cat}
            type="button"
            onClick={() => setCategory(cat)}
            className={`px-3 py-1.5 text-xs font-medium rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              category === cat
                ? 'bg-[#00F3FF]/15 text-[#00F3FF] border border-[#00F3FF]/45'
                : 'bg-[#0F131D] text-[#93A4C3] border border-[#202A3D] hover:text-[#EAF2FF]'
            }`}
          >
            {cat}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-stretch">
        <div className="lg:col-span-4 rounded-2xl bg-[#0F131D] border border-[#202A3D] p-3 flex flex-col h-64 lg:h-[600px]">
          <div className="relative mb-3">
            <Search className="w-3.5 h-3.5 text-[#647594] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Cari file Kotlin, Gradle, script..."
              className="w-full pl-8 pr-3 py-2 text-xs rounded-lg bg-[#06080D] border border-[#202A3D] text-[#EAF2FF] placeholder-[#647594] focus:outline-none focus:border-[#00F3FF]"
            />
          </div>

          <div className="dsp-scroll overflow-y-auto flex-1 space-y-1 pr-1">
            {filteredFiles.map((file) => {
              const selected = activeFile?.path === file.path;
              const shortName = file.path.split('/').pop() ?? file.path;
              return (
                <button
                  key={file.path}
                  type="button"
                  onClick={() => setSelectedPath(file.path)}
                  className={`w-full text-left px-3 py-2 rounded-lg transition-colors cursor-pointer ${
                    selected
                      ? 'bg-[#00F3FF]/12 border border-[#00F3FF]/40 text-[#00F3FF]'
                      : 'border border-transparent text-[#CBD5E1] hover:bg-[#151B28]'
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <FileCode2 className="w-3.5 h-3.5 shrink-0 opacity-80" />
                    <span className="text-xs font-mono font-medium truncate">{shortName}</span>
                  </div>
                  <p className="text-[10px] font-mono text-[#647594] truncate mt-0.5 pl-5">
                    {file.path}
                  </p>
                </button>
              );
            })}
            {filteredFiles.length === 0 && (
              <p className="text-xs text-[#647594] p-4 text-center">
                Tidak ada berkas yang cocok dengan pencarian.
              </p>
            )}
          </div>
        </div>

        <div className="source-code-view lg:col-span-8 rounded-2xl bg-[#0F131D] border border-[#202A3D] flex flex-col overflow-hidden">
          <div className="flex flex-wrap items-center justify-between gap-2 px-4 py-3 border-b border-[#202A3D]">
            <div className="min-w-0">
              <p className="text-xs font-mono text-[#EAF2FF] truncate">
                {activeFile?.path ?? '—'}
              </p>
              <p className="text-[11px] text-[#647594] font-mono tabular-nums mt-0.5">
                {activeFile
                  ? `${activeFile.category} · ${lines.length} baris · ${(activeFile.sizeBytes / 1024).toFixed(1)} KB`
                  : ''}
              </p>
            </div>

            {activeFile && (
              <button
                type="button"
                onClick={handleCopy}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg bg-[#151B28] border border-[#202A3D] text-[#EAF2FF] hover:border-[#00F3FF]/50 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-[#39FF14]" /> : <Copy className="w-3.5 h-3.5" />}
                <span>{copied ? 'Tersalin' : 'Salin Kode'}</span>
              </button>
            )}
          </div>

          <div className="dsp-scroll overflow-auto flex-1 bg-[#06080D] p-4">
            <pre className="text-[12px] leading-5 font-mono text-[#DCE6F7] tabular-nums">
              <code>
                {lines.map((line, i) => (
                  <div key={i} className="flex">
                    <span className="select-none w-10 pr-4 text-right text-[#475569] shrink-0">
                      {i + 1}
                    </span>
                    <span className="whitespace-pre">{line || ' '}</span>
                  </div>
                ))}
              </code>
            </pre>
          </div>
        </div>
      </div>
    </section>
  );
}
