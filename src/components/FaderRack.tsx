import {
  EQ_MAX_GAIN_DB,
  EQ_MIN_GAIN_DB,
  ISO_30_BAND_LABELS,
  roundTenth,
} from '../utils/dspMath';

interface FaderRackProps {
  bandGainsDb: readonly number[];
  onBandChange: (index: number, gainDb: number) => void;
}

export function FaderRack({ bandGainsDb, onBandChange }: FaderRackProps) {
  return (
    <div className="rounded-xl bg-[#06080D] border border-[#202A3D]/80 p-3">
      <div className="flex flex-wrap items-center justify-between gap-3 text-[11px] font-mono text-[#93A4C3] mb-3">
        <span className="whitespace-nowrap">30 Pita ISO 1/3 Oktaf · Geser horizontal</span>
        <span className="hidden sm:inline text-[#647594] whitespace-nowrap">Klik ganda dB untuk 0.0</span>
      </div>

      <div className="dsp-scroll overflow-x-auto pb-2">
        <div className="grid grid-flow-col auto-cols-[44px] sm:auto-cols-[46px] gap-1.5 min-w-max">
          {ISO_30_BAND_LABELS.map((label, idx) => {
            const gain = bandGainsDb[idx] ?? 0;
            const fillColor = gain > 0.15 ? '#00F3FF' : gain < -0.15 ? '#B537F2' : '#647594';
            const fillPercent = Math.abs(gain) / EQ_MAX_GAIN_DB * 50;
            const isPositive = gain >= 0;

            return (
              <div
                key={label}
                className="flex flex-col items-center gap-2 py-1 rounded-lg bg-[#0C1018]/70 hover:bg-[#121826] transition-colors"
              >
                <button
                  type="button"
                  onDoubleClick={() => onBandChange(idx, 0)}
                  title="Klik ganda untuk reset pita ini ke 0.0 dB"
                  className="text-[10px] font-mono tabular-nums cursor-pointer"
                  style={{ color: fillColor }}
                >
                  {gain > 0 ? `+${gain.toFixed(1)}` : gain.toFixed(1)}
                </button>

                <div className="relative h-44 w-7 flex items-center justify-center">
                  {/* Track background */}
                  <div className="absolute inset-y-1 w-1 rounded-full bg-[#202A3D]" />
                  {/* Zero marker */}
                  <div className="absolute left-1 right-1 h-px bg-[#00F3FF]/35 top-1/2 -translate-y-1/2" />
                  {/* Active neon fill from center */}
                  <div
                    className="absolute w-1 rounded-full transition-all duration-75"
                    style={{
                      backgroundColor: fillColor,
                      boxShadow: Math.abs(gain) > 0.5 ? `0 0 8px ${fillColor}` : 'none',
                      bottom: isPositive ? '50%' : `${50 - fillPercent}%`,
                      height: `${fillPercent}%`,
                    }}
                  />
                  {/* Accessible vertical range input rotated cleanly */}
                  <input
                    type="range"
                    min={EQ_MIN_GAIN_DB}
                    max={EQ_MAX_GAIN_DB}
                    step={0.5}
                    value={gain}
                    aria-label={`Band ${label} Hz gain`}
                    onChange={(e) => onBandChange(idx, roundTenth(parseFloat(e.target.value)))}
                    className="w-40 h-7 -rotate-90 appearance-none bg-transparent cursor-pointer focus-visible:outline-none [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:w-3.5 [&::-webkit-slider-thumb]:h-3.5 [&::-webkit-slider-thumb]:rounded-full [&::-webkit-slider-thumb]:bg-[#EAF2FF] [&::-webkit-slider-thumb]:border-2 [&::-webkit-slider-thumb]:border-[#00F3FF] [&::-webkit-slider-thumb]:shadow-[0_0_8px_#00F3FF] [&::-moz-range-thumb]:w-3.5 [&::-moz-range-thumb]:h-3.5 [&::-moz-range-thumb]:rounded-full [&::-moz-range-thumb]:bg-[#EAF2FF] [&::-moz-range-thumb]:border-2 [&::-moz-range-thumb]:border-[#00F3FF]"
                  />
                </div>

                <span className="text-[10px] font-mono text-[#93A4C3] whitespace-nowrap">
                  {label}
                </span>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
