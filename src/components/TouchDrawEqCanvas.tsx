import { useEffect, useRef, useState } from 'react';
import {
  EQ_BAND_COUNT,
  EQ_MAX_GAIN_DB,
  EQ_MIN_GAIN_DB,
  ISO_30_BAND_LABELS,
  clamp,
  formatDb,
  getXAxisVisibleIndices,
  interpolateBandGains,
} from '../utils/dspMath';

interface TouchDrawEqCanvasProps {
  bandGainsDb: readonly number[];
  onChangeGains: (gains: number[]) => void;
}

export function TouchDrawEqCanvas({ bandGainsDb, onChangeGains }: TouchDrawEqCanvasProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const [containerWidth, setContainerWidth] = useState(640);
  const [activeBand, setActiveBand] = useState<number | null>(null);
  const draggingRef = useRef(false);
  const lastBandRef = useRef<number | null>(null);
  const lastGainRef = useRef<number | null>(null);

  useEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const observer = new ResizeObserver((entries) => {
      const width = entries[0]?.contentRect.width;
      if (width) setContainerWidth(width);
    });
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(120, Math.floor(rect.width * dpr));
    const h = Math.max(120, Math.floor(rect.height * dpr));
    if (canvas.width !== w || canvas.height !== h) {
      canvas.width = w;
      canvas.height = h;
    }

    ctx.clearRect(0, 0, w, h);

    const padX = 14 * dpr;
    const padY = 16 * dpr;
    const usableW = w - padX * 2;
    const usableH = h - padY * 2;
    const centerY = padY + usableH / 2;

    // Horizontal dB gridlines
    for (let i = 0; i <= 4; i++) {
      const y = padY + (usableH * i) / 4;
      ctx.beginPath();
      ctx.strokeStyle = i === 2 ? 'rgba(0, 243, 255, 0.38)' : 'rgba(32, 42, 61, 0.65)';
      ctx.lineWidth = i === 2 ? 1.5 * dpr : 1 * dpr;
      ctx.moveTo(padX, y);
      ctx.lineTo(w - padX, y);
      ctx.stroke();
    }

    const points = bandGainsDb.map((gain, idx) => {
      const x = padX + (idx / (EQ_BAND_COUNT - 1)) * usableW;
      const y = padY + ((EQ_MAX_GAIN_DB - gain) / (EQ_MAX_GAIN_DB - EQ_MIN_GAIN_DB)) * usableH;
      return { x, y };
    });

    // Build smooth quadratic path
    const buildCurve = () => {
      ctx.moveTo(points[0].x, points[0].y);
      for (let i = 0; i < points.length - 1; i++) {
        const p0 = points[i];
        const p1 = points[i + 1];
        const midX = (p0.x + p1.x) / 2;
        const midY = (p0.y + p1.y) / 2;
        ctx.quadraticCurveTo(p0.x, p0.y, midX, midY);
      }
      ctx.lineTo(points[points.length - 1].x, points[points.length - 1].y);
    };

    // Area fill toward 0 dB centerline
    const fillGrad = ctx.createLinearGradient(0, padY, 0, h - padY);
    fillGrad.addColorStop(0, 'rgba(0, 243, 255, 0.28)');
    fillGrad.addColorStop(0.5, 'rgba(181, 55, 242, 0.14)');
    fillGrad.addColorStop(1, 'rgba(255, 0, 127, 0.22)');

    ctx.beginPath();
    buildCurve();
    ctx.lineTo(points[points.length - 1].x, centerY);
    ctx.lineTo(points[0].x, centerY);
    ctx.closePath();
    ctx.fillStyle = fillGrad;
    ctx.fill();

    // Soft glow stroke
    ctx.beginPath();
    buildCurve();
    ctx.strokeStyle = 'rgba(0, 243, 255, 0.28)';
    ctx.lineWidth = 7 * dpr;
    ctx.lineCap = 'round';
    ctx.stroke();

    // Main gradient curve
    const lineGrad = ctx.createLinearGradient(padX, 0, w - padX, 0);
    lineGrad.addColorStop(0, '#00F3FF');
    lineGrad.addColorStop(0.5, '#B537F2');
    lineGrad.addColorStop(1, '#FF007F');

    ctx.beginPath();
    buildCurve();
    ctx.strokeStyle = lineGrad;
    ctx.lineWidth = 2.6 * dpr;
    ctx.lineCap = 'round';
    ctx.stroke();

    // Band nodes
    points.forEach((pt, idx) => {
      const isActive = idx === activeBand;
      ctx.beginPath();
      ctx.arc(pt.x, pt.y, isActive ? 5.5 * dpr : 3 * dpr, 0, Math.PI * 2);
      ctx.fillStyle = isActive ? '#FF007F' : '#00F3FF';
      ctx.fill();
      if (isActive) {
        ctx.strokeStyle = '#FFFFFF';
        ctx.lineWidth = 1.5 * dpr;
        ctx.stroke();
      }
    });
  }, [bandGainsDb, activeBand, containerWidth]);

  const applyPointerEvent = (clientX: number, clientY: number, isDragContinuation: boolean) => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const padX = 14;
    const padY = 16;
    const xNorm = clamp((clientX - rect.left - padX) / Math.max(1, rect.width - padX * 2), 0, 1);
    const yNorm = clamp((clientY - rect.top - padY) / Math.max(1, rect.height - padY * 2), 0, 1);
    const bandIndex = Math.round(xNorm * (EQ_BAND_COUNT - 1));
    const gainDb = EQ_MAX_GAIN_DB - yNorm * (EQ_MAX_GAIN_DB - EQ_MIN_GAIN_DB);

    const updated = interpolateBandGains(
      bandGainsDb,
      isDragContinuation ? lastBandRef.current : null,
      isDragContinuation ? lastGainRef.current : null,
      bandIndex,
      gainDb,
    );
    lastBandRef.current = bandIndex;
    lastGainRef.current = gainDb;
    setActiveBand(bandIndex);
    onChangeGains(updated);
  };

  const visibleLabels = getXAxisVisibleIndices(containerWidth);

  return (
    <div
      ref={containerRef}
      className="rounded-xl bg-[#06080D] border border-[#202A3D]/80 p-3 select-none"
    >
      <div className="flex items-center justify-between text-[11px] font-mono text-[#93A4C3] mb-2 tabular-nums">
        <span>Seret untuk menggambar kurva 30-band secara halus</span>
        <span className="text-[#00F3FF]">
          {activeBand !== null
            ? `${ISO_30_BAND_LABELS[activeBand]} Hz · ${formatDb(bandGainsDb[activeBand] ?? 0)}`
            : '+15.0 dB / -15.0 dB'}
        </span>
      </div>

      <canvas
        ref={canvasRef}
        data-testid="touch-draw-eq-canvas"
        className="touch-draw-canvas block w-full touch-none cursor-crosshair"
        onPointerDown={(e) => {
          draggingRef.current = true;
          e.currentTarget.setPointerCapture(e.pointerId);
          applyPointerEvent(e.clientX, e.clientY, false);
        }}
        onPointerMove={(e) => {
          if (!draggingRef.current) return;
          applyPointerEvent(e.clientX, e.clientY, true);
        }}
        onPointerUp={() => {
          draggingRef.current = false;
          lastBandRef.current = null;
          lastGainRef.current = null;
          setActiveBand(null);
        }}
        onPointerCancel={() => {
          draggingRef.current = false;
          lastBandRef.current = null;
          lastGainRef.current = null;
          setActiveBand(null);
        }}
      />

      <div className="flex items-center justify-between pt-2 px-1 text-[10px] font-mono text-[#647594] tabular-nums">
        {ISO_30_BAND_LABELS.map((label, idx) =>
          visibleLabels.has(idx) ? (
            <span key={label} className="whitespace-nowrap">
              {label}
            </span>
          ) : null,
        )}
      </div>
    </div>
  );
}
