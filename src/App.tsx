import { useCallback, useEffect, useMemo, useRef, useState, type CSSProperties } from 'react';
import {
  Info,
  PenTool,
  Power,
  RotateCcw,
  SlidersHorizontal,
  Sparkles,
  Wand2,
  Download,
  ShieldCheck,
  Terminal,
  Copy,
  Check,
} from 'lucide-react';
import { WebDspEngine, type AudioSourceMode } from './audio/webDspEngine';
import {
  BUILT_IN_PRESETS,
  DEFAULT_LIMITER_THRESHOLD_DB,
  EQ_BAND_COUNT,
  LIMITER_MAX_THRESHOLD_DB,
  LIMITER_MIN_THRESHOLD_DB,
  PRE_AMP_MAX_DB,
  PRE_AMP_MIN_DB,
  formatDb,
  isLimiterEngaging,
  roundTenth,
  smoothEqCurve,
  type EqPreset,
} from './utils/dspMath';
import { VisualizerCanvas } from './components/VisualizerCanvas';
import { FaderRack } from './components/FaderRack';
import { TouchDrawEqCanvas } from './components/TouchDrawEqCanvas';
import { AiEqModal, type AiEqResponse } from './components/AiEqModal';
import { AboutModal } from './components/AboutModal';
import { AndroidProjectExplorer } from './components/AndroidProjectExplorer';

type ActiveTab = 'console' | 'source' | 'automation';
type EqMode = 'sliders' | 'draw';

const STORAGE_KEY = 'pro_30_band_global_dsp_state_v1';

interface SavedState {
  masterEnabled: boolean;
  bandGainsDb: number[];
  preAmpDb: number;
  limiterThresholdDb: number;
  limiterRatio: number;
  activePresetId: string;
}

function loadSavedState(): SavedState {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) throw new Error('empty');
    const parsed = JSON.parse(raw) as Partial<SavedState>;
    if (Array.isArray(parsed.bandGainsDb) && parsed.bandGainsDb.length === EQ_BAND_COUNT) {
      return {
        masterEnabled: typeof parsed.masterEnabled === 'boolean' ? parsed.masterEnabled : true,
        bandGainsDb: parsed.bandGainsDb.map((v) => roundTenth(Math.max(-15, Math.min(15, Number(v) || 0)))),
        preAmpDb: typeof parsed.preAmpDb === 'number' ? parsed.preAmpDb : 0,
        limiterThresholdDb:
          typeof parsed.limiterThresholdDb === 'number'
            ? parsed.limiterThresholdDb
            : DEFAULT_LIMITER_THRESHOLD_DB,
        limiterRatio: typeof parsed.limiterRatio === 'number' ? parsed.limiterRatio : 20,
        activePresetId: typeof parsed.activePresetId === 'string' ? parsed.activePresetId : 'flat',
      };
    }
  } catch {
    // Fall back to flat reference defaults
  }
  return {
    masterEnabled: true,
    bandGainsDb: Array(EQ_BAND_COUNT).fill(0),
    preAmpDb: 0,
    limiterThresholdDb: DEFAULT_LIMITER_THRESHOLD_DB,
    limiterRatio: 20,
    activePresetId: 'flat',
  };
}

function CopyCommand({ label, command }: { label: string; command: string }) {
  const [copied, setCopied] = useState(false);
  return (
    <div className="flex items-center justify-between gap-3 rounded-xl bg-[#06080D] border border-[#202A3D] px-3.5 py-2.5">
      <div className="min-w-0">
        <p className="text-[11px] text-[#93A4C3]">{label}</p>
        <code className="block text-xs font-mono text-[#00F3FF] truncate mt-0.5">{command}</code>
      </div>
      <button
        type="button"
        onClick={async () => {
          await navigator.clipboard.writeText(command);
          setCopied(true);
          window.setTimeout(() => setCopied(false), 1600);
        }}
        aria-label={`Salin perintah ${label}`}
        className="inline-flex items-center justify-center w-8 h-8 rounded-lg bg-[#151B28] border border-[#202A3D] text-[#E6EEFF] hover:border-[#00F3FF]/50 transition-colors shrink-0 cursor-pointer"
      >
        {copied ? <Check className="w-3.5 h-3.5 text-[#39FF14]" /> : <Copy className="w-3.5 h-3.5" />}
      </button>
    </div>
  );
}

