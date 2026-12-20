export const ISO_30_BAND_FREQUENCIES_HZ: readonly number[] = [
  25, 31.5, 40, 50, 63, 80, 100, 125, 160, 200,
  250, 315, 400, 500, 630, 800, 1000, 1250, 1600, 2000,
  2500, 3150, 4000, 5000, 6300, 8000, 10000, 12500, 16000, 20000,
];

export const ISO_30_BAND_LABELS: readonly string[] = [
  '25', '31.5', '40', '50', '63', '80', '100', '125', '160', '200',
  '250', '315', '400', '500', '630', '800', '1k', '1.25k', '1.6k', '2k',
  '2.5k', '3.15k', '4k', '5k', '6.3k', '8k', '10k', '12.5k', '16k', '20k',
];

export const EQ_BAND_COUNT = 30;
export const EQ_MIN_GAIN_DB = -15;
export const EQ_MAX_GAIN_DB = 15;
export const PRE_AMP_MIN_DB = -12;
export const PRE_AMP_MAX_DB = 12;
export const LIMITER_MIN_THRESHOLD_DB = -12;
export const LIMITER_MAX_THRESHOLD_DB = 0;
export const DEFAULT_LIMITER_THRESHOLD_DB = -0.5;

export interface EqPreset {
  id: string;
  name: string;
  description: string;
  bandGainsDb: number[];
  preAmpDb: number;
  limiterThresholdDb: number;
}

export const BUILT_IN_PRESETS: EqPreset[] = [
  {
    id: 'flat',
    name: 'Flat Reference',
    description: 'Respon frekuensi netral 0.0 dB di seluruh 30 pita ISO.',
    bandGainsDb: Array(30).fill(0),
    preAmpDb: 0,
    limiterThresholdDb: -0.5,
  },
  {
    id: 'bass_boost',
    name: 'Deep Bass',
    description: 'Sub-bass dalam dengan punch bersih dan mid tetap seimbang.',
    bandGainsDb: [
      6.5, 7.0, 6.8, 6.0, 5.0, 4.0, 2.8, 1.8, 0.8, 0.0,
      -0.5, -0.5, 0.0, 0.0, 0.3, 0.5, 0.8, 1.0, 1.0, 1.2,
      1.2, 1.5, 1.5, 1.5, 1.2, 1.0, 1.0, 1.2, 1.5, 1.5,
    ],
    preAmpDb: -3.0,
    limiterThresholdDb: -0.8,
  },
  {
    id: 'vocal_clarity',
    name: 'Vocal Clarity',
    description: 'Fokus artikulasi vokal jernih dan pengurangan resonansi rendah.',
    bandGainsDb: [
      -3.0, -2.5, -2.0, -1.5, -1.0, -0.5, -0.5, -1.0, -1.2, -1.0,
      -0.5, 0.5, 1.5, 2.5, 3.2, 3.8, 4.2, 4.5, 4.0, 3.5,
      3.0, 2.5, 2.0, 1.5, 1.5, 1.8, 2.0, 1.8, 1.5, 1.0,
    ],
    preAmpDb: -1.5,
    limiterThresholdDb: -0.5,
  },
  {
    id: 'edm_club',
    name: 'EDM Club',
    description: 'Energy tinggi sub-bass dan kilau treble dengan vokal tetap terbaca.',
    bandGainsDb: [
      7.0, 7.5, 7.0, 5.5, 4.2, 2.8, 1.2, -0.5, -1.2, -1.5,
      -1.0, -0.5, 0.0, 0.5, 1.0, 1.5, 2.0, 2.2, 2.0, 2.5,
      3.0, 3.5, 4.2, 4.8, 5.2, 5.5, 5.8, 5.2, 4.5, 3.8,
    ],
    preAmpDb: -4.0,
    limiterThresholdDb: -0.6,
  },
  {
    id: 'warm_acoustic',
    name: 'Warm Acoustic',
    description: 'Kehangatan gitar akustik dan timbre natural untuk headset.',
    bandGainsDb: [
      1.0, 1.5, 2.0, 2.5, 3.0, 3.0, 2.8, 2.2, 1.5, 1.0,
      0.5, 0.2, 0.0, 0.2, 0.5, 0.8, 1.0, 1.2, 1.5, 1.5,
      1.2, 1.0, 0.8, 0.5, 0.2, -0.2, -0.5, -0.8, -1.0, -1.2,
    ],
    preAmpDb: -1.5,
    limiterThresholdDb: -0.5,
  },
  {
    id: 'v_shape',
    name: 'Hi-Fi V-Shape',
    description: 'Kontur klasik audiophile dengan rendah punchy dan udara atas luas.',
    bandGainsDb: [
      5.0, 5.5, 5.2, 4.5, 3.8, 2.8, 1.8, 0.8, 0.0, -0.8,
      -1.5, -2.0, -2.2, -2.0, -1.8, -1.2, -0.5, 0.2, 1.0, 1.8,
      2.5, 3.2, 3.8, 4.5, 5.0, 5.2, 5.0, 4.5, 4.0, 3.2,
    ],
    preAmpDb: -2.5,
    limiterThresholdDb: -0.5,
  },
];

