import test from 'node:test';
import assert from 'node:assert/strict';
import {
  BUILT_IN_PRESETS,
  EQ_BAND_COUNT,
  ISO_30_BAND_FREQUENCIES_HZ,
  formatDb,
  interpolateBandGains,
  isLimiterEngaging,
  mapFftToLogBars,
  smoothEqCurve,
  stepVisualizerFrame,
} from './dspMath';

test('defines exactly 30 ISO 1/3 octave center frequencies from 25Hz to 20kHz', () => {
  assert.equal(ISO_30_BAND_FREQUENCIES_HZ.length, EQ_BAND_COUNT);
  assert.equal(ISO_30_BAND_FREQUENCIES_HZ[0], 25);
  assert.equal(ISO_30_BAND_FREQUENCIES_HZ[29], 20000);
  for (let i = 1; i < EQ_BAND_COUNT; i++) {
    assert.ok(ISO_30_BAND_FREQUENCIES_HZ[i] > ISO_30_BAND_FREQUENCIES_HZ[i - 1]);
  }
});

test('all built-in presets contain exactly 30 bands within [-15, +15] dB', () => {
  for (const preset of BUILT_IN_PRESETS) {
    assert.equal(preset.bandGainsDb.length, EQ_BAND_COUNT, `preset ${preset.id}`);
    for (const gain of preset.bandGainsDb) {
      assert.ok(gain >= -15 && gain <= 15, `gain out of range in ${preset.id}: ${gain}`);
    }
  }
});

test('smoothEqCurve reduces sharp spike amplitude and stays clamped', () => {
  const spiky = Array(30).fill(0);
  spiky[15] = 15;
  const smoothed = smoothEqCurve(spiky);
  assert.equal(smoothed.length, 30);
  assert.ok(smoothed[15] < 15 && smoothed[15] > 0);
  assert.ok(smoothed[14] > 0 && smoothed[16] > 0);
});

test('interpolateBandGains fills intermediate bands when dragging quickly', () => {
  const base = Array(30).fill(0);
  const next = interpolateBandGains(base, 10, 0, 14, 8);
  assert.equal(next[11], 2);
  assert.equal(next[12], 4);
  assert.equal(next[13], 6);
  assert.equal(next[14], 8);
});

test('isLimiterEngaging detects peak headroom overflow accurately', () => {
  const flat = Array(30).fill(0);
  assert.equal(isLimiterEngaging(true, flat, 0, -0.5), true);
  assert.equal(isLimiterEngaging(true, flat, -2, -0.5), false);
  assert.equal(isLimiterEngaging(false, flat, 6, -0.5), false);
});

test('mapFftToLogBars maps FFT array logarithmically into 30 normalized bars', () => {
  const fft = new Uint8Array(512);
  fft.fill(128);
  const bars = mapFftToLogBars(fft, 30);
  assert.equal(bars.length, 30);
  for (const b of bars) {
    assert.ok(b >= 0 && b <= 1);
  }
});

test('stepVisualizerFrame preserves peak hold then falls smoothly', () => {
  const init = {
    levels: Array(3).fill(0),
    peaks: Array(3).fill(0),
    holdFrames: Array(3).fill(0),
  };
  const spiked = stepVisualizerFrame(init, [0.9, 0.2, 0.5], 1.0, 0.8, 2, 0.1);
  assert.equal(spiked.peaks[0], 0.9);
  assert.equal(spiked.holdFrames[0], 2);

  const hold1 = stepVisualizerFrame(spiked, [0, 0, 0], 1.0, 0.5, 2, 0.1);
  assert.equal(hold1.peaks[0], 0.9);
  assert.equal(hold1.holdFrames[0], 1);

  const hold2 = stepVisualizerFrame(hold1, [0, 0, 0], 1.0, 0.5, 2, 0.1);
  assert.equal(hold2.peaks[0], 0.9);
  assert.equal(hold2.holdFrames[0], 0);

  const falling = stepVisualizerFrame(hold2, [0, 0, 0], 1.0, 0.5, 2, 0.1);
  assert.ok(falling.peaks[0] < 0.9);
});

test('formatDb formats positive, negative, and zero values cleanly', () => {
  assert.equal(formatDb(3.5), '+3.5 dB');
  assert.equal(formatDb(-2), '-2.0 dB');
  assert.equal(formatDb(0), '0.0 dB');
});
