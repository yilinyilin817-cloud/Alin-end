import { useState, useEffect, useRef, useCallback } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import {
  Timer,
  Play,
  Pause,
  RotateCcw,
  Check,
  Clock,
  Flame,
  Coffee,
  Target,
  TrendingUp,
  Calendar,
  Award,
} from 'lucide-react';
import IOSNavbar from '../components/layout/IOSNavbar';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import { useChatStore } from '../stores/chatStore';

interface FocusType {
  id: string;
  label: string;
  duration: number;
  icon: React.ReactNode;
  color: string;
}

interface FocusSession {
  id: string;
  characterId: string;
  focusTypeId: string;
  duration: number;
  completedAt: number;
}

type TabType = 'timer' | 'history' | 'stats';
type TimerStatus = 'idle' | 'running' | 'paused';

const FOCUS_TYPES: FocusType[] = [
  { id: 'quick', label: '快速专注', duration: 15 * 60, icon: <Clock size={18} />, color: '#FF9800' },
  { id: 'pomodoro', label: '番茄钟', duration: 25 * 60, icon: <Timer size={18} />, color: '#E91E63' },
  { id: 'deep', label: '深度工作', duration: 50 * 60, icon: <Target size={18} />, color: '#5C6BC0' },
];

const ENCOURAGING_MESSAGES = [
  '加油，你做得很棒！✨',
  '专注的你最迷人了～',
  '坚持就是胜利！💪',
  '我在旁边陪着你哦～',
  '好好努力，休息时我给你讲故事～',
  '你认真的样子真好看！',
];

const BREAK_MESSAGES = [
  '辛苦啦，休息一下吧～喝杯水☕',
  '做得太棒了！站起来活动活动～',
  '专注完成！要不要和我聊聊天？',
  '该休息眼睛啦，看看远处的风景～',
  '厉害！你今天状态好好呀～',
];

const SVG_SIZE = 240;
const STROKE_WIDTH = 10;
const RADIUS = (SVG_SIZE - STROKE_WIDTH) / 2;
const CIRCUMFERENCE = 2 * Math.PI * RADIUS;

const getStorageKey = (characterId: string) =>
  `alin_focus_sessions_${characterId}`;

