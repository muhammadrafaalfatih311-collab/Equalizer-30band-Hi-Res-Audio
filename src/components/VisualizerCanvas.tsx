import { useEffect, useRef } from 'react';
import { Play, Square, Upload } from 'lucide-react';
import type { AudioSourceMode, WebDspEngine } from '../audio/webDspEngine';
import {
  EQ_BAND_COUNT,
  ISO_30_BAND_LABELS,
  stepVisualizerFrame,
  type PeakHoldState,
} from '../utils/dspMath';

interface VisualizerCanvasProps {
  engine: WebDspEngine;
  masterEnabled: boolean;
  sourceMode: AudioSourceMode;
  loadedFileName: string | null;
  bandGainsDb: readonly number[];
  onToggleSynth: () => void;
  onSelectAudioFile: (file: File) => void;
  onStopAudio: () => void;
  onLimiterReductionChange: (db: number) => void;
}

export function VisualizerCanvas({
  engine,
  masterEnabled,
  sourceMode,
  loadedFileName,
  bandGainsDb,
  onToggleSynth,
  onSelectAudioFile,
  onStopAudio,
  onLimiterReductionChange,
}: VisualizerCanvasProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const stateRef = useRef<PeakHoldState>({
    levels: new Array(EQ_BAND_COUNT).fill(0),
    peaks: new Array(EQ_BAND_COUNT).fill(0),
    holdFrames: new Array(EQ_BAND_COUNT).fill(0),
  });
  const masterRef = useRef(masterEnabled);
  const sourceRef = useRef(sourceMode);
  const gainsRef = useRef(bandGainsDb);
  const lastLimiterReportRef = useRef(0);

  masterRef.current = masterEnabled;
  sourceRef.current = sourceMode;
  gainsRef.current = bandGainsDb;

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let rafId = 0;
    let frame = 0;

    const draw = () => {
      frame += 1;
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      const rect = canvas.getBoundingClientRect();
      const targetW = Math.max(100, Math.floor(rect.width * dpr));
      const targetH = Math.max(80, Math.floor(rect.height * dpr));

      if (canvas.width !== targetW || canvas.height !== targetH) {
        canvas.width = targetW;
        canvas.height = targetH;
      }

      const w = canvas.width;
      const h = canvas.height;
      ctx.clearRect(0, 0, w, h);

      // Subtle background grid
      ctx.strokeStyle = 'rgba(32, 42, 61, 0.55)';
      ctx.lineWidth = Math.max(1, dpr * 0.75);
      for (let g = 1; g < 4; g++) {
        const gy = (h * g) / 4;
        ctx.beginPath();
        ctx.moveTo(0, gy);
        ctx.lineTo(w, gy);
        ctx.stroke();
      }

      const active = sourceRef.current !== 'idle';
      let rawBars: number[];
      if (active) {
        rawBars = engine.sampleSpectrumBars();
      } else {
        // Gentle preview contour proportional to current EQ curve while idle
        rawBars = gainsRef.current.map((gain, i) => {
          const curveNorm = (gain + 15) / 30;
          const shimmer = 0.04 * Math.sin(frame * 0.04 + i * 0.45);
          return Math.max(0.06, Math.min(0.45, 0.14 + curveNorm * 0.18 + shimmer));
        });
      }

      if (!masterRef.current) {
        rawBars = rawBars.map((v) => v * 0.25);
      }

      stateRef.current = stepVisualizerFrame(
        stateRef.current,
        rawBars,
        active ? 0.72 : 0.15,
        active ? 0.84 : 0.9,
        12,
        0.015,
      );

      // Throttle limiter reduction reporting to avoid high-frequency React re-renders
      if (frame % 6 === 0) {
        const red = engine.getLimiterReductionDb();
        if (Math.abs(red - lastLimiterReportRef.current) > 0.1) {
          lastLimiterReportRef.current = red;
          onLimiterReductionChange(red);
        }
      }

      const padX = 12 * dpr;
      const padY = 12 * dpr;
      const usableW = w - padX * 2;
      const usableH = h - padY * 2;
      const gap = Math.max(2 * dpr, usableW * 0.008);
      const barW = Math.max(2 * dpr, (usableW - gap * (EQ_BAND_COUNT - 1)) / EQ_BAND_COUNT);

      const gradient = ctx.createLinearGradient(0, padY, 0, h - padY);
      if (masterRef.current) {
        gradient.addColorStop(0, '#FF007F');
        gradient.addColorStop(0.48, '#B537F2');
        gradient.addColorStop(1, '#00F3FF');
      } else {
        gradient.addColorStop(0, '#475569');
        gradient.addColorStop(1, '#1E293B');
      }

      for (let i = 0; i < EQ_BAND_COUNT; i++) {
        const level = stateRef.current.levels[i] ?? 0;
        const peak = stateRef.current.peaks[i] ?? 0;
        const barH = Math.max(3 * dpr, level * usableH);
        const x = padX + i * (barW + gap);
        const y = h - padY - barH;

        ctx.fillStyle = gradient;
        ctx.beginPath();
        ctx.roundRect(x, y, barW, barH, Math.min(3 * dpr, barW / 2));
        ctx.fill();

        if (masterRef.current && peak > 0.05) {
          const peakY = Math.max(padY, h - padY - peak * usableH);
          ctx.fillStyle = peak > 0.88 ? '#FF1744' : '#F8FAFC';
          ctx.fillRect(x, peakY, barW, Math.max(2, 2.2 * dpr));
        }
      }

      rafId = window.requestAnimationFrame(draw);
    };

    rafId = window.requestAnimationFrame(draw);
    return () => window.cancelAnimationFrame(rafId);
  }, [engine, onLimiterReductionChange]);

  return (
    <section
      className={`rounded-2xl bg-[#0F131D] border border-[#202A3D] p-4 sm:p-5 transition-shadow duration-200 ${
        masterEnabled ? 'dsp-glow-cyan' : ''
      }`}
    >
      <div className="flex flex-wrap items-center justify-between gap-3 mb-3">
        <div>
          <h2 className="text-sm font-semibold tracking-wide text-[#EAF2FF]">
            Post-DSP Spectrum Analyzer
          </h2>
          <p className="text-xs text-[#93A4C3] font-mono tabular-nums mt-0.5">
            {sourceMode === 'synth'
              ? 'LIVE FFT · Built-in Reference Synth'
              : sourceMode === 'file'
                ? `LIVE FFT · ${loadedFileName ?? 'Local Audio'}`
                : 'STANDBY · Preview Kurva EQ (Tekan Test Audio)'}
          </p>
        </div>

        <div className="flex items-center gap-2">
          <input
            ref={fileInputRef}
            type="file"
            accept="audio/*"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) onSelectAudioFile(file);
              e.target.value = '';
            }}
          />

          <button
            type="button"
            onClick={onToggleSynth}
            className={`inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              sourceMode === 'synth'
                ? 'bg-[#FF007F]/20 text-[#FF4FA3] border border-[#FF007F]/50'
                : 'bg-[#00F3FF] text-[#06080D] hover:bg-[#3DF6FF]'
            }`}
          >
            {sourceMode === 'synth' ? <Square className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
            <span>{sourceMode === 'synth' ? 'Stop Synth' : 'Test Audio'}</span>
          </button>

          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium rounded-lg bg-[#151B28] text-[#E6EEFF] border border-[#202A3D] hover:border-[#00F3FF]/50 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Upload className="w-3.5 h-3.5" />
            <span>Load File</span>
          </button>

          {sourceMode === 'file' && (
            <button
              type="button"
              onClick={onStopAudio}
              aria-label="Hentikan pemutaran file audio"
              className="inline-flex items-center justify-center px-2.5 py-2 text-xs rounded-lg bg-[#FF1744]/15 text-[#FF5272] border border-[#FF1744]/40 hover:bg-[#FF1744]/25 transition-colors cursor-pointer"
            >
              <Square className="w-3.5 h-3.5" />
            </button>
          )}
        </div>
      </div>

      <div className="relative rounded-xl bg-[#06080D] border border-[#202A3D]/80 overflow-hidden">
        <canvas
          ref={canvasRef}
          data-testid="post-dsp-visualizer"
          className="block w-full h-36 sm:h-40"
        />
        <div className="flex items-center justify-between px-3 pb-2 text-[10px] font-mono text-[#647594] tabular-nums">
          <span>{ISO_30_BAND_LABELS[0]} Hz</span>
          <span>250 Hz</span>
          <span>1 kHz</span>
          <span>4 kHz</span>
          <span>{ISO_30_BAND_LABELS[29]} Hz</span>
        </div>
      </div>
    </section>
  );
}
