import {
  EQ_BAND_COUNT,
  ISO_30_BAND_FREQUENCIES_HZ,
  clamp,
  mapFftToLogBars,
} from '../utils/dspMath';

export type AudioSourceMode = 'idle' | 'synth' | 'file';

/**
 * Mesin audio Web Audio API real-time yang mereplikasi arsitektur GlobalDsp30Engine.kt:
 * Source -> Pre-Amp Gain -> 30-Band Peaking ISO EQ -> DynamicsCompressor Limiter -> AnalyserNode (Post-DSP)
 */
export class WebDspEngine {
  private ctx: AudioContext | null = null;
  private preAmpNode: GainNode | null = null;
  private eqNodes: BiquadFilterNode[] = [];
  private limiterNode: DynamicsCompressorNode | null = null;
  private analyserNode: AnalyserNode | null = null;
  private masterGainNode: GainNode | null = null;

  private synthTimer: number | null = null;
  private audioEl: HTMLAudioElement | null = null;
  private mediaSourceNode: MediaElementAudioSourceNode | null = null;
  private objectUrl: string | null = null;
  private fftBuffer: Uint8Array<ArrayBuffer> = new Uint8Array(new ArrayBuffer(512));

  private masterEnabled = true;
  private currentGains = new Array<number>(EQ_BAND_COUNT).fill(0);
  private currentPreAmpDb = 0;
  private currentLimiterThresholdDb = -0.5;
  private currentLimiterRatio = 20;

  public sourceMode: AudioSourceMode = 'idle';
  public loadedFileName: string | null = null;

  public ensureContext(): AudioContext {
    if (this.ctx) return this.ctx;

    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    const ctx = new AudioCtx();
    this.ctx = ctx;

    const preAmp = ctx.createGain();
    this.preAmpNode = preAmp;

    const eqNodes = ISO_30_BAND_FREQUENCIES_HZ.map((freq, idx) => {
      const filter = ctx.createBiquadFilter();
      filter.type = 'peaking';
      filter.frequency.value = freq;
      filter.Q.value = 4.3;
      filter.gain.value = this.masterEnabled ? (this.currentGains[idx] ?? 0) : 0;
      return filter;
    });
    this.eqNodes = eqNodes;

    const limiter = ctx.createDynamicsCompressor();
    limiter.threshold.value = this.currentLimiterThresholdDb;
    limiter.knee.value = 0;
    limiter.ratio.value = this.currentLimiterRatio;
    limiter.attack.value = 0.001;
    limiter.release.value = 0.05;
    this.limiterNode = limiter;

    const analyser = ctx.createAnalyser();
    analyser.fftSize = 1024;
    analyser.smoothingTimeConstant = 0.65;
    this.analyserNode = analyser;
    this.fftBuffer = new Uint8Array(new ArrayBuffer(analyser.frequencyBinCount));

    const masterGain = ctx.createGain();
    masterGain.gain.value = 0.72;
    this.masterGainNode = masterGain;

    preAmp.connect(eqNodes[0]);
    for (let i = 0; i < eqNodes.length - 1; i++) {
      eqNodes[i].connect(eqNodes[i + 1]);
    }
    eqNodes[eqNodes.length - 1].connect(limiter);
    limiter.connect(analyser);
    analyser.connect(masterGain);
    masterGain.connect(ctx.destination);

    this.applyPreAmp();
    return ctx;
  }

  public getSampleRateHz(): number {
    return this.ctx?.sampleRate ?? 48000;
  }

  public setMasterEnabled(enabled: boolean): void {
    this.masterEnabled = enabled;
    this.applyAllGains();
    this.applyPreAmp();
    this.applyLimiter();
  }

  public setBandGain(index: number, gainDb: number): void {
    const clamped = clamp(gainDb, -15, 15);
    this.currentGains[index] = clamped;
    const node = this.eqNodes[index];
    if (node && this.ctx) {
      node.gain.setTargetAtTime(this.masterEnabled ? clamped : 0, this.ctx.currentTime, 0.015);
    }
  }

  public setAllBandGains(gains: readonly number[]): void {
    this.currentGains = gains.slice(0, EQ_BAND_COUNT).map((g) => clamp(g, -15, 15));
    this.applyAllGains();
  }

  public setPreAmpDb(db: number): void {
    this.currentPreAmpDb = clamp(db, -12, 12);
    this.applyPreAmp();
  }

  public setLimiter(thresholdDb: number, ratio: number): void {
    this.currentLimiterThresholdDb = clamp(thresholdDb, -12, 0);
    this.currentLimiterRatio = clamp(ratio, 10, 100);
    this.applyLimiter();
  }

  private applyAllGains(): void {
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    this.eqNodes.forEach((node, idx) => {
      const target = this.masterEnabled ? (this.currentGains[idx] ?? 0) : 0;
      node.gain.setTargetAtTime(target, now, 0.02);
    });
  }

  private applyPreAmp(): void {
    if (!this.preAmpNode || !this.ctx) return;
    const linear = this.masterEnabled ? Math.pow(10, this.currentPreAmpDb / 20) : 1;
    this.preAmpNode.gain.setTargetAtTime(linear, this.ctx.currentTime, 0.02);
  }