interface RotaryKnobProps {
  label: string;
  value: number;
  min: number;
  max: number;
  step: number;
  displayValue: string;
  color: string;
  onChange: (value: number) => void;
}

function RotaryKnob({
  label,
  value,
  min,
  max,
  step,
  displayValue,
  color,
  onChange,
}: RotaryKnobProps) {
  const normalized = ((value - min) / (max - min)) * 270 - 135;
  return (
    <div className="flex flex-col items-center gap-1.5">
      <span className="text-[11px] text-[#93A4C3] text-center">{label}</span>
      <div
        className="rotary-knob"
        style={{ ['--knob-color' as string]: color } as CSSProperties}
      >
        <input
          className="rotary-knob-input"
          type="range"
          min={min}
          max={max}
          step={step}
          value={value}
          aria-label={label}
          onChange={(event) => onChange(Number(event.target.value))}
        />
        <span
          className="rotary-knob-indicator"
          style={{ transform: `translate(-50%, -50%) rotate(${normalized}deg)` }}
        />
      </div>
      <span className="font-mono text-xs tabular-nums" style={{ color }}>
        {displayValue}
      </span>
    </div>
  );
}

export default function App() {
  const initial = useMemo(() => loadSavedState(), []);
  const engineRef = useRef<WebDspEngine | null>(null);
  if (!engineRef.current) {
    engineRef.current = new WebDspEngine();
  }

  const [activeTab, setActiveTab] = useState<ActiveTab>('console');
  const [eqMode, setEqMode] = useState<EqMode>('sliders');
  const [masterEnabled, setMasterEnabled] = useState(initial.masterEnabled);
  const [bandGainsDb, setBandGainsDb] = useState<number[]>(initial.bandGainsDb);
  const [preAmpDb, setPreAmpDb] = useState(initial.preAmpDb);
  const [limiterThresholdDb, setLimiterThresholdDb] = useState(initial.limiterThresholdDb);
  const [limiterRatio, setLimiterRatio] = useState(initial.limiterRatio);
  const [activePresetId, setActivePresetId] = useState(initial.activePresetId);
  const [activePresetNote, setActivePresetNote] = useState<string>(
    BUILT_IN_PRESETS.find((p) => p.id === initial.activePresetId)?.description ??
      'Konfigurasi kustom 30-band aktif.',
  );

  const [sourceMode, setSourceMode] = useState<AudioSourceMode>('idle');
  const [loadedFileName, setLoadedFileName] = useState<string | null>(null);
  const [limiterReductionDb, setLimiterReductionDb] = useState(0);
  const [showAiModal, setShowAiModal] = useState(false);
  const [showAboutModal, setShowAboutModal] = useState(false);

  // Sync engine & localStorage
  useEffect(() => {
    const engine = engineRef.current!;
    engine.setMasterEnabled(masterEnabled);
    engine.setAllBandGains(bandGainsDb);
    engine.setPreAmpDb(preAmpDb);
    engine.setLimiter(limiterThresholdDb, limiterRatio);

    try {
      const payload: SavedState = {
        masterEnabled,
        bandGainsDb,
        preAmpDb,
        limiterThresholdDb,
        limiterRatio,
        activePresetId,
      };
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(payload));
    } catch {
      // Ignore storage quota issues
    }
  }, [masterEnabled, bandGainsDb, preAmpDb, limiterThresholdDb, limiterRatio, activePresetId]);

  useEffect(() => {
    const engine = engineRef.current;
    return () => {
      engine?.dispose();
    };
  }, []);

  const limiterActive =
    (sourceMode !== 'idle' && limiterReductionDb < -0.25) ||
    isLimiterEngaging(masterEnabled, bandGainsDb, preAmpDb, limiterThresholdDb + 0.5);

  const handleBandChange = useCallback((index: number, gainDb: number) => {
    setBandGainsDb((prev) => {
      const next = [...prev];
      next[index] = gainDb;
      return next;
    });
    setActivePresetId('custom');
    setActivePresetNote('Kurva kustom manual 30-band.');
  }, []);

  const handleReplaceGains = useCallback((gains: number[]) => {
    setBandGainsDb(gains);
    setActivePresetId('custom');
    setActivePresetNote('Kurva kustom dari kanvas Touch Draw.');
  }, []);

  const handleApplyPreset = (preset: EqPreset) => {
    setBandGainsDb([...preset.bandGainsDb]);
    setPreAmpDb(preset.preAmpDb);
    setLimiterThresholdDb(preset.limiterThresholdDb);
    setActivePresetId(preset.id);
    setActivePresetNote(preset.description);
  };

  const handleSmoothCurve = () => {
    setBandGainsDb((prev) => smoothEqCurve(prev));
    setActivePresetId('custom');
    setActivePresetNote('Kurva dihaluskan dengan filter 5-tap tertimbang.');
  };

  const handleResetFlat = () => {
    setBandGainsDb(Array(EQ_BAND_COUNT).fill(0));
    setPreAmpDb(0);
    setLimiterThresholdDb(DEFAULT_LIMITER_THRESHOLD_DB);
    setActivePresetId('flat');
    setActivePresetNote('Respon frekuensi netral 0.0 dB di seluruh 30 pita ISO.');
  };

  const handleApplyAiResult = (ai: AiEqResponse) => {
    setBandGainsDb(ai.bandGainsDb);
    setPreAmpDb(ai.preAmpDb);
    setLimiterThresholdDb(ai.limiterThresholdDb);
    setActivePresetId('ai_custom');
    setActivePresetNote(`${ai.presetName} — ${ai.description}`);
  };

  const handleToggleSynth = async () => {
    const mode = await engineRef.current!.toggleSynthPreview();
    setSourceMode(mode);
  };

  const handleSelectAudioFile = async (file: File) => {
    const mode = await engineRef.current!.playAudioFile(file);
    setLoadedFileName(file.name);
    setSourceMode(mode);
  };

  const handleStopAudio = () => {
    engineRef.current!.stopAllSources();
    setSourceMode('idle');
  };

  return (
    <div className="min-h-screen bg-[#06080D] text-[#E6EEFF] flex flex-col">
      {/* Strict 3-zone top bar */}
      <header className="sticky top-0 z-30 bg-[#06080D]/90 backdrop-blur-md border-b border-[#202A3D]">
        <div className="max-w-7xl mx-auto px-3 sm:px-6 min-h-14 sm:h-16 flex items-center justify-between gap-2 sm:gap-4 lg:gap-8">
          <button
            type="button"
            onClick={() => setActiveTab('console')}
            className="min-w-0 flex-1 text-left text-sm sm:text-base lg:text-lg font-extrabold tracking-tight text-[#00F3FF] leading-tight truncate cursor-pointer"
          >
            PRO 30-BAND GLOBAL DSP
          </button>

          <nav aria-label="Navigasi utama" className="hidden lg:flex items-center justify-center gap-3 lg:gap-6 text-sm font-medium">
            <button
              type="button"
              onClick={() => setActiveTab('console')}
              className={`py-1 border-b-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                activeTab === 'console'
                  ? 'border-[#00F3FF] text-[#EAF2FF]'
                  : 'border-transparent text-[#93A4C3] hover:text-[#EAF2FF]'
              }`}
            >
              DSP Console
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('source')}
              className={`py-1 border-b-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                activeTab === 'source'
                  ? 'border-[#00F3FF] text-[#EAF2FF]'
                  : 'border-transparent text-[#93A4C3] hover:text-[#EAF2FF]'
              }`}
            >
              Proyek Android
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('automation')}
              className={`py-1 border-b-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                activeTab === 'automation'
                  ? 'border-[#00F3FF] text-[#EAF2FF]'
                  : 'border-transparent text-[#93A4C3] hover:text-[#EAF2FF]'
              }`}
            >
              Otomasi & CI
            </button>
          </nav>

          <button
            type="button"
            onClick={() => setShowAiModal(true)}
            aria-label="AI Smart EQ"
            className="inline-flex items-center justify-center gap-1.5 w-9 h-9 sm:w-auto sm:h-auto px-0 sm:px-3 lg:px-4 py-0 sm:py-2 text-xs font-semibold rounded-lg bg-[#B537F2] text-white hover:bg-[#C655FF] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Sparkles className="w-3.5 h-3.5" />
            <span className="hidden sm:inline">AI Smart EQ</span>
          </button>
        </div>

        {/* Mobile navigation row */}
        <div className="lg:hidden grid grid-cols-3 border-t border-[#202A3D]/60 px-1">
          {(
            [
              ['console', 'DSP Console'],
              ['source', 'Proyek Android'],
              ['automation', 'Otomasi & CI'],
            ] as Array<[ActiveTab, string]>
          ).map(([tab, label]) => (
            <button
              key={tab}
              type="button"
              onClick={() => setActiveTab(tab)}
              className={`min-w-0 min-h-10 px-1 py-2 text-[11px] leading-tight text-center font-medium border-b-2 transition-colors cursor-pointer ${
                activeTab === tab
                  ? 'border-[#00F3FF] text-[#00F3FF]'
                  : 'border-transparent text-[#93A4C3]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-5 sm:py-6 space-y-5">
        {/* Workspace status & quick control strip */}
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-[#0F131D] border border-[#202A3D] px-4 py-3">
          <div className="flex flex-wrap items-center gap-3">
            <button
              type="button"
              onClick={() => setMasterEnabled((v) => !v)}
              className={`inline-flex items-center gap-2 px-4 py-2 text-xs font-bold rounded-lg transition-all whitespace-nowrap shrink-0 cursor-pointer ${
                masterEnabled
                  ? 'bg-[#00F3FF] text-[#06080D] dsp-glow-cyan'
                  : 'bg-[#151B28] text-[#93A4C3] border border-[#202A3D]'
              }`}
            >
              <Power className="w-3.5 h-3.5" />
              <span>{masterEnabled ? 'DSP ON' : 'DSP OFF'}</span>
            </button>

            <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs font-mono tabular-nums">
              <span className="text-[#39FF14] font-semibold">24-BIT / 192 kHz Hi-Res</span>
              <span className="text-[#475569]" aria-hidden="true">·</span>
              <span className={limiterActive ? 'text-[#FF5272] font-semibold' : 'text-[#93A4C3]'}>
                {limiterActive ? 'LIMITER ACTIVE' : 'LIMITER STANDBY'}
              </span>
              <span className="hidden sm:inline text-[#475569]" aria-hidden="true">·</span>
              <span className="hidden sm:inline text-[#93A4C3]">
                Global Output Mix (Session ID 0)
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {activeTab !== 'source' && (
              <a
                href="/api/download-android-project"
                className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium rounded-lg bg-[#151B28] text-[#E6EEFF] border border-[#202A3D] hover:border-[#00F3FF]/50 transition-colors whitespace-nowrap shrink-0"
              >
                <Download className="w-3.5 h-3.5 text-[#00F3FF]" />
                <span>Unduh Android ZIP</span>
              </a>
            )}

            <button
              type="button"
              onClick={() => setShowAboutModal(true)}
              aria-label="Tentang aplikasi dan credit pembuat"
              className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium rounded-lg bg-[#151B28] text-[#CBD5E1] border border-[#202A3D] hover:border-[#00F3FF]/50 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Info className="w-3.5 h-3.5" />
              <span>About</span>
            </button>
          </div>
        </div>

        {activeTab === 'console' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
            {/* Left column: Visualizer + Dynamics + Presets */}
            <div className="lg:col-span-5 space-y-5">
              <VisualizerCanvas
                engine={engineRef.current}
                masterEnabled={masterEnabled}
                sourceMode={sourceMode}
                loadedFileName={loadedFileName}
                bandGainsDb={bandGainsDb}
                onToggleSynth={handleToggleSynth}
                onSelectAudioFile={handleSelectAudioFile}
                onStopAudio={handleStopAudio}
                onLimiterReductionChange={setLimiterReductionDb}
              />

              {/* Pre-Amp & Limiter */}
              <section
                className={`rounded-2xl bg-[#0F131D] border border-[#202A3D] p-4 sm:p-5 space-y-4 ${
                  limiterActive ? 'dsp-glow-red' : ''
                }`}
              >
                <div className="flex items-center justify-between">
                  <h2 className="text-sm font-semibold tracking-wide text-[#EAF2FF]">
                    Pre-Amp & Limiter Anti-Pecah
                  </h2>
                  <span className="text-[11px] font-mono text-[#93A4C3] tabular-nums">
                    ATK 1 ms · REL 50 ms
                  </span>
                </div>

                <div className="space-y-1.5">
                  <div className="flex items-center justify-between text-xs">
                    <label htmlFor="preamp-slider" className="text-[#CBD5E1]">
                      Pre-Amp Gain
                    </label>
                    <span className="font-mono text-[#00F3FF] tabular-nums">
                      {formatDb(preAmpDb)}
                    </span>
                  </div>
                  <input
                    id="preamp-slider"
                    type="range"
                    min={PRE_AMP_MIN_DB}
                    max={PRE_AMP_MAX_DB}
                    step={0.5}
                    value={preAmpDb}
                    style={{ ['--thumb-color' as string]: '#00F3FF' }}
                    onChange={(e) => setPreAmpDb(roundTenth(parseFloat(e.target.value)))}
                    className="dsp-slider-h w-full"
                  />
                </div>

                <div className="grid grid-cols-2 gap-4 pt-1">
                  <RotaryKnob
                    label="Limiter Threshold"
                    value={limiterThresholdDb}
                    min={LIMITER_MIN_THRESHOLD_DB}
                    max={LIMITER_MAX_THRESHOLD_DB}
                    step={0.1}
                    displayValue={`${limiterThresholdDb.toFixed(1)} dB`}
                    color={limiterActive ? '#FF5272' : '#FF007F'}
                    onChange={(value) => setLimiterThresholdDb(roundTenth(value))}
                  />
                  <RotaryKnob
                    label="Limiter Ratio"
                    value={limiterRatio}
                    min={10}
                    max={100}
                    step={5}
                    displayValue={limiterRatio >= 95 ? 'LIMIT' : `${Math.round(limiterRatio)}:1`}
                    color="#39FF14"
                    onChange={setLimiterRatio}
                  />
                </div>
              </section>
            </div>

            {/* Right column: Presets + 30-Band Equalizer */}
            <div className="lg:col-span-7 space-y-5">
              {/* Preset selector */}
              <section className="rounded-2xl bg-[#0F131D] border border-[#202A3D] p-4 sm:p-5 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h2 className="text-sm font-semibold tracking-wide text-[#EAF2FF]">
                    Preset Karakter Suara
                  </h2>
                  <p className="text-xs text-[#93A4C3]">{activePresetNote}</p>
                </div>

                <div className="flex flex-wrap gap-2">
                  {BUILT_IN_PRESETS.map((preset) => {
                    const active = activePresetId === preset.id;
                    return (
                      <button
                        key={preset.id}
                        type="button"
                        onClick={() => handleApplyPreset(preset)}
                        className={`px-3 py-2 text-xs font-medium rounded-lg transition-all whitespace-nowrap shrink-0 cursor-pointer ${
                          active
                            ? 'bg-[#00F3FF]/15 text-[#00F3FF] border border-[#00F3FF]/60 dsp-glow-cyan'
                            : 'bg-[#151B28] text-[#CBD5E1] border border-[#202A3D] hover:border-[#00F3FF]/40'
                        }`}
                      >
                        {preset.name}
                      </button>
                    );
                  })}
                </div>
              </section>

              {/* 30-Band EQ Panel */}
              <section className="rounded-2xl bg-[#0F131D] border border-[#202A3D] p-4 sm:p-5 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="inline-flex items-center gap-1 p-1 rounded-xl bg-[#06080D] border border-[#202A3D]">
                    <button
                      type="button"
                      onClick={() => setEqMode('sliders')}
                      className={`inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                        eqMode === 'sliders'
                          ? 'bg-[#151B28] text-[#00F3FF]'
                          : 'text-[#93A4C3] hover:text-[#EAF2FF]'
                      }`}
                    >
                      <SlidersHorizontal className="w-3.5 h-3.5" />
                      <span>Fader Sliders</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => setEqMode('draw')}
                      className={`inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                        eqMode === 'draw'
                          ? 'bg-[#151B28] text-[#00F3FF]'
                          : 'text-[#93A4C3] hover:text-[#EAF2FF]'
                      }`}
                    >
                      <PenTool className="w-3.5 h-3.5" />
                      <span>Touch Draw Curve</span>
                    </button>
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={handleSmoothCurve}
                      className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium rounded-lg bg-[#151B28] text-[#E6EEFF] border border-[#202A3D] hover:border-[#B537F2]/60 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                    >
                      <Wand2 className="w-3.5 h-3.5 text-[#D084FF]" />
                      <span>Smooth Curve</span>
                    </button>
                    <button
                      type="button"
                      onClick={handleResetFlat}
                      className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium rounded-lg bg-[#151B28] text-[#E6EEFF] border border-[#202A3D] hover:border-[#00F3FF]/60 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                    >
                      <RotateCcw className="w-3.5 h-3.5 text-[#00F3FF]" />
                      <span>Reset Flat</span>
                    </button>
                  </div>
                </div>

                {eqMode === 'sliders' ? (
                  <FaderRack bandGainsDb={bandGainsDb} onBandChange={handleBandChange} />
                ) : (
                  <TouchDrawEqCanvas
                    bandGainsDb={bandGainsDb}
                    onChangeGains={handleReplaceGains}
                  />
                )}
              </section>
            </div>
          </div>
        )}

        {activeTab === 'source' && <AndroidProjectExplorer />}

        {activeTab === 'automation' && (
          <section className="grid grid-cols-1 lg:grid-cols-2 gap-5">
            <div className="rounded-2xl bg-[#0F131D] border border-[#202A3D] p-5 space-y-4">
              <div className="flex items-center gap-2.5">
                <ShieldCheck className="w-5 h-5 text-[#39FF14]" />
                <h2 className="text-base font-bold text-[#EAF2FF]">
                  Setup AI Proxy Aman (Android)
                </h2>
              </div>
              <p className="text-sm text-[#93A4C3] leading-relaxed">
                Aplikasi Android hanya membaca URL AI proxy dari <code className="text-[#00F3FF]">AI_PROXY_URL</code>.
                Gemini API key disimpan di server, tidak ditanamkan ke APK atau perangkat.
              </p>

              <div className="space-y-2.5">
                <CopyCommand label="Linux / macOS" command="chmod +x setup-api-key.sh && ./setup-api-key.sh" />
                <CopyCommand label="Windows" command="setup-api-key.bat" />
                <CopyCommand label="Sinkronisasi README" command="bash sync-readme.sh" />
              </div>
            </div>

            <div className="rounded-2xl bg-[#0F131D] border border-[#202A3D] p-5 space-y-4">
              <div className="flex items-center gap-2.5">
                <Terminal className="w-5 h-5 text-[#00F3FF]" />
                <h2 className="text-base font-bold text-[#EAF2FF]">
                  GitHub Actions Auto-Build & Dual-Signing
                </h2>
              </div>
              <p className="text-sm text-[#93A4C3] leading-relaxed">
                Workflow <code className="text-[#00F3FF]">.github/workflows/auto-build-release.yml</code> berjalan otomatis pada push ke branch{' '}
                <code className="text-[#00F3FF]">main</code>/<code className="text-[#00F3FF]">master</code> dengan JDK 17, Android SDK, caching Gradle, sinkronisasi README otomatis (<code className="text-[#00F3FF]">[skip ci]</code>), dan injeksi URL AI proxy.
              </p>

              <dl className="divide-y divide-[#202A3D] text-xs font-mono">
                <div className="py-2.5 flex items-center justify-between gap-4">
                  <dt className="text-[#93A4C3]">Keystore Permanen</dt>
                  <dd className="text-[#39FF14] text-right">SIGNING_KEY · KEY_STORE_PASSWORD · ALIAS · KEY_PASSWORD</dd>
                </div>
                <div className="py-2.5 flex items-center justify-between gap-4">
                  <dt className="text-[#93A4C3]">Fallback Otomatis</dt>
                  <dd className="text-[#00F3FF] text-right">Generate temp-release.jks</dd>
                </div>
                <div className="py-2.5 flex items-center justify-between gap-4">
                  <dt className="text-[#93A4C3]">Artefak Release</dt>
                  <dd className="text-[#EAF2FF] text-right">Signed .apk & Google Play .aab</dd>
                </div>
              </dl>

              <button
                type="button"
                onClick={() => setActiveTab('source')}
                className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-lg bg-[#151B28] text-[#00F3FF] border border-[#00F3FF]/45 hover:bg-[#00F3FF]/10 transition-colors cursor-pointer"
              >
                <span>Lihat File Workflow & Skrip</span>
              </button>
            </div>
          </section>
        )}
      </main>

      <footer className="border-t border-[#202A3D]/80 py-4 px-4 sm:px-6">
        <div className="max-w-7xl mx-auto flex flex-wrap items-center justify-between gap-2 text-xs text-[#647594]">
          <span>PRO 30-BAND GLOBAL DSP · v1.0.0</span>
          <span>Created & Engineered by RAFA</span>
        </div>
      </footer>

      <AiEqModal
        open={showAiModal}
        onClose={() => setShowAiModal(false)}
        onApply={handleApplyAiResult}
      />
      <AboutModal open={showAboutModal} onClose={() => setShowAboutModal(false)} />
    </div>
  );
}
