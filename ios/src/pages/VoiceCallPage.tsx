import React, { useState, useEffect, useRef, useCallback } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import {
  ArrowLeft, Mic, MicOff, Phone, PhoneOff, Volume2, VolumeX,
  Settings, AlertCircle, CheckCircle2, Loader2, RefreshCw, HelpCircle,
  Radio,
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import { apiService, TTSProviderConfig } from '../services/api';

// ================================================================
// 类型定义
// ================================================================
type CallState = 'idle' | 'listening' | 'thinking' | 'speaking' | 'error';
type AsrEngine = 'web-speech' | 'none';

// Web Speech API 类型扩展 (部分浏览器支持)
interface SpeechRecognitionEvent extends Event {
  results: SpeechRecognitionResultList;
  resultIndex: number;
}
interface SpeechRecognitionResultList {
  length: number;
  [index: number]: SpeechRecognitionResult;
}
interface SpeechRecognitionResult {
  isFinal: boolean;
  length: number;
  [index: number]: { transcript: string; confidence: number };
}
interface SpeechRecognitionErrorEvent extends Event {
  error: string;
  message?: string;
}
interface SpeechRecognitionInstance extends EventTarget {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  start(): void;
  stop(): void;
  abort(): void;
  onresult: ((this: SpeechRecognitionInstance, ev: SpeechRecognitionEvent) => void) | null;
  onerror: ((this: SpeechRecognitionInstance, ev: SpeechRecognitionErrorEvent) => void) | null;
  onend: ((this: SpeechRecognitionInstance, ev: Event) => void) | null;
  onstart: ((this: SpeechRecognitionInstance, ev: Event) => void) | null;
}

declare global {
  interface Window {
    SpeechRecognition?: { new (): SpeechRecognitionInstance };
    webkitSpeechRecognition?: { new (): SpeechRecognitionInstance };
  }
}

// ================================================================
// ASR 引擎检测
// ================================================================
const detectAsrEngine = (): { engine: AsrEngine; available: boolean; reason: string } => {
  if (typeof window === 'undefined') {
    return { engine: 'none', available: false, reason: 'SSR 环境不可用' };
  }
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (SR) {
    return { engine: 'web-speech', available: true, reason: '浏览器内置 Web Speech API' };
  }
  return {
    engine: 'none',
    available: false,
    reason: '当前浏览器不支持 Web Speech API，请使用 Chrome / Edge / Safari',
  };
};

const STATE_LABELS: Record<CallState, string> = {
  idle: '准备就绪',
  listening: '正在聆听...',
  thinking: 'AI 思考中...',
  speaking: 'AI 回复中...',
  error: '发生错误',
};

// ================================================================
// 主页面
// ================================================================
const VoiceCallPage: React.FC = () => {
  const navigate = useNavigate();
  const [callState, setCallState] = useState<CallState>('idle');
  const [muted, setMuted] = useState(false);
  const [speakerOn, setSpeakerOn] = useState(true);
  const [userText, setUserText] = useState('');
  const [aiText, setAiText] = useState('');
  const [errorMsg, setErrorMsg] = useState<string>('');
  const [asrStatus] = useState(() => detectAsrEngine());
  const [callSeconds, setCallSeconds] = useState(0);
  const [showHelp, setShowHelp] = useState(false);

  // Provider
  const [activeProvider, setActiveProvider] = useState<TTSProviderConfig | null>(null);
  const [chatProvider, setChatProvider] = useState<{ baseUrl: string; apiKey: string; model: string } | null>(null);

  // Refs
  const recognitionRef = useRef<SpeechRecognitionInstance | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const messagesRef = useRef<{ role: 'user' | 'assistant' | 'system'; content: string }[]>([]);
  const callTimerRef = useRef<number | null>(null);
  const isCancelledRef = useRef(false);

  // ================================================================
  // 初始化
  // ================================================================
  useEffect(() => {
    const tts = apiService.loadTTSProviders().find(p => p.isActive)
      || apiService.loadTTSProviders()[0]
      || null;
    setActiveProvider(tts);

    // 加载 Chat 提供方
    try {
      const saved = localStorage.getItem('currentAiProvider');
      if (saved) {
        const list = JSON.parse(saved);
        const active = list.find((p: any) => p.isActive) || list[0];
        if (active) {
          setChatProvider({
            baseUrl: active.baseUrl || '',
            apiKey: active.apiKey || '',
            model: active.model || 'gpt-4',
          });
        }
      }
    } catch {
      // ignore
    }

    return () => stopCall();
  }, []);

  // ================================================================
  // 通话计时
  // ================================================================
  useEffect(() => {
    if (callState === 'idle') {
      if (callTimerRef.current) {
        clearInterval(callTimerRef.current);
        callTimerRef.current = null;
      }
      setCallSeconds(0);
    }
  }, [callState]);

  // ================================================================
  // 启动 / 挂断
  // ================================================================
  const startCall = useCallback(() => {
    if (!asrStatus.available) {
      setErrorMsg(asrStatus.reason);
      setCallState('error');
      return;
    }
    if (!activeProvider) {
      setErrorMsg('请先在 TTS 设置中配置语音服务');
      setCallState('error');
      return;
    }
    if (!chatProvider || !chatProvider.apiKey) {
      setErrorMsg('请先在设置中配置 AI 模型');
      setCallState('error');
      return;
    }

    isCancelledRef.current = false;
    messagesRef.current = [
      {
        role: 'system',
        content: '你是 ALin，一个温柔体贴的 AI 伴侣。用温暖、亲切的语气回复用户。回复要简洁自然，适合语音朗读，不要使用 markdown 格式。',
      },
    ];
    setUserText('');
    setAiText('');
    setErrorMsg('');

    // 启动计时
    callTimerRef.current = window.setInterval(() => {
      setCallSeconds(s => s + 1);
    }, 1000);

    startListening();
  }, [asrStatus, activeProvider, chatProvider]);

  const stopCall = useCallback(() => {
    isCancelledRef.current = true;
    if (recognitionRef.current) {
      try { recognitionRef.current.abort(); } catch { /* */ }
      recognitionRef.current = null;
    }
    if (audioRef.current) {
      try { audioRef.current.pause(); } catch { /* */ }
      audioRef.current = null;
    }
    if (callTimerRef.current) {
      clearInterval(callTimerRef.current);
      callTimerRef.current = null;
    }
    setCallState('idle');
  }, []);

  // ================================================================
  // 语音识别 (Web Speech API)
  // ================================================================
  const startListening = useCallback(() => {
    if (muted) {
      // 静音时不断重试
      setTimeout(() => {
        if (!isCancelledRef.current) startListening();
      }, 1000);
      return;
    }
    if (!asrStatus.available) {
      setErrorMsg(asrStatus.reason);
      setCallState('error');
      return;
    }

    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) return;

    try {
      const recognition = new SR();
      recognition.lang = 'zh-CN';
      recognition.continuous = false;
      recognition.interimResults = true;

      recognition.onstart = () => {
        if (!isCancelledRef.current) {
          setCallState('listening');
          setUserText('');
        }
      };

      recognition.onresult = (event: SpeechRecognitionEvent) => {
        let finalText = '';
        let interimText = '';
        for (let i = event.resultIndex; i < event.results.length; i++) {
          const result = event.results[i];
          if (result.isFinal) {
            finalText += result[0].transcript;
          } else {
            interimText += result[0].transcript;
          }
        }
        if (finalText) {
          setUserText(prev => prev + finalText);
          sendToAi(finalText);
        } else if (interimText) {
          setUserText(interimText);
        }
      };

      recognition.onerror = (event: SpeechRecognitionErrorEvent) => {
        if (isCancelledRef.current) return;
        console.warn('[VoiceCall] ASR error:', event.error);

        // 'no-speech' / 'aborted' 静默重试
        if (event.error === 'no-speech' || event.error === 'aborted') {
          setTimeout(() => {
            if (!isCancelledRef.current) startListening();
          }, 500);
          return;
        }

        // 'not-allowed' / 'service-not-allowed' 权限问题
        if (event.error === 'not-allowed' || event.error === 'service-not-allowed') {
          setErrorMsg('请授予麦克风权限后重试');
          setCallState('error');
          return;
        }

        // 其他错误 - 重试
        setErrorMsg(`识别错误: ${event.error}`);
        setTimeout(() => {
          if (!isCancelledRef.current) startListening();
        }, 1500);
      };

      recognition.onend = () => {
        if (isCancelledRef.current) return;
        // 如果还没进入下一阶段，重启识别
        if (callState === 'listening' || callState === 'idle') {
          setTimeout(() => {
            if (!isCancelledRef.current) startListening();
          }, 300);
        }
      };

      recognitionRef.current = recognition;
      recognition.start();
    } catch (e) {
      console.error('[VoiceCall] Failed to start recognition:', e);
      setErrorMsg(`无法启动语音识别: ${e instanceof Error ? e.message : String(e)}`);
      setCallState('error');
    }
  }, [muted, asrStatus, callState]);

  // ================================================================
  // AI 对话
  // ================================================================
  const sendToAi = useCallback(async (userMsg: string) => {
    if (!chatProvider) return;
    setCallState('thinking');
    setAiText('思考中...');

    messagesRef.current.push({ role: 'user', content: userMsg });

    try {
      const response = await fetch(`${chatProvider.baseUrl.replace(/\/$/, '')}/v1/chat/completions`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${chatProvider.apiKey}`,
        },
        body: JSON.stringify({
          model: chatProvider.model,
          messages: messagesRef.current,
          stream: false,
        }),
      });

      if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`);
      }

      const data = await response.json();
      const reply = data.choices?.[0]?.message?.content || '';
      if (!reply) {
        throw new Error('AI 回复为空');
      }

      messagesRef.current.push({ role: 'assistant', content: reply });
      setAiText(reply);
      await speakText(reply);
    } catch (e) {
      console.error('[VoiceCall] AI error:', e);
      setErrorMsg(`AI 出错: ${e instanceof Error ? e.message : String(e)}`);
      setCallState('error');
      setTimeout(() => {
        if (!isCancelledRef.current) startListening();
      }, 2000);
    }
  }, [chatProvider, startListening]);

  // ================================================================
  // TTS 播放
  // ================================================================
  const speakText = useCallback(async (text: string) => {
    if (!activeProvider) return;
    if (!speakerOn) {
      // 静音模式：直接进入下一轮
      setTimeout(() => {
        if (!isCancelledRef.current) startListening();
      }, 1000);
      return;
    }

    setCallState('speaking');
    try {
      const blob = await apiService.generateSpeech(activeProvider, text);
      if (!blob) throw new Error('TTS 返回为空');
      const url = URL.createObjectURL(blob);
      const audio = new Audio(url);
      audio.volume = 1.0;
      audioRef.current = audio;

      audio.onended = () => {
        URL.revokeObjectURL(url);
        audioRef.current = null;
        if (!isCancelledRef.current) {
          setTimeout(() => startListening(), 300);
        }
      };
      audio.onerror = () => {
        URL.revokeObjectURL(url);
        audioRef.current = null;
        if (!isCancelledRef.current) {
          setTimeout(() => startListening(), 1000);
        }
      };
      await audio.play();
    } catch (e) {
      console.error('[VoiceCall] TTS error:', e);
      setErrorMsg(`TTS 出错: ${e instanceof Error ? e.message : String(e)}`);
      setTimeout(() => {
        if (!isCancelledRef.current) startListening();
      }, 1500);
    }
  }, [activeProvider, speakerOn, startListening]);

  // ================================================================
  // 切换静音 / 扬声器
  // ================================================================
  const toggleMute = () => setMuted(m => !m);
  const toggleSpeaker = () => setSpeakerOn(s => !s);

  const formatTime = (s: number) => {
    const m = Math.floor(s / 60);
    const sec = s % 60;
    return `${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}`;
  };

  // ================================================================
  // 渲染
  // ================================================================
  return (
    <div className="min-h-screen pb-20" style={{ background: 'var(--color-background)' }}>
      {/* 顶部 */}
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
              onClick={() => { stopCall(); navigate(-1); }}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>
            <h1 className="ml-3 text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
              语音通话
            </h1>
          </div>
          <div className="flex items-center gap-3">
            <span className="text-sm font-mono" style={{ color: 'var(--color-text-secondary)' }}>
              {formatTime(callSeconds)}
            </span>
            <motion.button
              className="p-2 rounded-full"
              style={{ color: 'var(--color-primary)' }}
              onClick={() => setShowHelp(true)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <HelpCircle className="w-5 h-5" />
            </motion.button>
          </div>
        </div>
      </motion.header>

      <div className="p-4 flex flex-col items-center" style={{ minHeight: 'calc(100vh - 80px)' }}>
        {/* 头像 + 状态 */}
        <motion.div
          className="mt-8 mb-6"
          initial={{ scale: 0.9, opacity: 0 }}
          animate={{ scale: 1, opacity: 1 }}
          transition={{ type: 'spring', stiffness: 200 }}
        >
          <div
            className="w-32 h-32 rounded-full flex items-center justify-center"
            style={{
              background: 'linear-gradient(135deg, var(--color-primary), var(--color-secondary))',
              boxShadow: callState === 'listening' || callState === 'speaking'
                ? '0 0 40px rgba(var(--color-primary-rgb), 0.5)'
                : '0 4px 12px rgba(0,0,0,0.1)',
              transition: 'box-shadow 0.3s',
            }}
          >
            <Radio className="w-16 h-16 text-white" />
          </div>
        </motion.div>

        <h2 className="text-xl font-bold mb-2" style={{ color: 'var(--color-text-primary)' }}>
          ALin
        </h2>
        <p
          className="text-sm mb-6"
          style={{
            color: callState === 'error' ? 'var(--color-error)' : 'var(--color-primary)',
          }}
        >
          {errorMsg || STATE_LABELS[callState]}
        </p>

        {/* 字幕区 */}
        <IOSCard
          variant="default"
          rounded="2xl"
          padding="md"
          className="w-full max-w-md mb-6"
        >
          <div className="space-y-3">
            <div>
              <div
                className="text-xs mb-1"
                style={{ color: 'var(--color-text-secondary)' }}
              >
                🧑 你说
              </div>
              <div
                className="text-sm"
                style={{ color: userText ? 'var(--color-text-primary)' : 'var(--color-text-tertiary)' }}
              >
                {userText || '等待您的语音...'}
              </div>
            </div>
            <div
              className="border-t pt-3"
              style={{ borderColor: 'var(--color-border)' }}
            >
              <div
                className="text-xs mb-1"
                style={{ color: 'var(--color-text-secondary)' }}
              >
                💬 ALin 回复
              </div>
              <div
                className="text-sm"
                style={{ color: aiText ? 'var(--color-text-primary)' : 'var(--color-text-tertiary)' }}
              >
                {aiText || '点击下方按钮开始通话'}
              </div>
            </div>
          </div>
        </IOSCard>

        {/* 主按钮 */}
        {callState === 'idle' || callState === 'error' ? (
          <IOSButton
            variant="primary"
            size="lg"
            onClick={startCall}
            disabled={!asrStatus.available}
            className="w-48 h-14 text-lg"
          >
            <Phone className="w-5 h-5 mr-2" />
            开始通话
          </IOSButton>
        ) : (
          <IOSButton
            variant="danger"
            size="lg"
            onClick={stopCall}
            className="w-48 h-14 text-lg"
          >
            <PhoneOff className="w-5 h-5 mr-2" />
            结束通话
          </IOSButton>
        )}

        {/* 控制栏 */}
        <div className="flex gap-4 mt-8">
          <motion.button
            className="w-14 h-14 rounded-full flex items-center justify-center"
            style={{
              background: muted ? 'var(--color-error-light)' : 'var(--color-surface)',
              color: muted ? 'var(--color-error)' : 'var(--color-text-primary)',
            }}
            onClick={toggleMute}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            {muted ? <MicOff className="w-6 h-6" /> : <Mic className="w-6 h-6" />}
          </motion.button>
          <motion.button
            className="w-14 h-14 rounded-full flex items-center justify-center"
            style={{
              background: !speakerOn ? 'var(--color-warning-light)' : 'var(--color-surface)',
              color: 'var(--color-text-primary)',
            }}
            onClick={toggleSpeaker}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            {speakerOn ? <Volume2 className="w-6 h-6" /> : <VolumeX className="w-6 h-6" />}
          </motion.button>
        </div>

        {/* 状态提示 */}
        <AnimatePresence>
          {callState === 'error' && errorMsg && (
            <motion.div
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0 }}
              className="mt-6 w-full max-w-md"
            >
              <IOSCard variant="default" rounded="xl" padding="md">
                <div className="flex items-start gap-3">
                  <AlertCircle className="w-5 h-5 flex-shrink-0 mt-0.5" style={{ color: 'var(--color-error)' }} />
                  <div className="flex-1 text-sm" style={{ color: 'var(--color-text-primary)' }}>
                    {errorMsg}
                  </div>
                  <button
                    className="text-sm font-semibold"
                    style={{ color: 'var(--color-primary)' }}
                    onClick={() => { setErrorMsg(''); setCallState('idle'); }}
                  >
                    重试
                  </button>
                </div>
              </IOSCard>
            </motion.div>
          )}
        </AnimatePresence>

        {/* 引擎状态 */}
        <div className="mt-8 w-full max-w-md">
          <div
            className="text-xs flex items-center gap-2"
            style={{ color: 'var(--color-text-secondary)' }}
          >
            {asrStatus.available ? (
              <CheckCircle2 className="w-4 h-4" style={{ color: 'var(--color-success)' }} />
            ) : (
              <AlertCircle className="w-4 h-4" style={{ color: 'var(--color-warning)' }} />
            )}
            识别引擎: {asrStatus.engine === 'web-speech' ? 'Web Speech API' : '不可用'}
            {asrStatus.available ? ' (在线)' : ''}
          </div>
          <div
            className="text-xs mt-1"
            style={{ color: 'var(--color-text-tertiary)' }}
          >
            注意: Web Speech API 在 Chrome/Edge 中使用 Google 在线识别, Safari 使用系统本地识别。
          </div>
        </div>
      </div>

      {/* 帮助弹窗 */}
      <AnimatePresence>
        {showHelp && (
          <motion.div
            className="fixed inset-0 z-50 flex items-end sm:items-center justify-center"
            style={{ background: 'rgba(0,0,0,0.5)' }}
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setShowHelp(false)}
          >
            <motion.div
              className="w-full max-w-md max-h-[80vh] overflow-y-auto rounded-t-3xl sm:rounded-3xl p-6"
              style={{ background: 'var(--color-surface)' }}
              initial={{ y: 100 }}
              animate={{ y: 0 }}
              exit={{ y: 100 }}
              onClick={e => e.stopPropagation()}
            >
              <h2 className="text-lg font-bold mb-4" style={{ color: 'var(--color-text-primary)' }}>
                📖 语音通话使用说明
              </h2>
              <div className="space-y-3 text-sm" style={{ color: 'var(--color-text-secondary)' }}>
                <p><strong>🌐 Web Speech API</strong></p>
                <p>浏览器内置的语音识别，无需下载任何模型。</p>
                <ul className="list-disc list-inside space-y-1 ml-2">
                  <li>Chrome / Edge: 使用 Google 在线识别 (需联网)</li>
                  <li>Safari: 使用系统本地识别 (完全离线)</li>
                  <li>Firefox: 不支持</li>
                </ul>
                <p className="mt-4"><strong>🎙 麦克风权限</strong></p>
                <p>首次使用会弹出授权请求, 请选择「允许」。</p>
                <p className="mt-4"><strong>🔇 静音模式</strong></p>
                <p>点击麦克风图标切换, 静音时不会识别语音但会继续播放 AI 回复。</p>
                <p className="mt-4"><strong>🔊 扬声器模式</strong></p>
                <p>关闭后 AI 回复不会播放语音, 但对话继续。</p>
                <p className="mt-4"><strong>⚙️ 必要配置</strong></p>
                <ul className="list-disc list-inside space-y-1 ml-2">
                  <li>在「语音设置」中配置 TTS 提供方</li>
                  <li>在「AI 设置」中配置 Chat 提供方</li>
                </ul>
                <p className="mt-4"><strong>🐛 常见问题</strong></p>
                <p><strong>Q: 没有声音?</strong><br/>检查浏览器自动播放策略, 部分浏览器需要先有用户交互。</p>
                <p><strong>Q: 一直说"思考中"?</strong><br/>检查 AI 设置中的 API Key 是否有效, 网络是否通畅。</p>
                <p><strong>Q: 识别不准确?</strong><br/>尝试说话时距离麦克风 10-20cm, 降低环境噪音。</p>
              </div>
              <div className="mt-6">
                <IOSButton variant="primary" size="md" onClick={() => setShowHelp(false)} className="w-full">
                  我知道了
                </IOSButton>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

export default VoiceCallPage;