  private applyLimiter(): void {
    if (!this.limiterNode || !this.ctx) return;
    const now = this.ctx.currentTime;
    this.limiterNode.threshold.setTargetAtTime(
      this.masterEnabled ? this.currentLimiterThresholdDb : 0,
      now,
      0.015,
    );
    this.limiterNode.ratio.setTargetAtTime(
      this.masterEnabled ? Math.min(20, this.currentLimiterRatio) : 1,
      now,
      0.015,
    );
  }

  public async toggleSynthPreview(): Promise<AudioSourceMode> {
    if (this.sourceMode === 'synth') {
      this.stopAllSources();
      return 'idle';
    }

    this.stopAllSources();
    const ctx = this.ensureContext();
    if (ctx.state === 'suspended') {
      await ctx.resume();
    }

    const chordSteps = [
      [55, 110, 164.81, 220, 329.63, 659.25],
      [43.65, 87.31, 130.81, 174.61, 261.63, 523.25],
      [49, 98, 146.83, 196, 293.66, 587.33],
      [65.41, 130.81, 196, 246.94, 392, 783.99],
    ];
    let step = 0;

    const triggerBar = () => {
      if (!this.ctx || !this.preAmpNode) return;
      const now = this.ctx.currentTime;
      const chord = chordSteps[step % chordSteps.length];

      // Sub kick pulse
      const kickOsc = this.ctx.createOscillator();
      const kickGain = this.ctx.createGain();
      kickOsc.type = 'sine';
      kickOsc.frequency.setValueAtTime(118, now);
      kickOsc.frequency.exponentialRampToValueAtTime(38, now + 0.16);
      kickGain.gain.setValueAtTime(0.45, now);
      kickGain.gain.exponentialRampToValueAtTime(0.001, now + 0.42);
      kickOsc.connect(kickGain);
      kickGain.connect(this.preAmpNode);
      kickOsc.start(now);
      kickOsc.stop(now + 0.44);

      // Rich full-spectrum pad chord
      chord.forEach((freq, i) => {
        if (!this.ctx || !this.preAmpNode) return;
        const osc = this.ctx.createOscillator();
        const g = this.ctx.createGain();
        osc.type = i < 2 ? 'triangle' : 'sawtooth';
        osc.frequency.setValueAtTime(freq, now);
        g.gain.setValueAtTime(0.001, now);
        g.gain.linearRampToValueAtTime(i < 2 ? 0.08 : 0.025, now + 0.09);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.92);
        osc.connect(g);
        g.connect(this.preAmpNode);
        osc.start(now);
        osc.stop(now + 0.95);
      });

      // Crisp hi-hat shimmer for treble EQ testing (6k - 16k)
      const noiseBuf = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * 0.06), this.ctx.sampleRate);
      const data = noiseBuf.getChannelData(0);
      for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1;
      const noise = this.ctx.createBufferSource();
      noise.buffer = noiseBuf;
      const hp = this.ctx.createBiquadFilter();
      hp.type = 'highpass';
      hp.frequency.value = 6500;
      const ng = this.ctx.createGain();
      ng.gain.setValueAtTime(0.09, now + 0.25);
      ng.gain.exponentialRampToValueAtTime(0.001, now + 0.31);
      noise.connect(hp);
      hp.connect(ng);
      ng.connect(this.preAmpNode);
      noise.start(now + 0.25);

      step += 1;
    };

    triggerBar();
    this.synthTimer = window.setInterval(triggerBar, 950);
    this.sourceMode = 'synth';
    return 'synth';
  }

  public async playAudioFile(file: File): Promise<AudioSourceMode> {
    this.stopAllSources();
    const ctx = this.ensureContext();
    if (ctx.state === 'suspended') {
      await ctx.resume();
    }

    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
    }
    this.objectUrl = URL.createObjectURL(file);
    this.loadedFileName = file.name;

    if (!this.audioEl) {
      this.audioEl = new Audio();
      this.audioEl.crossOrigin = 'anonymous';
      this.audioEl.loop = true;
    }
    this.audioEl.src = this.objectUrl;

    if (!this.mediaSourceNode && this.preAmpNode) {
      this.mediaSourceNode = ctx.createMediaElementSource(this.audioEl);
      this.mediaSourceNode.connect(this.preAmpNode);
    }

    await this.audioEl.play();
    this.sourceMode = 'file';
    return 'file';
  }

  public stopAllSources(): void {
    if (this.synthTimer !== null) {
      window.clearInterval(this.synthTimer);
      this.synthTimer = null;
    }
    if (this.audioEl) {
      this.audioEl.pause();
    }
    this.sourceMode = 'idle';
  }

  public sampleSpectrumBars(): number[] {
    if (!this.analyserNode || this.sourceMode === 'idle') {
      return new Array<number>(EQ_BAND_COUNT).fill(0);
    }
    this.analyserNode.getByteFrequencyData(this.fftBuffer);
    return mapFftToLogBars(this.fftBuffer, EQ_BAND_COUNT);
  }

  public getLimiterReductionDb(): number {
    if (!this.limiterNode || !this.masterEnabled) return 0;
    return this.limiterNode.reduction ?? 0;
  }

  public dispose(): void {
    this.stopAllSources();
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
    }
    if (this.ctx) {
      void this.ctx.close();
      this.ctx = null;
    }
  }
}
