import React, { useState, useEffect, useCallback } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  ArrowLeft, Calendar, BookOpen, MessageCircle, Gift, 
  Plus, Heart, Star, Award, ChevronRight, Sparkles,
  Cloud, Sun, CloudRain, CloudLightning, CloudSnow, CloudDrizzle, Trash2, Edit3
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import { useChatStore } from '../stores/chatStore';
import { useUserStore } from '../stores/userStore';

interface Anniversary {
  id: string;
  title: string;
  date: string;
  icon: string;
}

interface DiaryEntry {
  id: string;
  title: string;
  content: string;
  mood: string;
  date: string;
  author: 'user' | 'ai';
}

interface QuizQuestion {
  id: string;
  question: string;
  options: string[];
  userAnswer?: number;
  aiAnswer?: number;
}

interface LoveToken {
  id: string;
  name: string;
  description: string;
  icon: string;
  unlocked: boolean;
  unlockedAt?: string;
}

interface EmotionLog {
  id: string;
  mood: string;
  moodLabel: string;
  weather: string;
  weatherLabel: string;
  note: string;
  date: string;
  timestamp: number;
}

interface EmotionData {
  anniversaries: Anniversary[];
  diaries: DiaryEntry[];
  quizzes: QuizQuestion[];
  loveTokens: LoveToken[];
  emotionLogs: EmotionLog[];
}

function loadEmotionData(characterId: string): EmotionData {
  const key = `alin_emotions_${characterId}`;
  try {
    const saved = localStorage.getItem(key);
    if (saved) return JSON.parse(saved);
  } catch {}
  return getDefaultEmotionData();
}

function saveEmotionData(characterId: string, data: EmotionData) {
  const key = `alin_emotions_${characterId}`;
  try {
    localStorage.setItem(key, JSON.stringify(data));
  } catch {}
}

function getDefaultEmotionData(): EmotionData {
  return {
    anniversaries: [
      { id: 'a1', title: '相识纪念日', date: new Date().toISOString().split('T')[0], icon: '💕' },
    ],
    diaries: [],
    quizzes: [
      { id: 'q1', question: '我最喜欢的颜色是什么？', options: ['蓝色', '粉色', '紫色', '绿色'] },
      { id: 'q2', question: '我最害怕什么？', options: ['黑暗', '孤独', '蜘蛛', '高处'] },
      { id: 'q3', question: '我的梦想是什么？', options: ['环游世界', '成为作家', '开一家店', '隐居山林'] },
    ],
    loveTokens: [
      { id: 'lt1', name: '初见之花', description: '初次相遇时绽放的花朵', icon: '🌸', unlocked: true, unlockedAt: new Date().toISOString().split('T')[0] },
      { id: 'lt2', name: '星空之戒', description: '在星空下许下的承诺', icon: '💍', unlocked: false },
      { id: 'lt3', name: '时光沙漏', description: '记录美好时光的沙漏', icon: '⏳', unlocked: false },
      { id: 'lt4', name: '永恒之钥', description: '打开心灵之门的钥匙', icon: '🔑', unlocked: false },
      { id: 'lt5', name: '心之碎片', description: '收集爱的碎片', icon: '💎', unlocked: false },
      { id: 'lt6', name: '梦境羽毛', description: '来自梦境的神奇羽毛', icon: '🪶', unlocked: false },
    ],
    emotionLogs: [],
  };
}

