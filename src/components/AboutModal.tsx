import { useEffect } from 'react';
import { Info, X } from 'lucide-react';

interface AboutModalProps {
  open: boolean;
  onClose: () => void;
}

const DSP_SPECS = [
  ['Versi Aplikasi', 'v1.0.0 (versionCode 1)'],
  ['Application ID', 'com.rafa.pro30banddsp'],
  ['SDK Target', 'compileSdk 35 · minSdk 28 · targetSdk 35'],
  ['Audio Session', 'Global Output Mix (Session ID 0)'],
  ['Equalizer', '30-Band ISO 1/3 Oktaf (25 Hz – 20 kHz)'],
  ['Rentang Gain', '-15.0 dB hingga +15.0 dB'],
  ['Limiter', 'Attack 1 ms · Release 50 ms · Ratio 10:1 – Limit'],
  ['Output Hi-Res', '24-bit / 192 kHz (USB DAC & LDAC/aptX)'],
  ['AI Smart EQ', 'Gemini 2.5 Flash (Android HttpURLConnection + org.json)'],
];

export function AboutModal({ open, onClose }: AboutModalProps) {
  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="about-dialog-title"
      onClick={onClose}
    >
      <div
        className="w-full max-w-md rounded-2xl bg-[#0F131D] border border-[#202A3D] dsp-glow-cyan p-5 sm:p-6 max-h-[90vh] overflow-y-auto"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4 mb-4">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-[#00F3FF]/15 border border-[#00F3FF]/40 flex items-center justify-center text-[#00F3FF]">
              <Info className="w-4.5 h-4.5" />
            </div>
            <div>
              <h2 id="about-dialog-title" className="text-base font-bold text-[#EAF2FF]">
                Tentang Aplikasi
              </h2>
              <p className="text-xs text-[#93A4C3]">Spesifikasi & Credit Pembuat</p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Tutup dialog Tentang"
            className="p-2 rounded-lg text-[#93A4C3] hover:text-white hover:bg-[#151B28] transition-colors cursor-pointer"
          >
            <X className="w-4.5 h-4.5" />
          </button>
        </div>

        <div className="rounded-xl bg-[#06080D] border border-[#00F3FF]/40 p-4 mb-4">
          <p className="text-sm font-bold tracking-wide text-[#00F3FF]">
            PRO 30-BAND GLOBAL DSP
          </p>
          <p className="text-sm text-[#EAF2FF] mt-1 font-medium">
            Created & Engineered by RAFA
          </p>
        </div>

        <dl className="divide-y divide-[#202A3D]/80 text-xs">
          {DSP_SPECS.map(([label, value]) => (
            <div key={label} className="flex items-start justify-between gap-4 py-2.5">
              <dt className="text-[#93A4C3] shrink-0">{label}</dt>
              <dd className="text-[#EAF2FF] font-mono text-right tabular-nums">{value}</dd>
            </div>
          ))}
        </dl>

        <button
          type="button"
          onClick={onClose}
          className="mt-5 w-full px-4 py-2.5 text-xs font-semibold rounded-lg bg-[#00F3FF] text-[#06080D] hover:bg-[#4BF7FF] transition-colors cursor-pointer"
        >
          Tutup
        </button>
      </div>
    </div>
  );
}