const loadSessions = (characterId: string): FocusSession[] => {
  try {
    const raw = localStorage.getItem(getStorageKey(characterId));
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
};

const saveSessions = (characterId: string, sessions: FocusSession[]) => {
  localStorage.setItem(getStorageKey(characterId), JSON.stringify(sessions));
};

const formatTime = (seconds: number): string => {
  const m = Math.floor(seconds / 60);
  const s = seconds % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
};

const formatDate = (timestamp: number): string => {
  const d = new Date(timestamp);
  const month = d.getMonth() + 1;
  const day = d.getDate();
  const hours = String(d.getHours()).padStart(2, '0');
  const minutes = String(d.getMinutes()).padStart(2, '0');
  return `${month}月${day}日 ${hours}:${minutes}`;
};

const isSameDay = (a: number, b: number): boolean => {
  const da = new Date(a);
  const db = new Date(b);
  return (
    da.getFullYear() === db.getFullYear() &&
    da.getMonth() === db.getMonth() &&
    da.getDate() === db.getDate()
  );
};

const getStreakDays = (sessions: FocusSession[]): number => {
  if (sessions.length === 0) return 0;
  const sorted = [...sessions].sort((a, b) => b.completedAt - a.completedAt);
  const uniqueDays = new Set(
    sorted.map((s) => {
      const d = new Date(s.completedAt);
      return `${d.getFullYear()}-${d.getMonth()}-${d.getDate()}`;
    })
  );
  const dayList = Array.from(uniqueDays).sort().reverse();
  const today = new Date();
  const todayKey = `${today.getFullYear()}-${today.getMonth()}-${today.getDate()}`;
  if (dayList[0] !== todayKey) {
    const yesterday = new Date(today.getTime() - 86400000);
    const yesterdayKey = `${yesterday.getFullYear()}-${yesterday.getMonth()}-${yesterday.getDate()}`;
    if (dayList[0] !== yesterdayKey) return 0;
  }
  let streak = 0;
  for (let i = 0; i < dayList.length; i++) {
    const parts = dayList[i].split('-').map(Number);
    const expected = new Date(today.getTime() - (streak === 0 && dayList[0] === todayKey ? 0 : streak * 86400000));
    const expectedKey = `${expected.getFullYear()}-${expected.getMonth()}-${expected.getDate()}`;
    if (dayList[i] === expectedKey || (streak === 0 && dayList[0] === todayKey)) {
      streak++;
    } else {
      break;
    }
  }
  return streak;
};

const FocusModePage: React.FC = () => {
  const navigate = useNavigate();
  const { currentCharacter } = useChatStore();
  const characterId = currentCharacter?.id || '1';
  const characterName = currentCharacter?.name || '小雪';

  const [activeTab, setActiveTab] = useState<TabType>('timer');
  const [selectedType, setSelectedType] = useState<FocusType>(FOCUS_TYPES[1]);
  const [timeLeft, setTimeLeft] = useState(FOCUS_TYPES[1].duration);
  const [timerStatus, setTimerStatus] = useState<TimerStatus>('idle');
  const [sessions, setSessions] = useState<FocusSession[]>([]);
  const [showBreak, setShowBreak] = useState(false);
  const [companionMsg, setCompanionMsg] = useState(ENCOURAGING_MESSAGES[0]);
  const [completedCount, setCompletedCount] = useState(0);

  const intervalRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);

  useEffect(() => {
    setSessions(loadSessions(characterId));
  }, [characterId]);

  const progress = 1 - timeLeft / selectedType.duration;
  const strokeDashoffset = CIRCUMFERENCE * (1 - progress);

  const clearTimer = useCallback(() => {
    if (intervalRef.current) {
      clearInterval(intervalRef.current);
      intervalRef.current = null;
    }
  }, []);

  const handleSessionComplete = useCallback(() => {
    clearTimer();
    setTimerStatus('idle');

    const newSession: FocusSession = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
      characterId,
      focusTypeId: selectedType.id,
      duration: selectedType.duration,
      completedAt: Date.now(),
    };

    const updated = [...sessions, newSession];
    setSessions(updated);
    saveSessions(characterId, updated);
    setCompletedCount((c) => c + 1);
    setShowBreak(true);

    try {
      audioRef.current = new Audio('data:audio/wav;base64,UklGRiQAAABXQVZFZm10IBAAAAABAAEARKwAAIhYAQACABAAZGF0YQAAAAA=');
      audioRef.current.play().catch(() => {});
    } catch {}
  }, [clearTimer, characterId, selectedType, sessions]);

  useEffect(() => {
    if (timerStatus === 'running') {
      intervalRef.current = setInterval(() => {
        setTimeLeft((prev) => {
          if (prev <= 1) {
            handleSessionComplete();
            return 0;
          }
          return prev - 1;
        });
      }, 1000);
    }
    return clearTimer;
  }, [timerStatus, clearTimer, handleSessionComplete]);

  useEffect(() => {
    const idx = Math.floor(Math.random() * ENCOURAGING_MESSAGES.length);
    setCompanionMsg(ENCOURAGING_MESSAGES[idx]);
  }, [timerStatus]);

  const handleStart = () => {
    if (timerStatus === 'idle' || timerStatus === 'paused') {
      setTimerStatus('running');
      setShowBreak(false);
    }
  };

  const handlePause = () => {
    setTimerStatus('paused');
  };

  const handleReset = () => {
    clearTimer();
    setTimerStatus('idle');
    setTimeLeft(selectedType.duration);
    setShowBreak(false);
  };

  const handleTypeChange = (type: FocusType) => {
    if (timerStatus === 'running') return;
    setSelectedType(type);
    setTimeLeft(type.duration);
    setTimerStatus('idle');
    setShowBreak(false);
  };

  const handleBreakDismiss = () => {
    setShowBreak(false);
  };

  const todayStart = new Date();
  todayStart.setHours(0, 0, 0, 0);
  const todayTimestamp = todayStart.getTime();

  const todaySessions = sessions.filter((s) => s.completedAt >= todayTimestamp);
  const todayMinutes = todaySessions.reduce((sum, s) => sum + s.duration, 0) / 60;

  const weekStart = new Date(todayStart);
  weekStart.setDate(weekStart.getDate() - weekStart.getDay());
  const weekTimestamp = weekStart.getTime();
  const weekSessions = sessions.filter((s) => s.completedAt >= weekTimestamp);
  const weekMinutes = weekSessions.reduce((sum, s) => sum + s.duration, 0) / 60;

  const streak = getStreakDays(sessions);

  const tabs: { key: TabType; label: string; icon: React.ReactNode }[] = [
    { key: 'timer', label: '专注', icon: <Timer size={18} /> },
    { key: 'history', label: '记录', icon: <Clock size={18} /> },
    { key: 'stats', label: '统计', icon: <TrendingUp size={18} /> },
  ];

  const sortedSessions = [...sessions].sort((a, b) => b.completedAt - a.completedAt);

  return (
    <div
      className="min-h-screen pb-8"
      style={{ background: 'var(--color-background)' }}
    >
      <IOSNavbar
        title="专注模式"
        showBackButton
        onBack={() => navigate(-1)}
      />

      <div className="px-4 pt-4">
        <AnimatePresence mode="wait">
          {showBreak && (
            <motion.div
              initial={{ opacity: 0, y: -20, scale: 0.95 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: -20, scale: 0.95 }}
              className="mb-4"
            >
              <IOSCard variant="elevated" className="overflow-hidden">
                <div
                  className="p-4 rounded-xl"
                  style={{
                    background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)',
                  }}
                >
                  <div className="flex items-center gap-3 mb-3">
                    <div
                      className="w-10 h-10 rounded-full flex items-center justify-center"
                      style={{ background: 'rgba(255,255,255,0.2)' }}
                    >
                      <Coffee className="w-5 h-5 text-white" />
                    </div>
                    <div>
                      <p className="text-white font-semibold text-sm">
                        专注完成！🎉
                      </p>
                      <p className="text-white/80 text-xs">
                        {BREAK_MESSAGES[Math.floor(Math.random() * BREAK_MESSAGES.length)]}
                      </p>
                    </div>
                  </div>
                  <div className="flex gap-2">
                    <IOSButton
                      variant="ghost"
                      size="sm"
                      className="flex-1 !text-white !bg-white/20 hover:!bg-white/30"
                      onClick={handleBreakDismiss}
                      icon={<Coffee size={14} />}
                    >
                      休息5分钟
                    </IOSButton>
                    <IOSButton
                      variant="ghost"
                      size="sm"
                      className="flex-1 !text-white !bg-white/20 hover:!bg-white/30"
                      onClick={handleBreakDismiss}
                    >
                      继续专注
                    </IOSButton>
                  </div>
                </div>
              </IOSCard>
            </motion.div>
          )}
        </AnimatePresence>

        <AnimatePresence mode="wait">
          {activeTab === 'timer' && (
            <motion.div
              key="timer"
              initial={{ opacity: 0, x: -20 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: 20 }}
              transition={{ duration: 0.2 }}
            >
              <div className="flex gap-2 mb-6">
                {FOCUS_TYPES.map((type) => {
                  const isSelected = selectedType.id === type.id;
                  return (
                    <motion.button
                      key={type.id}
                      className="flex-1 flex items-center justify-center gap-1.5 py-2.5 px-3 rounded-xl text-sm font-medium transition-colors"
                      style={{
                        background: isSelected
                          ? `${type.color}15`
                          : 'rgba(255,255,255,0.6)',
                        color: isSelected ? type.color : '#8E8E93',
                        border: isSelected
                          ? `1.5px solid ${type.color}40`
                          : '1.5px solid transparent',
                        backdropFilter: 'blur(10px)',
                      }}
                      onClick={() => handleTypeChange(type)}
                      whileTap={{ scale: 0.97 }}
                      disabled={timerStatus === 'running'}
                    >
                      {type.icon}
                      <span>{type.label}</span>
                    </motion.button>
                  );
                })}
              </div>

              <div className="flex justify-center mb-8">
                <motion.div
                  className="relative"
                  animate={
                    timerStatus === 'running'
                      ? { scale: [1, 1.01, 1] }
                      : {}
                  }
                  transition={
                    timerStatus === 'running'
                      ? { duration: 2, repeat: Infinity, ease: 'easeInOut' }
                      : {}
                  }
                >
                  <svg
                    width={SVG_SIZE}
                    height={SVG_SIZE}
                    className="transform -rotate-90"
                  >
                    <circle
                      cx={SVG_SIZE / 2}
                      cy={SVG_SIZE / 2}
                      r={RADIUS}
                      fill="none"
                      stroke="rgba(0,0,0,0.05)"
                      strokeWidth={STROKE_WIDTH}
                    />
                    <motion.circle
                      cx={SVG_SIZE / 2}
                      cy={SVG_SIZE / 2}
                      r={RADIUS}
                      fill="none"
                      stroke={selectedType.color}
                      strokeWidth={STROKE_WIDTH}
                      strokeLinecap="round"
                      strokeDasharray={CIRCUMFERENCE}
                      strokeDashoffset={strokeDashoffset}
                      initial={false}
                      animate={{ strokeDashoffset }}
                      transition={{ duration: 0.5, ease: 'easeOut' }}
                      style={{
                        filter: `drop-shadow(0 0 8px ${selectedType.color}40)`,
                      }}
                    />
                  </svg>

                  <div className="absolute inset-0 flex flex-col items-center justify-center">
                    <motion.p
                      className="text-5xl font-light tracking-wider"
                      style={{ color: 'var(--color-text-primary)' }}
                      key={timeLeft}
                    >
                      {formatTime(timeLeft)}
                    </motion.p>
                    <p
                      className="text-sm mt-1"
                      style={{ color: 'var(--color-text-secondary)' }}
                    >
                      {timerStatus === 'idle'
                        ? selectedType.label
                        : timerStatus === 'running'
                        ? '专注中...'
                        : '已暂停'}
                    </p>
                  </div>
                </motion.div>
              </div>

              <div className="flex justify-center gap-4 mb-6">
                {timerStatus === 'running' ? (
                  <motion.button
                    className="w-16 h-16 rounded-full flex items-center justify-center shadow-lg"
                    style={{
                      background: `linear-gradient(135deg, ${selectedType.color}, ${selectedType.color}CC)`,
                    }}
                    onClick={handlePause}
                    whileHover={{ scale: 1.05 }}
                    whileTap={{ scale: 0.95 }}
                  >
                    <Pause className="w-7 h-7 text-white" />
                  </motion.button>
                ) : (
                  <motion.button
                    className="w-16 h-16 rounded-full flex items-center justify-center shadow-lg"
                    style={{
                      background: `linear-gradient(135deg, ${selectedType.color}, ${selectedType.color}CC)`,
                    }}
                    onClick={handleStart}
                    whileHover={{ scale: 1.05 }}
                    whileTap={{ scale: 0.95 }}
                    initial={{ scale: 0.9, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                  >
                    <Play className="w-7 h-7 text-white ml-1" />
                  </motion.button>
                )}
                {timerStatus !== 'idle' && (
                  <motion.button
                    className="w-16 h-16 rounded-full flex items-center justify-center shadow-md"
                    style={{
                      background: 'rgba(255,255,255,0.8)',
                      backdropFilter: 'blur(10px)',
                      border: '1px solid rgba(0,0,0,0.08)',
                    }}
                    onClick={handleReset}
                    whileHover={{ scale: 1.05 }}
                    whileTap={{ scale: 0.95 }}
                    initial={{ scale: 0.9, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                  >
                    <RotateCcw className="w-6 h-6" style={{ color: '#8E8E93' }} />
                  </motion.button>
                )}
              </div>

              <motion.div
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: 0.2 }}
              >
                <IOSCard variant="default" className="mb-4">
                  <div className="flex items-center gap-3">
                    <div
                      className="w-12 h-12 rounded-full flex items-center justify-center text-xl flex-shrink-0"
                      style={{
                        background: `linear-gradient(135deg, var(--color-primary-light), var(--color-secondary-light))`,
                      }}
                    >
                      {characterName === '小雪' ? '🌸' : '🌟'}
                    </div>
                    <div className="flex-1 min-w-0">
                      <p
                        className="text-sm font-medium"
                        style={{ color: 'var(--color-text-primary)' }}
                      >
                        {characterName}说
                      </p>
                      <p
                        className="text-sm mt-0.5"
                        style={{ color: 'var(--color-text-secondary)' }}
                      >
                        {timerStatus === 'running'
                          ? companionMsg
                          : timerStatus === 'paused'
                          ? '没关系，休息一下再继续～'
                          : '准备好了吗？我们一起加油吧！'}
                      </p>
                    </div>
                  </div>
                </IOSCard>
              </motion.div>

              <div className="grid grid-cols-3 gap-3">
                <IOSCard variant="default" padding="sm" className="text-center">
                  <Flame
                    className="w-5 h-5 mx-auto mb-1"
                    style={{ color: '#FF9800' }}
                  />
                  <p
                    className="text-lg font-bold"
                    style={{ color: 'var(--color-text-primary)' }}
                  >
                    {todaySessions.length}
                  </p>
                  <p
                    className="text-xs"
                    style={{ color: 'var(--color-text-secondary)' }}
                  >
                    今日次数
                  </p>
                </IOSCard>
                <IOSCard variant="default" padding="sm" className="text-center">
                  <Clock
                    className="w-5 h-5 mx-auto mb-1"
                    style={{ color: '#5C6BC0' }}
                  />
                  <p
                    className="text-lg font-bold"
                    style={{ color: 'var(--color-text-primary)' }}
                  >
                    {Math.round(todayMinutes)}
                  </p>
                  <p
                    className="text-xs"
                    style={{ color: 'var(--color-text-secondary)' }}
                  >
                    今日分钟
                  </p>
                </IOSCard>
                <IOSCard variant="default" padding="sm" className="text-center">
                  <Award
                    className="w-5 h-5 mx-auto mb-1"
                    style={{ color: '#E91E63' }}
                  />
                  <p
                    className="text-lg font-bold"
                    style={{ color: 'var(--color-text-primary)' }}
                  >
                    {streak}
                  </p>
                  <p
                    className="text-xs"
                    style={{ color: 'var(--color-text-secondary)' }}
                  >
                    连续天数
                  </p>
                </IOSCard>
              </div>
            </motion.div>
          )}

          {activeTab === 'history' && (
            <motion.div
              key="history"
              initial={{ opacity: 0, x: 20 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: -20 }}
              transition={{ duration: 0.2 }}
            >
              {sortedSessions.length === 0 ? (
                <div className="flex flex-col items-center justify-center py-20">
                  <div
                    className="w-20 h-20 rounded-full flex items-center justify-center mb-4"
                    style={{ background: 'var(--color-primary-light)' }}
                  >
                    <Timer
                      className="w-10 h-10"
                      style={{ color: 'var(--color-primary)' }}
                    />
                  </div>
                  <p
                    className="text-base font-medium mb-1"
                    style={{ color: 'var(--color-text-primary)' }}
                  >
                    还没有专注记录
                  </p>
                  <p
                    className="text-sm"
                    style={{ color: 'var(--color-text-secondary)' }}
                  >
                    开始你的第一次专注吧！
                  </p>
                </div>
              ) : (
                <div className="flex flex-col gap-3">
                  {sortedSessions.map((session, index) => {
                    const fType = FOCUS_TYPES.find(
                      (t) => t.id === session.focusTypeId
                    );
                    return (
                      <motion.div
                        key={session.id}
                        initial={{ opacity: 0, y: 10 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: index * 0.04 }}
                      >
                        <IOSCard variant="default">
                          <div className="flex items-center gap-3">
                            <div
                              className="w-10 h-10 rounded-full flex items-center justify-center flex-shrink-0"
                              style={{
                                background: `${fType?.color || '#5C6BC0'}15`,
                              }}
                            >
                              <Check
                                className="w-5 h-5"
                                style={{ color: fType?.color || '#5C6BC0' }}
                              />
                            </div>
                            <div className="flex-1 min-w-0">
                              <div className="flex items-center justify-between">
                                <p
                                  className="text-sm font-semibold"
                                  style={{
                                    color: 'var(--color-text-primary)',
                                  }}
                                >
                                  {fType?.label || '专注'}
                                </p>
                                <p
                                  className="text-xs"
                                  style={{
                                    color: 'var(--color-text-secondary)',
                                  }}
                                >
                                  {session.duration / 60}分钟
                                </p>
                              </div>
                              <p
                                className="text-xs mt-0.5"
                                style={{
                                  color: 'var(--color-text-secondary)',
                                }}
                              >
                                {formatDate(session.completedAt)}
                              </p>
                            </div>
                          </div>
                        </IOSCard>
                      </motion.div>
                    );
                  })}
                </div>
              )}
            </motion.div>
          )}

          {activeTab === 'stats' && (
            <motion.div
              key="stats"
              initial={{ opacity: 0, x: 20 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: -20 }}
              transition={{ duration: 0.2 }}
            >
              <motion.div
                className="rounded-2xl p-5 mb-4 text-white"
                style={{
                  background:
                    'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)',
                }}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: 0.1 }}
              >
                <div className="flex items-center gap-2 mb-4">
                  <Flame className="w-5 h-5" />
                  <span className="text-base font-semibold">专注统计</span>
                </div>
                <div className="grid grid-cols-3 gap-4">
                  <div className="text-center">
                    <p className="text-2xl font-bold">
                      {Math.round(todayMinutes)}
                    </p>
                    <p className="text-xs opacity-80 mt-0.5">今日分钟</p>
                  </div>
                  <div className="text-center">
                    <p className="text-2xl font-bold">
                      {Math.round(weekMinutes)}
                    </p>
                    <p className="text-xs opacity-80 mt-0.5">本周分钟</p>
                  </div>
                  <div className="text-center">
                    <p className="text-2xl font-bold">{streak}</p>
                    <p className="text-xs opacity-80 mt-0.5">连续天数</p>
                  </div>
                </div>
                <div
                  className="mt-4 h-2 rounded-full overflow-hidden"
                  style={{ background: 'rgba(255,255,255,0.2)' }}
                >
                  <motion.div
                    className="h-full rounded-full"
                    style={{ background: 'rgba(255,255,255,0.9)' }}
                    initial={{ width: 0 }}
                    animate={{
                      width: `${Math.min((todayMinutes / 120) * 100, 100)}%`,
                    }}
                    transition={{ duration: 0.8, ease: 'easeOut', delay: 0.3 }}
                  />
                </div>
                <p className="text-xs opacity-70 mt-2">
                  今日目标：120 分钟
                </p>
              </motion.div>

              <div className="grid grid-cols-2 gap-3 mb-4">
                <motion.div
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: 0.2 }}
                >
                  <IOSCard variant="default" className="text-center">
                    <div
                      className="w-10 h-10 rounded-full flex items-center justify-center mx-auto mb-2"
                      style={{ background: '#FF980015' }}
                    >
                      <Check className="w-5 h-5" style={{ color: '#FF9800' }} />
                    </div>
                    <p
                      className="text-xl font-bold"
                      style={{ color: 'var(--color-text-primary)' }}
                    >
                      {sessions.length}
                    </p>
                    <p
                      className="text-xs mt-0.5"
                      style={{ color: 'var(--color-text-secondary)' }}
                    >
                      总完成次数
                    </p>
                  </IOSCard>
                </motion.div>
                <motion.div
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: 0.25 }}
                >
                  <IOSCard variant="default" className="text-center">
                    <div
                      className="w-10 h-10 rounded-full flex items-center justify-center mx-auto mb-2"
                      style={{ background: '#5C6BC015' }}
                    >
                      <Clock
                        className="w-5 h-5"
                        style={{ color: '#5C6BC0' }}
                      />
                    </div>
                    <p
                      className="text-xl font-bold"
                      style={{ color: 'var(--color-text-primary)' }}
                    >
                      {Math.round(sessions.reduce((s, ses) => s + ses.duration, 0) / 60)}
                    </p>
                    <p
                      className="text-xs mt-0.5"
                      style={{ color: 'var(--color-text-secondary)' }}
                    >
                      总专注分钟
                    </p>
                  </IOSCard>
                </motion.div>
                <motion.div
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: 0.3 }}
                >
                  <IOSCard variant="default" className="text-center">
                    <div
                      className="w-10 h-10 rounded-full flex items-center justify-center mx-auto mb-2"
                      style={{ background: '#E91E6315' }}
                    >
                      <Flame
                        className="w-5 h-5"
                        style={{ color: '#E91E63' }}
                      />
                    </div>
                    <p
                      className="text-xl font-bold"
                      style={{ color: 'var(--color-text-primary)' }}
                    >
                      {todaySessions.length}
                    </p>
                    <p
                      className="text-xs mt-0.5"
                      style={{ color: 'var(--color-text-secondary)' }}
                    >
                      今日完成
                    </p>
                  </IOSCard>
                </motion.div>
                <motion.div
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: 0.35 }}
                >
                  <IOSCard variant="default" className="text-center">
                    <div
                      className="w-10 h-10 rounded-full flex items-center justify-center mx-auto mb-2"
                      style={{ background: '#26A69A15' }}
                    >
                      <Calendar
                        className="w-5 h-5"
                        style={{ color: '#26A69A' }}
                      />
                    </div>
                    <p
                      className="text-xl font-bold"
                      style={{ color: 'var(--color-text-primary)' }}
                    >
                      {weekSessions.length}
                    </p>
                    <p
                      className="text-xs mt-0.5"
                      style={{ color: 'var(--color-text-secondary)' }}
                    >
                      本周完成
                    </p>
                  </IOSCard>
                </motion.div>
              </div>

              {FOCUS_TYPES.map((fType) => {
                const count = sessions.filter(
                  (s) => s.focusTypeId === fType.id
                ).length;
                const pct =
                  sessions.length > 0
                    ? Math.round((count / sessions.length) * 100)
                    : 0;
                return (
                  <motion.div
                    key={fType.id}
                    className="mb-3"
                    initial={{ opacity: 0, x: -10 }}
                    animate={{ opacity: 1, x: 0 }}
                    transition={{ delay: 0.4 }}
                  >
                    <IOSCard variant="default" padding="sm">
                      <div className="flex items-center gap-3">
                        <div
                          className="w-8 h-8 rounded-lg flex items-center justify-center flex-shrink-0"
                          style={{ background: `${fType.color}15` }}
                        >
                          {fType.icon}
                        </div>
                        <div className="flex-1">
                          <div className="flex items-center justify-between mb-1">
                            <span
                              className="text-sm font-medium"
                              style={{
                                color: 'var(--color-text-primary)',
                              }}
                            >
                              {fType.label}
                            </span>
                            <span
                              className="text-xs"
                              style={{
                                color: 'var(--color-text-secondary)',
                              }}
                            >
                              {count}次 ({pct}%)
                            </span>
                          </div>
                          <div
                            className="h-1.5 rounded-full overflow-hidden"
                            style={{ background: 'rgba(0,0,0,0.05)' }}
                          >
                            <motion.div
                              className="h-full rounded-full"
                              style={{ background: fType.color }}
                              initial={{ width: 0 }}
                              animate={{ width: `${pct}%` }}
                              transition={{
                                duration: 0.6,
                                ease: 'easeOut',
                                delay: 0.5,
                              }}
                            />
                          </div>
                        </div>
                      </div>
                    </IOSCard>
                  </motion.div>
                );
              })}
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      <div
        className="fixed bottom-0 left-0 right-0 z-40"
        style={{
          background: 'rgba(255,255,255,0.85)',
          backdropFilter: 'blur(20px)',
          WebkitBackdropFilter: 'blur(20px)',
          borderTop: '1px solid rgba(0,0,0,0.06)',
        }}
      >
        <div className="flex items-center justify-around py-2 pb-[max(8px,env(safe-area-inset-bottom))]">
          {tabs.map((tab) => {
            const isActive = activeTab === tab.key;
            return (
              <motion.button
                key={tab.key}
                className="flex flex-col items-center gap-0.5 py-1 px-6 rounded-xl"
                style={{
                  background: 'transparent',
                  border: 'none',
                  cursor: 'pointer',
                  color: isActive ? 'var(--color-primary)' : '#8E8E93',
                }}
                onClick={() => setActiveTab(tab.key)}
                whileTap={{ scale: 0.92 }}
              >
                {tab.icon}
                <span className="text-xs font-medium">{tab.label}</span>
                {isActive && (
                  <motion.div
                    layoutId="focusTabIndicator"
                    className="w-1 h-1 rounded-full mt-0.5"
                    style={{ background: 'var(--color-primary)' }}
                  />
                )}
              </motion.button>
            );
          })}
        </div>
      </div>
    </div>
  );
};

export default FocusModePage;
