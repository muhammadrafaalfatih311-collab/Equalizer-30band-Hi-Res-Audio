import { useEffect, useState } from 'react';
import { Sparkles, X, Loader2, CheckCircle2, AlertCircle } from 'lucide-react';
import { formatDb } from '../utils/dspMath';

export interface AiEqResponse {
  presetName: string;
  description: string;
  bandGainsDb: number[];
  preAmpDb: number;
  limiterThresholdDb: number;
}

interface AiEqModalProps {
  open: boolean;
  onClose: () => void;
  onApply: (result: AiEqResponse) => void;
}

const SAMPLE_PROMPTS = [
  'Bass dalam untuk EDM tapi vokal tetap jernih',
  'Suara akustik hangat untuk headset',
  'Dialog podcast tegas tanpa desis',
  'Rock panggung dengan snare punchy',
];

export function AiEqModal({ open, onClose, onApply }: AiEqModalProps) {
  const [prompt, setPrompt] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<AiEqResponse | null>(null);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = prompt.trim();
    if (!trimmed) {
      setError('Masukkan deskripsi karakter suara terlebih dahulu.');
      return;
    }

    setLoading(true);
    setError(null);
    setResult(null);

    try {
      const response = await fetch('/api/ai-eq', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ prompt: trimmed }),
      });
      const data = await response.json();
      if (!response.ok) {
        setError(data?.error || 'Gagal menghasilkan kurva AI Smart EQ.');
        return;
      }
      setResult(data as AiEqResponse);
      onApply(data as AiEqResponse);
    } catch {
      setError('Tidak dapat terhubung ke server AI Smart EQ.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="ai-eq-dialog-title"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg rounded-2xl bg-[#0F131D] border border-[#202A3D] dsp-glow-purple p-5 sm:p-6 max-h-[90vh] overflow-y-auto"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4 mb-4">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-[#B537F2]/15 border border-[#B537F2]/40 flex items-center justify-center text-[#D084FF]">
              <Sparkles className="w-4.5 h-4.5" />
            </div>
            <div>
              <h2 id="ai-eq-dialog-title" className="text-base font-bold text-[#EAF2FF]">
                AI Smart EQ Generator
              </h2>
              <p className="text-xs text-[#93A4C3]">
                Optimasi 30-band, Pre-Amp & Limiter Threshold otomatis
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Tutup dialog AI EQ"
            className="p-2 rounded-lg text-[#93A4C3] hover:text-white hover:bg-[#151B28] transition-colors cursor-pointer"
          >
            <X className="w-4.5 h-4.5" />
          </button>
        </div>

        <form onSubmit={handleGenerate} className="space-y-4">
          <div>
            <label htmlFor="ai-eq-prompt" className="block text-xs font-medium text-[#CBD5E1] mb-1.5">
              Deskripsi karakter suara
            </label>
            <textarea
              id="ai-eq-prompt"
              value={prompt}
              onChange={(e) => setPrompt(e.target.value)}
              rows={3}
              maxLength={500}
              placeholder="Contoh: Bass dalam untuk EDM tapi vokal tetap jernih..."
              className="w-full rounded-xl bg-[#06080D] border border-[#202A3D] px-3.5 py-2.5 text-sm text-[#EAF2FF] placeholder-[#647594] focus:outline-none focus:border-[#B537F2]"
            />
          </div>

          <div className="flex flex-wrap gap-2">
            {SAMPLE_PROMPTS.map((sample) => (
              <button
                key={sample}
                type="button"
                onClick={() => setPrompt(sample)}
                className="text-left text-[11px] px-2.5 py-1.5 rounded-lg bg-[#151B28] border border-[#202A3D] text-[#93A4C3] hover:text-[#EAF2FF] hover:border-[#B537F2]/50 transition-colors cursor-pointer"
              >
                {sample}
              </button>
            ))}
          </div>

          {error && (
            <div className="flex items-start gap-2 rounded-xl bg-[#FF1744]/10 border border-[#FF1744]/40 p-3 text-xs text-[#FF7A94]">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          {result && !error && (
            <div className="rounded-xl bg-[#06080D] border border-[#39FF14]/45 p-3.5 space-y-1.5">
              <div className="flex items-center gap-2 text-xs font-semibold text-[#39FF14]">
                <CheckCircle2 className="w-4 h-4" />
                <span>Diterapkan: {result.presetName}</span>
              </div>
              <p className="text-xs text-[#CBD5E1]">{result.description}</p>
              <p className="text-[11px] font-mono text-[#00F3FF] tabular-nums">
                Pre-Amp: {formatDb(result.preAmpDb)} · Limiter: {result.limiterThresholdDb.toFixed(1)} dB
              </p>
            </div>
          )}

          <div className="flex items-center justify-end gap-2 pt-1">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 text-xs font-medium rounded-lg bg-[#151B28] text-[#CBD5E1] border border-[#202A3D] hover:bg-[#1E2638] transition-colors cursor-pointer"
            >
              Tutup
            </button>
            <button
              type="submit"
              disabled={loading}
              className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-lg bg-[#B537F2] text-white hover:bg-[#C655FF] disabled:opacity-60 transition-colors cursor-pointer"
            >
              {loading ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Sparkles className="w-3.5 h-3.5" />}
              <span>{loading ? 'Menganalisis...' : 'Buat & Terapkan Kurva'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