function calcDaysLeft(dateStr: string): number {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const target = new Date(dateStr);
  target.setHours(0, 0, 0, 0);
  let daysLeft = Math.ceil((target.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
  if (daysLeft < 0) {
    const nextYear = new Date(target);
    nextYear.setFullYear(today.getFullYear() + 1);
    daysLeft = Math.ceil((nextYear.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
  }
  return daysLeft;
}

const moodOptions = [
  { emoji: '😊', label: '开心' },
  { emoji: '🥰', label: '甜蜜' },
  { emoji: '😢', label: '难过' },
  { emoji: '😤', label: '生气' },
  { emoji: '😴', label: '疲惫' },
  { emoji: '🤩', label: '兴奋' },
  { emoji: '😌', label: '平静' },
  { emoji: '😰', label: '焦虑' },
];

const weatherOptions = [
  { emoji: '☀️', label: '晴朗' },
  { emoji: '⛅', label: '多云' },
  { emoji: '🌧️', label: '雨天' },
  { emoji: '⛈️', label: '雷暴' },
  { emoji: '❄️', label: '雪天' },
  { emoji: '🌈', label: '彩虹' },
  { emoji: '🌙', label: '夜晚' },
  { emoji: '🌸', label: '春风' },
];

const EmotionPage: React.FC = () => {
  const navigate = useNavigate();
  const { currentCharacter } = useChatStore();
  const { user } = useUserStore();
  const [activeTab, setActiveTab] = useState('emotion');
  
  const [emotionData, setEmotionData] = useState<EmotionData>(getDefaultEmotionData());
  
  const [showAddAnniversary, setShowAddAnniversary] = useState(false);
  const [showAddDiary, setShowAddDiary] = useState(false);
  const [showLogEmotion, setShowLogEmotion] = useState(false);
  
  const [newAnniversaryTitle, setNewAnniversaryTitle] = useState('');
  const [newAnniversaryDate, setNewAnniversaryDate] = useState('');
  const [newAnniversaryIcon, setNewAnniversaryIcon] = useState('🎉');
  const [editingAnniversary, setEditingAnniversary] = useState<Anniversary | null>(null);
  
  const [newDiaryTitle, setNewDiaryTitle] = useState('');
  const [newDiaryContent, setNewDiaryContent] = useState('');
  const [newDiaryMood, setNewDiaryMood] = useState('😊');
  
  const [selectedMood, setSelectedMood] = useState('');
  const [selectedWeather, setSelectedWeather] = useState('');
  const [emotionNote, setEmotionNote] = useState('');
  
  const [activeQuizId, setActiveQuizId] = useState<string | null>(null);
  const [selectedAnswer, setSelectedAnswer] = useState<number | null>(null);
  
  const iconOptions = ['🎉', '💕', '🎂', '🌹', '⭐', '🏆', '💍', '🌟', '🎵', '🎄'];
  
  useEffect(() => {
    if (currentCharacter) {
      setEmotionData(loadEmotionData(currentCharacter.id));
    }
  }, [currentCharacter]);
  
  const updateData = useCallback((updater: (prev: EmotionData) => EmotionData) => {
    setEmotionData(prev => {
      const next = updater(prev);
      if (currentCharacter) saveEmotionData(currentCharacter.id, next);
      return next;
    });
  }, [currentCharacter]);
  
  const handleLogEmotion = () => {
    if (!selectedMood || !selectedWeather || !currentCharacter) return;
    
    const moodOpt = moodOptions.find(m => m.emoji === selectedMood);
    const weatherOpt = weatherOptions.find(w => w.emoji === selectedWeather);
    
    const newLog: EmotionLog = {
      id: `el_${Date.now()}`,
      mood: selectedMood,
      moodLabel: moodOpt?.label || '',
      weather: selectedWeather,
      weatherLabel: weatherOpt?.label || '',
      note: emotionNote.trim(),
      date: new Date().toISOString().split('T')[0],
      timestamp: Date.now(),
    };
    
    updateData(prev => ({
      ...prev,
      emotionLogs: [newLog, ...prev.emotionLogs].slice(0, 30),
    }));
    
    setSelectedMood('');
    setSelectedWeather('');
    setEmotionNote('');
    setShowLogEmotion(false);
  };
  
  const handleDeleteEmotionLog = (logId: string) => {
    updateData(prev => ({
      ...prev,
      emotionLogs: prev.emotionLogs.filter(l => l.id !== logId),
    }));
  };
  
  const handleAddAnniversary = () => {
    if (!newAnniversaryTitle.trim() || !newAnniversaryDate) return;
    
    if (editingAnniversary) {
      updateData(prev => ({
        ...prev,
        anniversaries: prev.anniversaries.map(a =>
          a.id === editingAnniversary.id
            ? { ...a, title: newAnniversaryTitle.trim(), date: newAnniversaryDate, icon: newAnniversaryIcon }
            : a
        ),
      }));
      setEditingAnniversary(null);
    } else {
      const newAnniversary: Anniversary = {
        id: `a_${Date.now()}`,
        title: newAnniversaryTitle.trim(),
        date: newAnniversaryDate,
        icon: newAnniversaryIcon,
      };
      updateData(prev => ({
        ...prev,
        anniversaries: [...prev.anniversaries, newAnniversary],
      }));
    }
    
    setNewAnniversaryTitle('');
    setNewAnniversaryDate('');
    setNewAnniversaryIcon('🎉');
    setShowAddAnniversary(false);
  };
  
  const handleEditAnniversary = (anniversary: Anniversary) => {
    setEditingAnniversary(anniversary);
    setNewAnniversaryTitle(anniversary.title);
    setNewAnniversaryDate(anniversary.date);
    setNewAnniversaryIcon(anniversary.icon);
    setShowAddAnniversary(true);
  };
  
  const handleDeleteAnniversary = (anniversaryId: string) => {
    updateData(prev => ({
      ...prev,
      anniversaries: prev.anniversaries.filter(a => a.id !== anniversaryId),
    }));
  };
  
  const handleAddDiary = () => {
    if (!newDiaryTitle.trim() || !newDiaryContent.trim()) return;
    
    const newDiary: DiaryEntry = {
      id: `d_${Date.now()}`,
      title: newDiaryTitle.trim(),
      content: newDiaryContent.trim(),
      mood: newDiaryMood,
      date: new Date().toISOString().split('T')[0],
      author: 'user',
    };
    
    const aiResponses = [
      { title: '回应你的日记', content: '谢谢你分享这些感受，我很珍惜和你在一起的每一刻。' },
      { title: '有感而发', content: '你的文字让我感受到了温暖，希望明天也会是美好的一天。' },
      { title: '心声', content: '读了你的日记，我更加了解你了。让我们一起创造更多美好的回忆吧。' },
    ];
    const aiResp = aiResponses[Math.floor(Math.random() * aiResponses.length)];
    const aiDiary: DiaryEntry = {
      id: `d_${Date.now() + 1}`,
      title: aiResp.title,
      content: aiResp.content,
      mood: '🥰',
      date: new Date().toISOString().split('T')[0],
      author: 'ai',
    };
    
    updateData(prev => ({
      ...prev,
      diaries: [newDiary, aiDiary, ...prev.diaries],
    }));
    
    setNewDiaryTitle('');
    setNewDiaryContent('');
    setNewDiaryMood('😊');
    setShowAddDiary(false);
  };
  
  const handleDeleteDiary = (diaryId: string) => {
    updateData(prev => ({
      ...prev,
      diaries: prev.diaries.filter(d => d.id !== diaryId),
    }));
  };
  
  const handleAnswerQuiz = (quizId: string, answerIndex: number) => {
    setActiveQuizId(quizId);
    setSelectedAnswer(answerIndex);
    
    updateData(prev => ({
      ...prev,
      quizzes: prev.quizzes.map(quiz =>
        quiz.id === quizId
          ? { ...quiz, userAnswer: answerIndex, aiAnswer: Math.floor(Math.random() * quiz.options.length) }
          : quiz
      ),
    }));
  };
  
  const handleToggleToken = (tokenId: string) => {
    updateData(prev => ({
      ...prev,
      loveTokens: prev.loveTokens.map(t =>
        t.id === tokenId
          ? { ...t, unlocked: !t.unlocked, unlockedAt: !t.unlocked ? new Date().toISOString().split('T')[0] : undefined }
          : t
      ),
    }));
  };
  
  const getRecentEmotions = (): EmotionLog[] => {
    const sevenDaysAgo = Date.now() - 7 * 24 * 60 * 60 * 1000;
    return emotionData.emotionLogs.filter(log => log.timestamp >= sevenDaysAgo).slice(0, 7);
  };
  
  const getEmotionStats = () => {
    const recent = getRecentEmotions();
    if (recent.length === 0) return { avg: '暂无', count: 0 };
    const moodScore: Record<string, number> = {
      '😊': 5, '🥰': 5, '🤩': 5,
      '😌': 4, '🌸': 4,
      '😴': 3, '😊': 3,
      '😢': 2, '😰': 2,
      '😤': 1,
    };
    const total = recent.reduce((sum, log) => sum + (moodScore[log.mood] || 3), 0);
    const avg = total / recent.length;
    let label = '一般';
    if (avg >= 4.5) label = '非常好';
    else if (avg >= 3.5) label = '良好';
    else if (avg >= 2.5) label = '一般';
    else label = '需要关注';
    return { avg: label, count: recent.length };
  };
  
  const tabs = [
    { id: 'emotion', label: '情绪天气', icon: <Cloud className="w-5 h-5" /> },
    { id: 'anniversary', label: '纪念日', icon: <Calendar className="w-5 h-5" /> },
    { id: 'diary', label: '共同日记', icon: <BookOpen className="w-5 h-5" /> },
    { id: 'quiz', label: '默契问答', icon: <MessageCircle className="w-5 h-5" /> },
    { id: 'token', label: '爱情信物', icon: <Gift className="w-5 h-5" /> },
  ];
  
  const renderEmotionTab = () => {
    const recent = getRecentEmotions();
    const stats = getEmotionStats();
    
    return (
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-semibold text-gray-900">情绪天气</h3>
          <IOSButton variant="primary" size="sm" onClick={() => setShowLogEmotion(true)} icon={<Plus className="w-4 h-4" />}>
            记录心情
          </IOSButton>
        </div>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div className="text-center">
            <p className="text-gray-500 text-sm mb-1">近7天情绪状态</p>
            <p className="text-2xl font-bold text-blue-500">{stats.avg}</p>
            <p className="text-xs text-gray-400 mt-1">已记录 {stats.count} 条</p>
          </div>
        </IOSCard>
        
        {recent.length > 0 && (
          <IOSCard variant="elevated" padding="lg" rounded="2xl">
            <h4 className="text-sm font-medium text-gray-700 mb-3">近7天情绪记录</h4>
            <div className="space-y-3">
              {recent.map((log, index) => (
                <motion.div
                  key={log.id}
                  className="flex items-center justify-between p-3 bg-gray-50 rounded-xl"
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={{ opacity: 0, x: 20 }}
                  transition={{ delay: index * 0.05 }}
                  layout
                >
                  <div className="flex items-center flex-1">
                    <span className="text-2xl mr-3">{log.mood}</span>
                    <div className="flex-1">
                      <div className="flex items-center gap-2">
                        <span className="font-medium text-gray-900 text-sm">{log.moodLabel}</span>
                        <span className="text-gray-400">·</span>
                        <span className="text-sm">{log.weather} {log.weatherLabel}</span>
                      </div>
                      {log.note && (
                        <p className="text-xs text-gray-500 mt-0.5 truncate">{log.note}</p>
                      )}
                      <p className="text-xs text-gray-400 mt-0.5">{log.date}</p>
                    </div>
                  </div>
                  <motion.button
                    className="p-1 text-gray-400 hover:text-red-500 ml-2"
                    onClick={() => handleDeleteEmotionLog(log.id)}
                    whileTap={{ scale: 0.9 }}
                  >
                    <Trash2 className="w-4 h-4" />
                  </motion.button>
                </motion.div>
              ))}
            </div>
          </IOSCard>
        )}
        
        {recent.length === 0 && (
          <IOSCard variant="default" padding="lg" rounded="xl">
            <div className="text-center py-4">
              <span className="text-4xl block mb-3">🌤️</span>
              <p className="text-gray-400">还没有情绪记录，点击上方按钮记录今天的心情吧~</p>
            </div>
          </IOSCard>
        )}
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <h4 className="text-sm font-medium text-gray-700 mb-3">情绪建议</h4>
          <div className="space-y-2">
            {[
              { icon: '🌟', text: '保持积极心态，每天给自己一个微笑' },
              { icon: '💤', text: '保证充足睡眠，让身心得到休息' },
              { icon: '🏃', text: '适当运动，释放压力和负面情绪' },
              { icon: '📖', text: '阅读或学习新知识，充实自己' },
            ].map((tip, index) => (
              <motion.div
                key={index}
                className="flex items-start p-3 bg-gray-50 rounded-xl"
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: index * 0.1 }}
              >
                <span className="text-lg mr-3">{tip.icon}</span>
                <p className="text-sm text-gray-600">{tip.text}</p>
              </motion.div>
            ))}
          </div>
        </IOSCard>
      </div>
    );
  };
  
  const renderAnniversaryTab = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-semibold text-gray-900">纪念日</h3>
        <IOSButton variant="primary" size="sm" onClick={() => {
          setEditingAnniversary(null);
          setNewAnniversaryTitle('');
          setNewAnniversaryDate('');
          setNewAnniversaryIcon('🎉');
          setShowAddAnniversary(true);
        }} icon={<Plus className="w-4 h-4" />}>
          添加
        </IOSButton>
      </div>
      
      {emotionData.anniversaries.length === 0 ? (
        <IOSCard variant="default" padding="lg" rounded="xl">
          <p className="text-center text-gray-400">还没有纪念日，添加一个吧~</p>
        </IOSCard>
      ) : (
        <AnimatePresence>
          {emotionData.anniversaries.map((anniversary, index) => {
            const daysLeft = calcDaysLeft(anniversary.date);
            return (
              <motion.div
                key={anniversary.id}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, x: -100, height: 0 }}
                transition={{ delay: index * 0.1 }}
                layout
              >
                <IOSCard variant="elevated" padding="lg" rounded="xl">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center">
                      <div className="w-12 h-12 bg-pink-100 rounded-full flex items-center justify-center mr-4">
                        <span className="text-2xl">{anniversary.icon}</span>
                      </div>
                      <div>
                        <h4 className="font-semibold text-gray-900">{anniversary.title}</h4>
                        <p className="text-sm text-gray-500">{anniversary.date}</p>
                      </div>
                    </div>
                    <div className="flex items-center gap-2">
                      <div className="text-right mr-2">
                        <motion.p 
                          className="text-3xl font-bold text-blue-500"
                          initial={{ scale: 0 }}
                          animate={{ scale: 1 }}
                          transition={{ type: 'spring', stiffness: 200, damping: 15 }}
                        >
                          {daysLeft}
                        </motion.p>
                        <p className="text-xs text-gray-500">天后</p>
                      </div>
                      <motion.button
                        className="p-1 text-gray-400 hover:text-blue-500"
                        onClick={() => handleEditAnniversary(anniversary)}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Edit3 className="w-4 h-4" />
                      </motion.button>
                      <motion.button
                        className="p-1 text-gray-400 hover:text-red-500"
                        onClick={() => handleDeleteAnniversary(anniversary.id)}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Trash2 className="w-4 h-4" />
                      </motion.button>
                    </div>
                  </div>
                  {daysLeft <= 7 && (
                    <motion.div
                      className="mt-3 p-2 bg-yellow-50 rounded-lg"
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                    >
                      <p className="text-yellow-600 text-sm text-center">
                        ⚠️ 即将到来！记得准备惊喜哦~
                      </p>
                    </motion.div>
                  )}
                </IOSCard>
              </motion.div>
            );
          })}
        </AnimatePresence>
      )}
    </div>
  );
  
  const renderDiaryTab = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-semibold text-gray-900">共同日记</h3>
        <IOSButton variant="primary" size="sm" onClick={() => setShowAddDiary(true)} icon={<Plus className="w-4 h-4" />}>
          写日记
        </IOSButton>
      </div>
      
      {emotionData.diaries.length === 0 ? (
        <IOSCard variant="default" padding="lg" rounded="xl">
          <p className="text-center text-gray-400">还没有日记，开始记录吧~</p>
        </IOSCard>
      ) : (
        <AnimatePresence>
          {emotionData.diaries.map((diary, index) => (
            <motion.div
              key={diary.id}
              initial={{ opacity: 0, x: -20 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: -100, height: 0 }}
              transition={{ delay: index * 0.1 }}
              layout
            >
              <IOSCard variant="default" padding="lg" rounded="xl">
                <div className="flex items-start">
                  <div className={`w-12 h-12 rounded-full flex items-center justify-center mr-4 ${
                    diary.author === 'ai' ? 'bg-purple-100' : 'bg-blue-100'
                  }`}>
                    <span className="text-2xl">{diary.mood}</span>
                  </div>
                  <div className="flex-1">
                    <div className="flex items-center justify-between mb-1">
                      <h4 className="font-semibold text-gray-900">{diary.title}</h4>
                      <span className="text-xs text-gray-400">{diary.date}</span>
                    </div>
                    <p className="text-sm text-gray-600 mb-2">{diary.content}</p>
                    <div className="flex items-center justify-between">
                      <span className={`text-xs px-2 py-1 rounded-full ${
                        diary.author === 'ai' ? 'bg-purple-100 text-purple-600' : 'bg-blue-100 text-blue-600'
                      }`}>
                        {diary.author === 'ai' ? (currentCharacter?.name || 'AI伴侣') : (user?.nickname || '我')}
                      </span>
                      <motion.button
                        className="p-1 text-gray-400 hover:text-red-500"
                        onClick={() => handleDeleteDiary(diary.id)}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Trash2 className="w-4 h-4" />
                      </motion.button>
                    </div>
                  </div>
                </div>
              </IOSCard>
            </motion.div>
          ))}
        </AnimatePresence>
      )}
    </div>
  );
  
  const renderQuizTab = () => {
    const answeredCount = emotionData.quizzes.filter(q => q.userAnswer !== undefined).length;
    const matchCount = emotionData.quizzes.filter(q => q.userAnswer !== undefined && q.userAnswer === q.aiAnswer).length;
    const matchRate = answeredCount > 0 ? Math.round((matchCount / answeredCount) * 100) : 0;
    
    return (
      <div className="space-y-4">
        <h3 className="text-lg font-semibold text-gray-900">默契问答</h3>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div className="text-center mb-4">
            <div className="w-16 h-16 bg-yellow-100 rounded-full flex items-center justify-center mx-auto mb-3">
              <span className="text-3xl">🎯</span>
            </div>
            <h4 className="text-xl font-semibold text-gray-900">默契度测试</h4>
            <p className="text-sm text-gray-500 mt-1">
              回答问题，看看你和AI伴侣有多了解对方
            </p>
          </div>
          <div className="flex items-center justify-between p-3 bg-green-50 rounded-xl">
            <span className="text-green-600 text-sm">当前默契度</span>
            <span className="text-green-600 font-bold">{matchRate}%</span>
          </div>
        </IOSCard>
        
        {emotionData.quizzes.length === 0 ? (
          <IOSCard variant="default" padding="lg" rounded="xl">
            <p className="text-center text-gray-400">还没有题目~</p>
          </IOSCard>
        ) : (
          <AnimatePresence>
            {emotionData.quizzes.map((quiz, index) => {
              const isAnswered = quiz.userAnswer !== undefined;
              const isMatch = isAnswered && quiz.userAnswer === quiz.aiAnswer;
              
              return (
                <motion.div
                  key={quiz.id}
                  initial={{ opacity: 0, y: 20 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, height: 0 }}
                  transition={{ delay: index * 0.1 }}
                  layout
                >
                  <IOSCard variant="default" padding="lg" rounded="xl">
                    <h4 className="font-semibold text-gray-900 mb-3">
                      {index + 1}. {quiz.question}
                    </h4>
                    <div className="space-y-2">
                      {quiz.options.map((option, optionIndex) => {
                        const isUserAnswer = quiz.userAnswer === optionIndex;
                        const isAiAnswer = quiz.aiAnswer === optionIndex;
                        const isCorrect = isUserAnswer && isAiAnswer;
                        
                        return (
                          <motion.button
                            key={optionIndex}
                            className={`w-full p-3 rounded-xl text-left ${
                              isCorrect ? 'bg-green-100 border-2 border-green-500' :
                              isUserAnswer ? 'bg-blue-100 border-2 border-blue-500' :
                              isAiAnswer && isAnswered ? 'bg-purple-100 border-2 border-purple-500' :
                              'bg-gray-50 hover:bg-gray-100'
                            }`}
                            onClick={() => !isAnswered && handleAnswerQuiz(quiz.id, optionIndex)}
                            whileHover={{ scale: 1.02 }}
                            whileTap={{ scale: 0.98 }}
                          >
                            <div className="flex items-center justify-between">
                              <span className="text-gray-700">{option}</span>
                              <div className="flex items-center space-x-2">
                                {isUserAnswer && (
                                  <span className="text-xs px-2 py-1 bg-blue-100 text-blue-600 rounded-full">
                                    我的答案
                                  </span>
                                )}
                                {isAiAnswer && isAnswered && (
                                  <span className="text-xs px-2 py-1 bg-purple-100 text-purple-600 rounded-full">
                                    TA的答案
                                  </span>
                                )}
                              </div>
                            </div>
                          </motion.button>
                        );
                      })}
                    </div>
                    {isAnswered && (
                      <motion.div
                        className={`mt-3 p-2 rounded-lg ${isMatch ? 'bg-green-50' : 'bg-orange-50'}`}
                        initial={{ opacity: 0 }}
                        animate={{ opacity: 1 }}
                      >
                        <p className={`text-sm text-center ${isMatch ? 'text-green-600' : 'text-orange-600'}`}>
                          {isMatch ? '✅ 心有灵犀！' : '💭 答案不同，继续了解吧~'}
                        </p>
                      </motion.div>
                    )}
                  </IOSCard>
                </motion.div>
              );
            })}
          </AnimatePresence>
        )}
      </div>
    );
  };
  
  const renderTokenTab = () => (
    <div className="space-y-4">
      <h3 className="text-lg font-semibold text-gray-900">爱情信物</h3>
      
      <IOSCard variant="elevated" padding="lg" rounded="2xl">
        <div className="text-center">
          <p className="text-gray-500 text-sm mb-2">已收集</p>
          <p className="text-3xl font-bold text-purple-500">
            {emotionData.loveTokens.filter(t => t.unlocked).length}/{emotionData.loveTokens.length}
          </p>
        </div>
      </IOSCard>
      
      <div className="grid grid-cols-2 gap-4">
        <AnimatePresence>
          {emotionData.loveTokens.map((token, index) => (
            <motion.div
              key={token.id}
              initial={{ opacity: 0, scale: 0.8 }}
              animate={{ opacity: 1, scale: 1 }}
              exit={{ opacity: 0, scale: 0.8 }}
              transition={{ delay: index * 0.1 }}
              layout
            >
              <IOSCard 
                variant="elevated" 
                padding="lg" 
                rounded="xl"
                hoverable
                pressable
                onClick={() => handleToggleToken(token.id)}
                className={`text-center ${!token.unlocked ? 'opacity-50' : ''}`}
              >
                <div className={`w-16 h-16 rounded-full flex items-center justify-center mx-auto mb-3 ${
                  token.unlocked 
                    ? 'bg-gradient-to-br from-yellow-100 to-orange-100' 
                    : 'bg-gray-100'
                }`}>
                  <span className="text-3xl">{token.icon}</span>
                </div>
                <h4 className="font-semibold text-gray-900 mb-1">{token.name}</h4>
                <p className="text-xs text-gray-500 mb-2">{token.description}</p>
                {token.unlocked ? (
                  <p className="text-xs text-green-500">已解锁</p>
                ) : (
                  <p className="text-xs text-gray-400">点击解锁</p>
                )}
                {token.unlockedAt && (
                  <p className="text-xs text-gray-400 mt-1">{token.unlockedAt}</p>
                )}
              </IOSCard>
            </motion.div>
          ))}
        </AnimatePresence>
      </div>
    </div>
  );
  
  return (
    <div className="min-h-screen bg-gray-50 pb-20">
      <motion.header
        className="sticky top-0 z-40 bg-white/80 backdrop-blur-lg border-b border-gray-100"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center px-4 py-3">
          <motion.button
            className="p-2 -ml-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100"
            onClick={() => navigate(-1)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ArrowLeft className="w-6 h-6" />
          </motion.button>
          <h1 className="ml-3 text-lg font-semibold text-gray-900">
            情感管理
          </h1>
        </div>
      </motion.header>
      
      <div className="px-4 pt-4 overflow-x-auto">
        <div className="flex space-x-2 pb-4">
          {tabs.map((tab) => (
            <motion.button
              key={tab.id}
              className={`flex items-center px-4 py-2 rounded-full whitespace-nowrap ${
                activeTab === tab.id
                  ? 'bg-blue-500 text-white'
                  : 'bg-white text-gray-600 hover:bg-gray-100'
              }`}
              onClick={() => setActiveTab(tab.id)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              {tab.icon}
              <span className="ml-2 text-sm font-medium">{tab.label}</span>
            </motion.button>
          ))}
        </div>
      </div>
      
      <div className="p-4">
        <AnimatePresence mode="wait">
          <motion.div
            key={activeTab}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -20 }}
            transition={{ duration: 0.2 }}
          >
            {activeTab === 'emotion' && renderEmotionTab()}
            {activeTab === 'anniversary' && renderAnniversaryTab()}
            {activeTab === 'diary' && renderDiaryTab()}
            {activeTab === 'quiz' && renderQuizTab()}
            {activeTab === 'token' && renderTokenTab()}
          </motion.div>
        </AnimatePresence>
      </div>
      
      <IOSModal
        isOpen={showLogEmotion}
        onClose={() => setShowLogEmotion(false)}
        title="记录心情"
      >
        <div className="space-y-4">
          <div>
            <p className="text-sm text-gray-500 mb-2">现在的心情</p>
            <div className="grid grid-cols-4 gap-3">
              {moodOptions.map(mood => (
                <motion.button
                  key={mood.emoji}
                  className={`flex flex-col items-center p-3 rounded-xl ${
                    selectedMood === mood.emoji
                      ? 'bg-blue-100 ring-2 ring-blue-500'
                      : 'bg-gray-50 hover:bg-gray-100'
                  }`}
                  onClick={() => setSelectedMood(mood.emoji)}
                  whileTap={{ scale: 0.95 }}
                >
                  <span className="text-2xl mb-1">{mood.emoji}</span>
                  <span className="text-xs text-gray-600">{mood.label}</span>
                </motion.button>
              ))}
            </div>
          </div>
          
          <div>
            <p className="text-sm text-gray-500 mb-2">情绪天气</p>
            <div className="grid grid-cols-4 gap-3">
              {weatherOptions.map(weather => (
                <motion.button
                  key={weather.emoji}
                  className={`flex flex-col items-center p-3 rounded-xl ${
                    selectedWeather === weather.emoji
                      ? 'bg-blue-100 ring-2 ring-blue-500'
                      : 'bg-gray-50 hover:bg-gray-100'
                  }`}
                  onClick={() => setSelectedWeather(weather.emoji)}
                  whileTap={{ scale: 0.95 }}
                >
                  <span className="text-2xl mb-1">{weather.emoji}</span>
                  <span className="text-xs text-gray-600">{weather.label}</span>
                </motion.button>
              ))}
            </div>
          </div>
          
          <div>
            <p className="text-sm text-gray-500 mb-2">想说的话（可选）</p>
            <textarea
              className="w-full h-24 p-3 border border-gray-200 rounded-xl resize-none focus:outline-none focus:ring-2 focus:ring-blue-500"
              placeholder="记录下此刻的感受..."
              value={emotionNote}
              onChange={(e) => setEmotionNote(e.target.value)}
            />
          </div>
          
          <div className="flex space-x-3 pt-2">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowLogEmotion(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleLogEmotion}>
              记录
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      <IOSModal
        isOpen={showAddAnniversary}
        onClose={() => {
          setShowAddAnniversary(false);
          setEditingAnniversary(null);
        }}
        title={editingAnniversary ? '编辑纪念日' : '添加纪念日'}
      >
        <div className="space-y-4">
          <div>
            <p className="text-sm text-gray-500 mb-2">选择图标</p>
            <div className="flex flex-wrap gap-2">
              {iconOptions.map(icon => (
                <motion.button
                  key={icon}
                  className={`w-10 h-10 rounded-full flex items-center justify-center text-xl ${
                    newAnniversaryIcon === icon ? 'bg-blue-100 ring-2 ring-blue-500' : 'bg-gray-100'
                  }`}
                  onClick={() => setNewAnniversaryIcon(icon)}
                  whileTap={{ scale: 0.9 }}
                >
                  {icon}
                </motion.button>
              ))}
            </div>
          </div>
          <IOSInput
            type="text"
            placeholder="纪念日名称"
            value={newAnniversaryTitle}
            onChange={(e) => setNewAnniversaryTitle(e.target.value)}
            fullWidth
            size="lg"
          />
          <IOSInput
            type="date"
            placeholder="日期"
            value={newAnniversaryDate}
            onChange={(e) => setNewAnniversaryDate(e.target.value)}
            fullWidth
            size="lg"
          />
          <div className="flex space-x-3 pt-4">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => {
              setShowAddAnniversary(false);
              setEditingAnniversary(null);
            }}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddAnniversary}>
              {editingAnniversary ? '保存' : '添加'}
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      <IOSModal
        isOpen={showAddDiary}
        onClose={() => setShowAddDiary(false)}
        title="写日记"
      >
        <div className="space-y-4">
          <div>
            <p className="text-sm text-gray-500 mb-2">选择心情</p>
            <div className="flex flex-wrap gap-2">
              {['😊', '🥰', '😢', '😴', '🎉', '🌙', '❤️', '🔥'].map(mood => (
                <motion.button
                  key={mood}
                  className={`w-10 h-10 rounded-full flex items-center justify-center text-xl ${
                    newDiaryMood === mood ? 'bg-blue-100 ring-2 ring-blue-500' : 'bg-gray-100'
                  }`}
                  onClick={() => setNewDiaryMood(mood)}
                  whileTap={{ scale: 0.9 }}
                >
                  {mood}
                </motion.button>
              ))}
            </div>
          </div>
          <IOSInput
            type="text"
            placeholder="日记标题"
            value={newDiaryTitle}
            onChange={(e) => setNewDiaryTitle(e.target.value)}
            fullWidth
            size="lg"
          />
          <textarea
            className="w-full h-32 p-3 border border-gray-200 rounded-xl resize-none focus:outline-none focus:ring-2 focus:ring-blue-500"
            placeholder="写下今天的感受..."
            value={newDiaryContent}
            onChange={(e) => setNewDiaryContent(e.target.value)}
          />
          <div className="flex space-x-3 pt-4">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddDiary(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddDiary}>
              发布
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default EmotionPage;
