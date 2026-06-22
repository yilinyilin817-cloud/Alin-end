import React, { useState, useEffect, useRef, useCallback } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import {
  ArrowLeft, Volume2, Play, Pause, Mic, Settings,
  ChevronDown, Check, Sliders, Loader2, Phone
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSSwitch from '../components/ui/IOSSwitch';
import { apiService, TTSVoice, TTSProviderConfig } from '../services/api';

interface VoiceSettings {
  provider: string;
  voiceId: string;
  speed: number;
  pitch: number;
  volume: number;
  autoSpeak: boolean;
}

const DEFAULT_SETTINGS: VoiceSettings = {
  provider: 'openai',
  voiceId: 'alloy',
  speed: 1.0,
  pitch: 1.0,
  volume: 1.0,
  autoSpeak: true,
};

const PREVIEW_TEXT = '你好，这是一段语音试听，希望能让你感受到我的声音魅力。';

const providerTypeLabels: Record<string, string> = {
  openai: 'OpenAI',
  fish: 'Fish Audio',
  wusheng: '悟声',
  siliconflow: 'SiliconFlow',
  custom: '自定义',
};

const VoicePage: React.FC = () => {
  const navigate = useNavigate();
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const [settings, setSettings] = useState<VoiceSettings>(DEFAULT_SETTINGS);
  const [providers, setProviders] = useState<TTSProviderConfig[]>([]);
  const [activeProvider, setActiveProvider] = useState<TTSProviderConfig | null>(null);
  const [voices, setVoices] = useState<TTSVoice[]>([]);
  const [selectedVoice, setSelectedVoice] = useState<string>('');
  const [isPlaying, setIsPlaying] = useState(false);
  const [isLoadingVoices, setIsLoadingVoices] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [expandedSection, setExpandedSection] = useState<string | null>('voices');

  useEffect(() => {
    const savedSettings = localStorage.getItem('voiceSettings');
    if (savedSettings) {
      try {
        const parsed = JSON.parse(savedSettings);
        setSettings({ ...DEFAULT_SETTINGS, ...parsed });
        setSelectedVoice(parsed.voiceId || 'alloy');
      } catch {
        setSelectedVoice('alloy');
      }
    }

    const loadedProviders = apiService.loadTTSProviders();
    setProviders(loadedProviders);

    const active = loadedProviders.find(p => p.isActive) || loadedProviders[0] || null;
    setActiveProvider(active);

    if (active) {
      setSettings(prev => ({ ...prev, provider: active.id, voiceId: active.voiceId || prev.voiceId }));
      if (!savedSettings) {
        setSelectedVoice(active.voiceId || 'alloy');
      }
      loadVoices(active);
    }
  }, []);

  const loadVoices = useCallback(async (provider: TTSProviderConfig) => {
    setIsLoadingVoices(true);
    try {
      const cachedVoices = apiService.loadTTSVoices();
      if (cachedVoices.length > 0) {
        setVoices(cachedVoices);
      }
      const fetchedVoices = await apiService.fetchTTSVoices(provider);
      setVoices(fetchedVoices);
      apiService.saveTTSVoices(fetchedVoices);
    } catch {
      const fallback = apiService.loadTTSVoices();
      setVoices(fallback);
    } finally {
      setIsLoadingVoices(false);
    }
  }, []);

  const handleSaveSettings = useCallback(() => {
    const newSettings = { ...settings, voiceId: selectedVoice };
    setSettings(newSettings);
    localStorage.setItem('voiceSettings', JSON.stringify(newSettings));

    if (activeProvider) {
      const updatedProviders = providers.map(p =>
        p.id === activeProvider.id ? { ...p, voiceId: selectedVoice } : p
      );
      apiService.saveTTSProviders(updatedProviders);
      setProviders(updatedProviders);
      setActiveProvider(prev => prev ? { ...prev, voiceId: selectedVoice } : null);
    }
  }, [settings, selectedVoice, activeProvider, providers]);

  const handlePlayPreview = useCallback(async (voiceId: string) => {
    if (isPlaying && audioRef.current) {
      audioRef.current.pause();
      audioRef.current = null;
      setIsPlaying(false);
      return;
    }

    if (!activeProvider) return;

    const providerWithVoice: TTSProviderConfig = {
      ...activeProvider,
      voiceId,
    };

    setIsGenerating(true);
    try {
      const blob = await apiService.generateSpeech(providerWithVoice, PREVIEW_TEXT);
      if (blob) {
        const url = URL.createObjectURL(blob);
        const audio = new Audio(url);
        audio.volume = settings.volume;
        audioRef.current = audio;

        audio.onplay = () => {
          setIsPlaying(true);
          setIsGenerating(false);
        };
        audio.onended = () => {
          setIsPlaying(false);
          audioRef.current = null;
          URL.revokeObjectURL(url);
        };
        audio.onerror = () => {
          setIsPlaying(false);
          setIsGenerating(false);
          audioRef.current = null;
          URL.revokeObjectURL(url);
        };

        await audio.play();
      } else {
        setIsGenerating(false);
      }
    } catch (error) {
      console.error('试听失败:', error);
      setIsGenerating(false);
    }
  }, [activeProvider, isPlaying, settings.volume]);

  const updateSetting = useCallback(<K extends keyof VoiceSettings>(key: K, value: VoiceSettings[K]) => {
    setSettings(prev => {
      const next = { ...prev, [key]: value };
      localStorage.setItem('voiceSettings', JSON.stringify(next));
      return next;
    });
  }, []);

  const handleAutoSpeakChange = useCallback((checked: boolean) => {
    updateSetting('autoSpeak', checked);
  }, [updateSetting]);

  useEffect(() => {
    return () => {
      if (audioRef.current) {
        audioRef.current.pause();
        audioRef.current = null;
      }
    };
  }, []);

  const sectionVariants = {
    hidden: { opacity: 0, y: 20 },
    visible: (i: number) => ({
      opacity: 1,
      y: 0,
      transition: { delay: i * 0.1, duration: 0.4, ease: 'easeOut' },
    }),
  };

  const expandVariants = {
    collapsed: { height: 0, opacity: 0, overflow: 'hidden' },
    expanded: { height: 'auto', opacity: 1, overflow: 'hidden', transition: { duration: 0.3, ease: 'easeInOut' } },
    exit: { height: 0, opacity: 0, overflow: 'hidden', transition: { duration: 0.2, ease: 'easeInOut' } },
  };

  return (
    <div className="min-h-screen pb-20" style={{ background: 'var(--color-background)' }}>
      <motion.header
        className="sticky top-0 z-40 glass-effect"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
        transition={{ type: 'spring', stiffness: 300, damping: 30 }}
      >
        <div className="flex items-center justify-between px-4 py-3">
          <div className="flex items-center">
            <motion.button
              className="p-2 -ml-2 rounded-full"
              style={{ color: 'var(--color-text-primary)' }}
              onClick={() => navigate(-1)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>
            <h1 className="ml-3 text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
              语音设置
            </h1>
          </div>
          <IOSButton variant="primary" size="sm" onClick={handleSaveSettings}>
            保存
          </IOSButton>
          <motion.button
            className="ml-2 p-2 rounded-full"
            style={{ color: 'var(--color-primary)' }}
            onClick={() => navigate('/voice-call')}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
            title="开始语音通话"
          >
            <Phone className="w-5 h-5" />
          </motion.button>
        </div>
      </motion.header>

      <div className="p-4 space-y-4">
        {/* 语音选择 */}
        <motion.div custom={0} variants={sectionVariants} initial="hidden" animate="visible">
          <IOSCard
            variant="default"
            rounded="2xl"
            padding="none"
            pressable
            onClick={() => setExpandedSection(expandedSection === 'voices' ? null : 'voices')}
          >
            <div className="flex items-center justify-between p-4">
              <div className="flex items-center">
                <div
                  className="w-10 h-10 rounded-xl flex items-center justify-center"
                  style={{ background: 'var(--color-primary-light)' }}
                >
                  <Volume2 className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                </div>
                <div className="ml-3">
                  <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                    选择声音
                  </h3>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                    当前: {voices.find(v => v.id === selectedVoice)?.name || selectedVoice || '未选择'}
                  </p>
                </div>
              </div>
              <motion.div
                animate={{ rotate: expandedSection === 'voices' ? 180 : 0 }}
                transition={{ duration: 0.2 }}
              >
                <ChevronDown className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
              </motion.div>
            </div>

            <AnimatePresence>
              {expandedSection === 'voices' && (
                <motion.div
                  key="voices-content"
                  variants={expandVariants}
                  initial="collapsed"
                  animate="expanded"
                  exit="exit"
                >
                  <div className="px-4 pb-4 space-y-3">
                    {isLoadingVoices && voices.length === 0 ? (
                      <div className="flex items-center justify-center py-8">
                        <Loader2 className="w-6 h-6 animate-spin" style={{ color: 'var(--color-primary)' }} />
                        <span className="ml-2 text-sm" style={{ color: 'var(--color-text-secondary)' }}>
                          加载语音列表...
                        </span>
                      </div>
                    ) : voices.length === 0 ? (
                      <div className="text-center py-6">
                        <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>
                          暂无可用语音，请检查服务商配置
                        </p>
                      </div>
                    ) : (
                      voices.map((voice) => (
                        <motion.div
                          key={voice.id}
                          className={`p-3 rounded-xl cursor-pointer ${
                            selectedVoice === voice.id ? 'border-2' : 'border border-transparent'
                          }`}
                          style={{
                            background: selectedVoice === voice.id ? 'var(--color-primary-light)' : 'var(--color-surface)',
                            borderColor: selectedVoice === voice.id ? 'var(--color-primary)' : 'transparent',
                          }}
                          onClick={(e) => {
                            e.stopPropagation();
                            setSelectedVoice(voice.id);
                          }}
                          whileHover={{ scale: 1.02 }}
                          whileTap={{ scale: 0.98 }}
                        >
                          <div className="flex items-center justify-between">
                            <div className="flex-1">
                              <div className="flex items-center">
                                <h4 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>
                                  {voice.name}
                                </h4>
                                {selectedVoice === voice.id && (
                                  <motion.div
                                    className="ml-2"
                                    initial={{ scale: 0 }}
                                    animate={{ scale: 1 }}
                                    transition={{ type: 'spring', stiffness: 300, damping: 20 }}
                                  >
                                    <Check className="w-4 h-4" style={{ color: 'var(--color-primary)' }} />
                                  </motion.div>
                                )}
                              </div>
                              {voice.description && (
                                <p className="text-xs mt-1" style={{ color: 'var(--color-text-secondary)' }}>
                                  {voice.description}
                                </p>
                              )}
                              {voice.language && (
                                <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                                  支持: {voice.language}
                                </p>
                              )}
                            </div>
                            <motion.button
                              className="p-2 rounded-full"
                              style={{ background: 'var(--color-primary)' }}
                              onClick={(e) => {
                                e.stopPropagation();
                                handlePlayPreview(voice.id);
                              }}
                              whileHover={{ scale: 1.1 }}
                              whileTap={{ scale: 0.9 }}
                              disabled={isGenerating}
                            >
                              {isGenerating && isPlaying && selectedVoice === voice.id ? (
                                <Loader2 className="w-4 h-4 text-white animate-spin" />
                              ) : isPlaying && selectedVoice === voice.id ? (
                                <Pause className="w-4 h-4 text-white" />
                              ) : (
                                <Play className="w-4 h-4 text-white" />
                              )}
                            </motion.button>
                          </div>
                        </motion.div>
                      ))
                    )}
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </IOSCard>
        </motion.div>

        {/* 语音参数设置 */}
        <motion.div custom={1} variants={sectionVariants} initial="hidden" animate="visible">
          <IOSCard
            variant="default"
            rounded="2xl"
            padding="none"
            pressable
            onClick={() => setExpandedSection(expandedSection === 'settings' ? null : 'settings')}
          >
            <div className="flex items-center justify-between p-4">
              <div className="flex items-center">
                <div
                  className="w-10 h-10 rounded-xl flex items-center justify-center"
                  style={{ background: 'var(--color-secondary-light)' }}
                >
                  <Sliders className="w-5 h-5" style={{ color: 'var(--color-secondary)' }} />
                </div>
                <div className="ml-3">
                  <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                    语音参数
                  </h3>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                    调整语速、音调、音量
                  </p>
                </div>
              </div>
              <motion.div
                animate={{ rotate: expandedSection === 'settings' ? 180 : 0 }}
                transition={{ duration: 0.2 }}
              >
                <ChevronDown className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
              </motion.div>
            </div>

            <AnimatePresence>
              {expandedSection === 'settings' && (
                <motion.div
                  key="settings-content"
                  variants={expandVariants}
                  initial="collapsed"
                  animate="expanded"
                  exit="exit"
                >
                  <div className="px-4 pb-4 space-y-4">
                    {/* 语速 */}
                    <div>
                      <div className="flex items-center justify-between mb-2">
                        <label className="text-sm font-medium" style={{ color: 'var(--color-text-primary)' }}>
                          语速
                        </label>
                        <span className="text-sm" style={{ color: 'var(--color-primary)' }}>
                          {settings.speed.toFixed(1)}x
                        </span>
                      </div>
                      <input
                        type="range"
                        min="0.5"
                        max="2.0"
                        step="0.1"
                        value={settings.speed}
                        onChange={(e) => updateSetting('speed', parseFloat(e.target.value))}
                        className="w-full h-2 rounded-full appearance-none cursor-pointer"
                        style={{ background: 'var(--color-primary-light)' }}
                      />
                      <div className="flex justify-between mt-1">
                        <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>慢</span>
                        <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>快</span>
                      </div>
                    </div>

                    {/* 音调 */}
                    <div>
                      <div className="flex items-center justify-between mb-2">
                        <label className="text-sm font-medium" style={{ color: 'var(--color-text-primary)' }}>
                          音调
                        </label>
                        <span className="text-sm" style={{ color: 'var(--color-primary)' }}>
                          {settings.pitch.toFixed(1)}x
                        </span>
                      </div>
                      <input
                        type="range"
                        min="0.5"
                        max="2.0"
                        step="0.1"
                        value={settings.pitch}
                        onChange={(e) => updateSetting('pitch', parseFloat(e.target.value))}
                        className="w-full h-2 rounded-full appearance-none cursor-pointer"
                        style={{ background: 'var(--color-secondary-light)' }}
                      />
                      <div className="flex justify-between mt-1">
                        <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>低</span>
                        <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>高</span>
                      </div>
                    </div>

                    {/* 音量 */}
                    <div>
                      <div className="flex items-center justify-between mb-2">
                        <label className="text-sm font-medium" style={{ color: 'var(--color-text-primary)' }}>
                          音量
                        </label>
                        <span className="text-sm" style={{ color: 'var(--color-primary)' }}>
                          {Math.round(settings.volume * 100)}%
                        </span>
                      </div>
                      <input
                        type="range"
                        min="0"
                        max="1"
                        step="0.1"
                        value={settings.volume}
                        onChange={(e) => updateSetting('volume', parseFloat(e.target.value))}
                        className="w-full h-2 rounded-full appearance-none cursor-pointer"
                        style={{ background: 'var(--color-tertiary-light)' }}
                      />
                      <div className="flex justify-between mt-1">
                        <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>静音</span>
                        <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>最大</span>
                      </div>
                    </div>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </IOSCard>
        </motion.div>

        {/* 自动朗读 */}
        <motion.div custom={2} variants={sectionVariants} initial="hidden" animate="visible">
          <IOSCard variant="default" rounded="2xl" padding="md">
            <div className="flex items-center justify-between">
              <div className="flex items-center">
                <div
                  className="w-10 h-10 rounded-xl flex items-center justify-center"
                  style={{ background: 'var(--color-tertiary-light)' }}
                >
                  <Mic className="w-5 h-5" style={{ color: 'var(--color-tertiary)' }} />
                </div>
                <div className="ml-3">
                  <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                    自动朗读
                  </h3>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                    AI回复时自动播放语音
                  </p>
                </div>
              </div>
              <IOSSwitch
                checked={settings.autoSpeak}
                onChange={handleAutoSpeakChange}
              />
            </div>
          </IOSCard>
        </motion.div>

        {/* 服务商信息 */}
        <motion.div custom={3} variants={sectionVariants} initial="hidden" animate="visible">
          <IOSCard variant="default" rounded="2xl" padding="md">
            <div className="flex items-center">
              <div
                className="w-10 h-10 rounded-xl flex items-center justify-center"
                style={{ background: 'var(--color-primary-light)' }}
              >
                <Settings className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
              </div>
              <div className="ml-3 flex-1">
                <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                  语音服务商
                </h3>
                <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                  当前: {activeProvider?.name || '未配置'} ({providerTypeLabels[activeProvider?.type || ''] || activeProvider?.type || '未知'})
                </p>
              </div>
              <IOSButton
                variant="ghost"
                size="sm"
                onClick={() => navigate('/provider')}
              >
                更换
              </IOSButton>
            </div>
          </IOSCard>
        </motion.div>

        {/* 提示信息 */}
        <motion.div custom={4} variants={sectionVariants} initial="hidden" animate="visible">
          <IOSCard variant="default" rounded="2xl" padding="md">
            <p className="text-xs" style={{ color: 'var(--color-text-secondary)' }}>
              💡 语音设置会影响AI伴侣的说话方式。您可以在服务商配置页面添加更多语音服务商，如Fish Audio、悟声等。
            </p>
          </IOSCard>
        </motion.div>
      </div>
    </div>
  );
};

export default VoicePage;