export function clamp(value: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, value));
}

export function roundTenth(value: number): number {
  return Math.round(value * 10) / 10;
}

export function smoothEqCurve(gains: readonly number[]): number[] {
  if (gains.length !== EQ_BAND_COUNT) return [...gains];
  const weights = [0.08, 0.22, 0.4, 0.22, 0.08];
  return gains.map((_val, index) => {
    let weightedSum = 0;
    let totalWeight = 0;
    for (let offset = -2; offset <= 2; offset++) {
      const target = clamp(index + offset, 0, EQ_BAND_COUNT - 1);
      const w = weights[offset + 2];
      weightedSum += gains[target] * w;
      totalWeight += w;
    }
    return roundTenth(clamp(weightedSum / totalWeight, EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB));
  });
}

export function interpolateBandGains(
  gains: readonly number[],
  prevBand: number | null,
  prevGain: number | null,
  nextBand: number,
  nextGain: number,
): number[] {
  const result = [...gains];
  const targetBand = clamp(Math.round(nextBand), 0, EQ_BAND_COUNT - 1);
  const targetGain = roundTenth(clamp(nextGain, EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB));

  if (prevBand === null || prevGain === null || prevBand === targetBand) {
    result[targetBand] = targetGain;
    return result;
  }

  const start = clamp(Math.round(prevBand), 0, EQ_BAND_COUNT - 1);
  const distance = Math.abs(targetBand - start);
  const step = targetBand > start ? 1 : -1;

  for (let current = start + step; ; current += step) {
    const t = Math.abs(current - start) / distance;
    const interpolated = prevGain + (targetGain - prevGain) * t;
    result[current] = roundTenth(clamp(interpolated, EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB));
    if (current === targetBand) break;
  }

  return result;
}

export function isLimiterEngaging(
  masterEnabled: boolean,
  gains: readonly number[],
  preAmpDb: number,
  limiterThresholdDb: number,
): boolean {
  if (!masterEnabled) return false;
  const maxBoost = gains.length > 0 ? Math.max(...gains) : 0;
  return maxBoost + preAmpDb > limiterThresholdDb;
}

export function mapFftToLogBars(
  fftData: ArrayLike<number>,
  barCount = EQ_BAND_COUNT,
): number[] {
  const binCount = fftData.length;
  if (binCount < 4) return Array(barCount).fill(0);

  const minLog = Math.log(1);
  const maxLog = Math.log(binCount - 1);
  const bars: number[] = [];

  for (let i = 0; i < barCount; i++) {
    const t0 = i / barCount;
    const t1 = (i + 1) / barCount;
    const startBin = clamp(Math.floor(Math.exp(minLog + (maxLog - minLog) * t0)), 1, binCount - 1);
    const endBin = clamp(Math.floor(Math.exp(minLog + (maxLog - minLog) * t1)), startBin, binCount - 1);

    let maxVal = 0;
    for (let k = startBin; k <= endBin; k++) {
      const normalized = (fftData[k] ?? 0) / 255;
      if (normalized > maxVal) maxVal = normalized;
    }
    bars.push(Math.pow(clamp(maxVal, 0, 1), 0.72));
  }

  return bars;
}

export interface PeakHoldState {
  levels: number[];
  peaks: number[];
  holdFrames: number[];
}

export function stepVisualizerFrame(
  prev: PeakHoldState,
  targetLevels: readonly number[],
  attack = 0.72,
  decay = 0.84,
  holdCount = 10,
  peakFall = 0.018,
): PeakHoldState {
  const len = targetLevels.length;
  const levels = new Array<number>(len);
  const peaks = new Array<number>(len);
  const holdFrames = new Array<number>(len);

  for (let i = 0; i < len; i++) {
    const target = clamp(targetLevels[i] ?? 0, 0, 1);
    const cur = prev.levels[i] ?? 0;
    const next = target > cur ? cur + (target - cur) * attack : Math.max(0, cur * decay);
    levels[i] = next;

    const prevPeak = prev.peaks[i] ?? 0;
    const prevHold = prev.holdFrames[i] ?? 0;

    if (next >= prevPeak) {
      peaks[i] = next;
      holdFrames[i] = holdCount;
    } else if (prevHold > 0) {
      peaks[i] = prevPeak;
      holdFrames[i] = prevHold - 1;
    } else {
      peaks[i] = Math.max(next, prevPeak - peakFall);
      holdFrames[i] = 0;
    }
  }

  return { levels, peaks, holdFrames };
}

export function formatDb(value: number): string {
  const rounded = roundTenth(value);
  return `${rounded > 0 ? '+' : ''}${rounded.toFixed(1)} dB`;
}

export function getXAxisVisibleIndices(containerWidth: number): Set<number> {
  if (containerWidth < 460) {
    return new Set([0, 5, 10, 16, 22, 29]);
  }
  if (containerWidth < 720) {
    return new Set([0, 3, 6, 9, 12, 16, 19, 22, 25, 29]);
  }
  return new Set([0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 29]);
}
