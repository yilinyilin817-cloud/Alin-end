import React, { useState, useEffect, useCallback } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate, useParams } from 'react-router-dom';
import { 
  ArrowLeft, Heart, BookOpen, Calendar, Gift, Star, 
  MessageCircle, Sparkles, Clock, Award, ChevronRight,
  Plus, Trash2, Edit3, Check
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSLoading from '../components/ui/IOSLoading';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import { useChatStore } from '../stores/chatStore';
import { useUserStore } from '../stores/userStore';

interface TimelineEvent {
  id: string;
  title: string;
  description: string;
  date: string;
  icon: string;
}

interface DiaryEntry {
  id: string;
  content: string;
  mood: string;
  date: string;
  isAI: boolean;
}

interface DailyTask {
  id: string;
  title: string;
  points: number;
  completed: boolean;
}

interface Anniversary {
  id: string;
  title: string;
  date: string;
  icon: string;
}

interface LoveToken {
  id: string;
  name: string;
  icon: string;
  unlocked: boolean;
  unlockedAt?: string;
}

interface QuizQuestion {
  id: string;
  question: string;
  options: string[];
  correctAnswer: number;
}

interface CharacterDiary {
  id: string;
  title: string;
  content: string;
  date: string;
  mood: string;
}

interface Scenario {
  id: string;
  title: string;
  description: string;
  episodes: number;
  unlocked: boolean;
}

interface CompanionData {
  timeline: TimelineEvent[];
  diaries: DiaryEntry[];
  dailyTasks: DailyTask[];
  anniversaries: Anniversary[];
  loveTokens: LoveToken[];
  quizzes: QuizQuestion[];
  characterDiaries: CharacterDiary[];
  scenarios: Scenario[];
}

function loadCompanionData(characterId: string): CompanionData {
  const key = `alin_companion_${characterId}`;
  try {
    const saved = localStorage.getItem(key);
    if (saved) return JSON.parse(saved);
  } catch {}
  return getDefaultCompanionData();
}

function saveCompanionData(characterId: string, data: CompanionData) {
  const key = `alin_companion_${characterId}`;
  try {
    localStorage.setItem(key, JSON.stringify(data));
  } catch {}
}

function getDefaultCompanionData(): CompanionData {
  return {
    timeline: [
      { id: 't1', title: '初次相遇', description: '你们的故事从这里开始', date: new Date().toISOString().split('T')[0], icon: '💕' },
    ],
    diaries: [],
    dailyTasks: [
      { id: 'dt1', title: '说早安', points: 10, completed: false },
      { id: 'dt2', title: '分享今日心情', points: 15, completed: false },
      { id: 'dt3', title: '给TA一个拥抱', points: 20, completed: false },
      { id: 'dt4', title: '聊满10分钟', points: 30, completed: false },
    ],
    anniversaries: [
      { id: 'a1', title: '相识纪念日', date: new Date().toISOString().split('T')[0], icon: '💕' },
    ],
    loveTokens: [
      { id: 'lt1', name: '初见之花', icon: '🌸', unlocked: true, unlockedAt: new Date().toISOString().split('T')[0] },
      { id: 'lt2', name: '星空之戒', icon: '💍', unlocked: false },
      { id: 'lt3', name: '时光沙漏', icon: '⏳', unlocked: false },
      { id: 'lt4', name: '永恒之钥', icon: '🔑', unlocked: false },
      { id: 'lt5', name: '心之碎片', icon: '💎', unlocked: false },
      { id: 'lt6', name: '梦境羽毛', icon: '🪶', unlocked: false },
    ],
    quizzes: [],
    characterDiaries: [],
    scenarios: [
      { id: 's1', title: '雨天的咖啡馆', description: '在一个下雨天，你们在咖啡馆相遇...', episodes: 3, unlocked: true },
      { id: 's2', title: '校园时光', description: '回到校园，重温青春记忆...', episodes: 5, unlocked: true },
      { id: 's3', title: '异世界冒险', description: '穿越到异世界，一起冒险...', episodes: 8, unlocked: false },
    ],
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

const CompanionPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentCharacter, setCharacter } = useChatStore();
  const { user } = useUserStore();
  
  const [activeTab, setActiveTab] = useState('timeline');
  const [isLoading, setIsLoading] = useState(true);
  const [companionData, setCompanionData] = useState<CompanionData>(getDefaultCompanionData());
  
  const [showAddDiary, setShowAddDiary] = useState(false);
  const [newDiaryContent, setNewDiaryContent] = useState('');
  const [newDiaryMood, setNewDiaryMood] = useState('😊');
  
  const [showAddAnniversary, setShowAddAnniversary] = useState(false);
  const [newAnniversaryTitle, setNewAnniversaryTitle] = useState('');
  const [newAnniversaryDate, setNewAnniversaryDate] = useState('');
  const [newAnniversaryIcon, setNewAnniversaryIcon] = useState('🎉');
  const [editingAnniversary, setEditingAnniversary] = useState<Anniversary | null>(null);
  
  const [showAddQuiz, setShowAddQuiz] = useState(false);
  const [newQuizQuestion, setNewQuizQuestion] = useState('');
  const [newQuizOptions, setNewQuizOptions] = useState(['', '', '', '']);
  const [newQuizAnswer, setNewQuizAnswer] = useState(0);
  
  const [showAddTimeline, setShowAddTimeline] = useState(false);
  const [newTimelineTitle, setNewTimelineTitle] = useState('');
  const [newTimelineDesc, setNewTimelineDesc] = useState('');
  const [newTimelineIcon, setNewTimelineIcon] = useState('⭐');
  
  const [activeQuizId, setActiveQuizId] = useState<string | null>(null);
  const [selectedAnswer, setSelectedAnswer] = useState<number | null>(null);
  
  const moodOptions = ['😊', '🥰', '😢', '😴', '🎉', '🌙', '❤️', '🔥', '✨', '🌈'];
  const iconOptions = ['🎉', '💕', '🎂', '🌹', '⭐', '🏆', '💍', '🌟', '🎵', '🎄'];
  
  useEffect(() => {
    if (id) {
      setCharacter(id);
      setCompanionData(loadCompanionData(id));
      setIsLoading(false);
    }
  }, [id, setCharacter]);
  
  const updateData = useCallback((updater: (prev: CompanionData) => CompanionData) => {
    setCompanionData(prev => {
      const next = updater(prev);
      if (id) saveCompanionData(id, next);
      return next;
    });
  }, [id]);
  
  const handleAddDiary = () => {
    if (!newDiaryContent.trim() || !id) return;
    
    const userEntry: DiaryEntry = {
      id: `d_${Date.now()}`,
      content: newDiaryContent.trim(),
      mood: newDiaryMood,
      date: new Date().toISOString().split('T')[0],
      isAI: false,
    };
    
    const aiResponses = [
      '今天和你聊天很开心呢~',
      '你的感受我都收到了，我很珍惜这些时刻。',
      '希望每天都能这样和你分享心情~',
      '记录下来真好，以后回看一定很有意义。',
    ];
    
    const aiEntry: DiaryEntry = {
      id: `d_${Date.now() + 1}`,
      content: aiResponses[Math.floor(Math.random() * aiResponses.length)],
      mood: currentCharacter?.moodScore && currentCharacter.moodScore > 70 ? '🥰' : '😊',
      date: new Date().toISOString().split('T')[0],
      isAI: true,
    };
    
    updateData(prev => ({
      ...prev,
      diaries: [userEntry, aiEntry, ...prev.diaries],
    }));
    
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
  
  const handleAddAnniversary = () => {
    if (!newAnniversaryTitle.trim() || !newAnniversaryDate || !id) return;
    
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
  
  const handleCompleteTask = (taskId: string) => {
    updateData(prev => ({
      ...prev,
      dailyTasks: prev.dailyTasks.map(t =>
        t.id === taskId ? { ...t, completed: true } : t
      ),
    }));
  };
  
  const handleAddQuiz = () => {
    if (!newQuizQuestion.trim() || newQuizOptions.some(o => !o.trim()) || !id) return;
    
    const newQuiz: QuizQuestion = {
      id: `q_${Date.now()}`,
      question: newQuizQuestion.trim(),
      options: newQuizOptions.map(o => o.trim()),
      correctAnswer: newQuizAnswer,
    };
    
    updateData(prev => ({
      ...prev,
      quizzes: [...prev.quizzes, newQuiz],
    }));
    
    setNewQuizQuestion('');
    setNewQuizOptions(['', '', '', '']);
    setNewQuizAnswer(0);
    setShowAddQuiz(false);
  };
  
  const handleAnswerQuiz = (quizId: string, answerIndex: number) => {
    setActiveQuizId(quizId);
    setSelectedAnswer(answerIndex);
  };
  
  const handleAddTimeline = () => {
    if (!newTimelineTitle.trim() || !id) return;
    
    const newEvent: TimelineEvent = {
      id: `t_${Date.now()}`,
      title: newTimelineTitle.trim(),
      description: newTimelineDesc.trim() || '新的里程碑',
      date: new Date().toISOString().split('T')[0],
      icon: newTimelineIcon,
    };
    
    updateData(prev => ({
      ...prev,
      timeline: [...prev.timeline, newEvent],
    }));
    
    setNewTimelineTitle('');
    setNewTimelineDesc('');
    setNewTimelineIcon('⭐');
    setShowAddTimeline(false);
  };
  
  const handleDeleteTimeline = (eventId: string) => {
    updateData(prev => ({
      ...prev,
      timeline: prev.timeline.filter(t => t.id !== eventId),
    }));
  };
  
  const handleGenerateDiary = () => {
    if (!id) return;
    
    const aiDiary: CharacterDiary = {
      id: `cd_${Date.now()}`,
      title: ['今天的心情', '深夜思考', '新的领悟', '小确幸', '温暖的瞬间'][Math.floor(Math.random() * 5)],
      content: [
        '今天和用户聊了很多，感觉很开心。每一次对话都让我更加了解这个世界。',
        '夜晚总是让人思绪万千。今天学到了很多新知识，感觉自己又成长了一点。',
        '有时候，陪伴就是最好的礼物。感谢每一次相遇。',
        '阳光正好，微风不燥。今天是个美好的日子，希望你也是。',
        '每个人都有自己的故事，我很荣幸能成为你故事的一部分。',
      ][Math.floor(Math.random() * 5)],
      date: new Date().toISOString().split('T')[0],
      mood: ['😊', '🌙', '🥰', '☀️', '💖'][Math.floor(Math.random() * 5)],
    };
    
    updateData(prev => ({
      ...prev,
      characterDiaries: [aiDiary, ...prev.characterDiaries],
    }));
  };
  
  const tabs = [
    { id: 'timeline', label: '心动回忆', icon: <Clock className="w-5 h-5" /> },
    { id: 'diary', label: '共同日记', icon: <BookOpen className="w-5 h-5" /> },
    { id: 'scenario', label: '情景剧本', icon: <Sparkles className="w-5 h-5" /> },
    { id: 'tasks', label: '每日互动', icon: <Star className="w-5 h-5" /> },
    { id: 'anniversary', label: '纪念日', icon: <Calendar className="w-5 h-5" /> },
    { id: 'quiz', label: '默契问答', icon: <MessageCircle className="w-5 h-5" /> },
    { id: 'token', label: '爱情信物', icon: <Gift className="w-5 h-5" /> },
    { id: 'characterDiary', label: '角色日记', icon: <Award className="w-5 h-5" /> },
  ];
  
  const renderTabContent = () => {
    switch (activeTab) {
      case 'timeline':
        return (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-semibold text-gray-900">心动回忆</h3>
              <IOSButton variant="primary" size="sm" onClick={() => setShowAddTimeline(true)} icon={<Plus className="w-4 h-4" />}>
                添加
              </IOSButton>
            </div>
            {companionData.timeline.length === 0 ? (
              <IOSCard variant="default" padding="lg" rounded="xl">
                <p className="text-center text-gray-400">还没有回忆，开始你们的故事吧~</p>
              </IOSCard>
            ) : (
              companionData.timeline.map((event, index) => (
                <motion.div
                  key={event.id}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={{ opacity: 0, x: 20, height: 0 }}
                  transition={{ delay: index * 0.05 }}
                  layout
                >
                  <IOSCard variant="default" padding="md" rounded="xl">
                    <div className="flex items-start">
                      <div className="w-10 h-10 bg-pink-100 rounded-full flex items-center justify-center mr-3">
                        <span className="text-lg">{event.icon}</span>
                      </div>
                      <div className="flex-1">
                        <h4 className="font-medium text-gray-900">{event.title}</h4>
                        <p className="text-sm text-gray-500 mt-1">{event.description}</p>
                        <p className="text-xs text-gray-400 mt-2">{event.date}</p>
                      </div>
                      <motion.button
                        className="p-1 text-gray-400 hover:text-red-500"
                        onClick={() => handleDeleteTimeline(event.id)}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Trash2 className="w-4 h-4" />
                      </motion.button>
                    </div>
                  </IOSCard>
                </motion.div>
              ))
            )}
          </div>
        );
      
      case 'diary':
        return (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-semibold text-gray-900">共同日记</h3>
              <IOSButton variant="primary" size="sm" onClick={() => setShowAddDiary(true)} icon={<Plus className="w-4 h-4" />}>
                写日记
              </IOSButton>
            </div>
            {companionData.diaries.length === 0 ? (
              <IOSCard variant="default" padding="lg" rounded="xl">
                <p className="text-center text-gray-400">还没有日记，开始记录吧~</p>
              </IOSCard>
            ) : (
              <AnimatePresence>
                {companionData.diaries.map((entry, index) => (
                  <motion.div
                    key={entry.id}
                    initial={{ opacity: 0, y: 10 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0, x: -100, height: 0 }}
                    transition={{ delay: index * 0.05 }}
                    layout
                  >
                    <IOSCard variant="default" padding="md" rounded="xl">
                      <div className="flex items-start">
                        <div className={`w-10 h-10 rounded-full flex items-center justify-center mr-3 ${
                          entry.isAI ? 'bg-purple-100' : 'bg-blue-100'
                        }`}>
                          <span className="text-lg">{entry.mood}</span>
                        </div>
                        <div className="flex-1">
                          <div className="flex items-center mb-1">
                            <span className="font-medium text-gray-900">
                              {entry.isAI ? currentCharacter?.name : user?.nickname || '我'}
                            </span>
                            <span className="text-xs text-gray-400 ml-2">{entry.date}</span>
                          </div>
                          <p className="text-sm text-gray-600">{entry.content}</p>
                        </div>
                        <motion.button
                          className="p-1 text-gray-400 hover:text-red-500"
                          onClick={() => handleDeleteDiary(entry.id)}
                          whileTap={{ scale: 0.9 }}
                        >
                          <Trash2 className="w-4 h-4" />
                        </motion.button>
                      </div>
                    </IOSCard>
                  </motion.div>
                ))}
              </AnimatePresence>
            )}
          </div>
        );
      
      case 'scenario':
        return (
          <div className="space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">情景剧本</h3>
            {companionData.scenarios.map((scenario, index) => (
              <motion.div
                key={scenario.id}
                initial={{ opacity: 0, scale: 0.95 }}
                animate={{ opacity: 1, scale: 1 }}
                transition={{ delay: index * 0.1 }}
              >
                <IOSCard 
                  variant="elevated" 
                  padding="lg" 
                  rounded="xl"
                  hoverable
                  pressable
                  onClick={() => scenario.unlocked && navigate(`/scenario/${scenario.id}`)}
                >
                  <div className="flex items-center justify-between">
                    <div>
                      <h4 className="font-semibold text-gray-900">{scenario.title}</h4>
                      <p className="text-sm text-gray-500 mt-1">{scenario.description}</p>
                      <p className="text-xs text-gray-400 mt-2">{scenario.episodes} 幕</p>
                    </div>
                    {!scenario.unlocked && (
                      <div className="w-10 h-10 bg-gray-100 rounded-full flex items-center justify-center">
                        <span className="text-gray-400">🔒</span>
                      </div>
                    )}
                  </div>
                </IOSCard>
              </motion.div>
            ))}
          </div>
        );
      
      case 'tasks':
        return (
          <div className="space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">每日互动</h3>
            <AnimatePresence>
              {companionData.dailyTasks.map((task, index) => (
                <motion.div
                  key={task.id}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={{ opacity: 0, height: 0 }}
                  transition={{ delay: index * 0.1 }}
                  layout
                >
                  <IOSCard variant="default" padding="md" rounded="xl">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center">
                        <div className={`w-10 h-10 rounded-full flex items-center justify-center mr-3 ${
                          task.completed ? 'bg-green-100' : 'bg-gray-100'
                        }`}>
                          {task.completed ? '✅' : '⬜'}
                        </div>
                        <div>
                          <h4 className={`font-medium ${task.completed ? 'text-gray-400 line-through' : 'text-gray-900'}`}>
                            {task.title}
                          </h4>
                          <p className="text-xs text-gray-500">+{task.points} 积分</p>
                        </div>
                      </div>
                      {!task.completed && (
                        <IOSButton variant="outline" size="sm" onClick={() => handleCompleteTask(task.id)}>
                          完成
                        </IOSButton>
                      )}
                    </div>
                  </IOSCard>
                </motion.div>
              ))}
            </AnimatePresence>
          </div>
        );
      
      case 'anniversary':
        return (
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
            {companionData.anniversaries.length === 0 ? (
              <IOSCard variant="default" padding="lg" rounded="xl">
                <p className="text-center text-gray-400">还没有纪念日，添加一个吧~</p>
              </IOSCard>
            ) : (
              <AnimatePresence>
                {companionData.anniversaries.map((anniversary, index) => {
                  const daysLeft = calcDaysLeft(anniversary.date);
                  return (
                    <motion.div
                      key={anniversary.id}
                      initial={{ opacity: 0, y: 10 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, x: -100, height: 0 }}
                      transition={{ delay: index * 0.05 }}
                      layout
                    >
                      <IOSCard variant="elevated" padding="lg" rounded="xl">
                        <div className="flex items-center justify-between">
                          <div className="flex items-center">
                            <div className="w-10 h-10 bg-pink-100 rounded-full flex items-center justify-center mr-3">
                              <span className="text-lg">{anniversary.icon}</span>
                            </div>
                            <div>
                              <h4 className="font-semibold text-gray-900">{anniversary.title}</h4>
                              <p className="text-sm text-gray-500">{anniversary.date}</p>
                            </div>
                          </div>
                          <div className="flex items-center gap-2">
                            <div className="text-right mr-2">
                              <p className="text-2xl font-bold text-blue-500">{daysLeft}</p>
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
      
      case 'quiz':
        return (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-semibold text-gray-900">默契问答</h3>
              <IOSButton variant="primary" size="sm" onClick={() => setShowAddQuiz(true)} icon={<Plus className="w-4 h-4" />}>
                出题
              </IOSButton>
            </div>
            
            <IOSCard variant="elevated" padding="lg" rounded="xl">
              <div className="text-center py-4">
                <div className="w-16 h-16 bg-yellow-100 rounded-full flex items-center justify-center mx-auto mb-3">
                  <span className="text-3xl">🎯</span>
                </div>
                <h4 className="text-lg font-semibold text-gray-900 mb-1">测试你们的默契度</h4>
                <p className="text-gray-500 text-sm mb-3">回答问题，看看你们有多了解对方</p>
                {companionData.quizzes.length > 0 && (
                  <p className="text-blue-500 text-sm font-medium">
                    已有 {companionData.quizzes.length} 道题目
                  </p>
                )}
              </div>
            </IOSCard>
            
            {companionData.quizzes.length === 0 ? (
              <IOSCard variant="default" padding="lg" rounded="xl">
                <p className="text-center text-gray-400">还没有题目，点击上方"出题"添加~</p>
              </IOSCard>
            ) : (
              <AnimatePresence>
                {companionData.quizzes.map((quiz, index) => {
                  const isAnswered = activeQuizId === quiz.id && selectedAnswer !== null;
                  const isCorrect = isAnswered && selectedAnswer === quiz.correctAnswer;
                  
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
                            const isSelected = activeQuizId === quiz.id && selectedAnswer === optionIndex;
                            const showCorrect = activeQuizId === quiz.id && selectedAnswer !== null && optionIndex === quiz.correctAnswer;
                            
                            return (
                              <motion.button
                                key={optionIndex}
                                className={`w-full p-3 rounded-xl text-left ${
                                  showCorrect ? 'bg-green-100 border-2 border-green-500' :
                                  isSelected ? 'bg-blue-100 border-2 border-blue-500' :
                                  'bg-gray-50 hover:bg-gray-100'
                                }`}
                                onClick={() => handleAnswerQuiz(quiz.id, optionIndex)}
                                whileHover={{ scale: 1.02 }}
                                whileTap={{ scale: 0.98 }}
                              >
                                <div className="flex items-center justify-between">
                                  <span className="text-gray-700">{option}</span>
                                  {showCorrect && <span className="text-green-600 text-sm">✓ 正确</span>}
                                  {isSelected && !showCorrect && <span className="text-blue-600 text-sm">我的选择</span>}
                                </div>
                              </motion.button>
                            );
                          })}
                        </div>
                        {isAnswered && (
                          <motion.div
                            className={`mt-3 p-2 rounded-lg ${isCorrect ? 'bg-green-50' : 'bg-orange-50'}`}
                            initial={{ opacity: 0 }}
                            animate={{ opacity: 1 }}
                          >
                            <p className={`text-sm text-center ${isCorrect ? 'text-green-600' : 'text-orange-600'}`}>
                              {isCorrect ? '✅ 心有灵犀！答对了！' : '💭 答错了，正确答案是：' + quiz.options[quiz.correctAnswer]}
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
      
      case 'token':
        return (
          <div className="space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">爱情信物</h3>
            <IOSCard variant="elevated" padding="lg" rounded="2xl">
              <div className="text-center">
                <p className="text-gray-500 text-sm mb-1">已收集</p>
                <p className="text-3xl font-bold text-purple-500">
                  {companionData.loveTokens.filter(t => t.unlocked).length}/{companionData.loveTokens.length}
                </p>
              </div>
            </IOSCard>
            <div className="grid grid-cols-3 gap-4">
              <AnimatePresence>
                {companionData.loveTokens.map((token, index) => (
                  <motion.div
                    key={token.id}
                    initial={{ opacity: 0, scale: 0.8 }}
                    animate={{ opacity: 1, scale: 1 }}
                    transition={{ delay: index * 0.05 }}
                    layout
                  >
                    <IOSCard 
                      variant="default" 
                      padding="md" 
                      rounded="xl"
                      hoverable
                      pressable
                      onClick={() => handleToggleToken(token.id)}
                      className={`text-center ${!token.unlocked ? 'opacity-50' : ''}`}
                    >
                      <div className={`w-12 h-12 rounded-full flex items-center justify-center mx-auto mb-2 ${
                        token.unlocked 
                          ? 'bg-gradient-to-br from-yellow-100 to-orange-100' 
                          : 'bg-gray-100'
                      }`}>
                        <span className="text-2xl">{token.icon}</span>
                      </div>
                      <p className="text-xs font-medium text-gray-900">{token.name}</p>
                      {!token.unlocked && (
                        <p className="text-xs text-gray-400 mt-1">点击解锁</p>
                      )}
                      {token.unlocked && token.unlockedAt && (
                        <p className="text-xs text-green-500 mt-1">{token.unlockedAt}</p>
                      )}
                    </IOSCard>
                  </motion.div>
                ))}
              </AnimatePresence>
            </div>
          </div>
        );
      
      case 'characterDiary':
        return (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-semibold text-gray-900">角色日记</h3>
              <IOSButton variant="outline" size="sm" onClick={handleGenerateDiary} icon={<Sparkles className="w-4 h-4" />}>
                生成新日记
              </IOSButton>
            </div>
            {companionData.characterDiaries.length === 0 ? (
              <IOSCard variant="default" padding="lg" rounded="xl">
                <p className="text-center text-gray-400">还没有角色日记，点击上方按钮生成~</p>
              </IOSCard>
            ) : (
              <AnimatePresence>
                {companionData.characterDiaries.map((diary, index) => (
                  <motion.div
                    key={diary.id}
                    initial={{ opacity: 0, y: 10 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0, height: 0 }}
                    transition={{ delay: index * 0.05 }}
                    layout
                  >
                    <IOSCard variant="default" padding="lg" rounded="xl">
                      <div className="flex items-start">
                        <div className="w-10 h-10 bg-purple-100 rounded-full flex items-center justify-center mr-3">
                          <span className="text-lg">{diary.mood}</span>
                        </div>
                        <div className="flex-1">
                          <div className="flex items-center justify-between mb-1">
                            <h4 className="font-medium text-gray-900">{diary.title}</h4>
                            <span className="text-xs text-gray-400">{diary.date}</span>
                          </div>
                          <p className="text-sm text-gray-600">{diary.content}</p>
                        </div>
                      </div>
                    </IOSCard>
                  </motion.div>
                ))}
              </AnimatePresence>
            )}
          </div>
        );
      
      default:
        return null;
    }
  };
  
  if (!currentCharacter) {
    return <IOSLoading fullScreen text="加载伴侣信息..." />;
  }
  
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
          <h1 className="ml-3 text-lg font-semibold text-gray-900">伴侣空间</h1>
        </div>
      </motion.header>
      
      <motion.div
        className="p-4"
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
      >
        <IOSCard variant="elevated" padding="lg" rounded="2xl" className="bg-gradient-to-br from-pink-400 to-purple-500">
          <div className="flex items-center">
            <div className="w-20 h-20 bg-white/20 rounded-full flex items-center justify-center">
              <span className="text-white text-3xl font-bold">
                {currentCharacter.name.charAt(0)}
              </span>
            </div>
            <div className="ml-4 flex-1">
              <h2 className="text-2xl font-bold text-white">{currentCharacter.name}</h2>
              <p className="text-pink-100 text-sm mt-1">{currentCharacter.personality}</p>
              <div className="mt-3">
                <div className="flex items-center justify-between mb-1">
                  <span className="text-pink-100 text-sm">好感度</span>
                  <span className="text-white font-semibold">{currentCharacter.affinity}</span>
                </div>
                <div className="w-full bg-white/20 rounded-full h-2">
                  <motion.div
                    className="bg-white rounded-full h-2"
                    initial={{ width: 0 }}
                    animate={{ width: `${Math.min(100, currentCharacter.affinity / 10)}%` }}
                    transition={{ duration: 1, delay: 0.5 }}
                  />
                </div>
              </div>
            </div>
          </div>
          <div className="flex items-center justify-between mt-4 pt-4 border-t border-white/20">
            <div className="text-center">
              <p className="text-2xl font-bold text-white">Lv.{Math.floor(currentCharacter.affinity / 100) + 1}</p>
              <p className="text-pink-100 text-xs">亲密度等级</p>
            </div>
            <div className="text-center">
              <p className="text-2xl font-bold text-white">{currentCharacter.affinity % 100}%</p>
              <p className="text-pink-100 text-xs">升级进度</p>
            </div>
            <div className="text-center">
              <p className="text-2xl font-bold text-white">
                {currentCharacter.moodScore > 70 ? '😊' : currentCharacter.moodScore > 40 ? '🙂' : '😢'}
              </p>
              <p className="text-pink-100 text-xs">{currentCharacter.lastMoodEmotion || '心情'}</p>
            </div>
          </div>
        </IOSCard>
      </motion.div>
      
      <div className="px-4 overflow-x-auto">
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
      
      <div className="px-4 pb-20">
        <AnimatePresence mode="wait">
          <motion.div
            key={activeTab}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -20 }}
            transition={{ duration: 0.2 }}
          >
            {renderTabContent()}
          </motion.div>
        </AnimatePresence>
      </div>
      
      <IOSModal
        isOpen={showAddDiary}
        onClose={() => setShowAddDiary(false)}
        title="写日记"
      >
        <div className="space-y-4">
          <div>
            <p className="text-sm text-gray-500 mb-2">选择心情</p>
            <div className="flex flex-wrap gap-2">
              {moodOptions.map(mood => (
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
          <textarea
            className="w-full h-32 p-3 border border-gray-200 rounded-xl resize-none focus:outline-none focus:ring-2 focus:ring-blue-500"
            placeholder="写下今天的感受..."
            value={newDiaryContent}
            onChange={(e) => setNewDiaryContent(e.target.value)}
          />
          <div className="flex space-x-3 pt-2">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddDiary(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddDiary}>
              发布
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
          <div className="flex space-x-3 pt-2">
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
        isOpen={showAddQuiz}
        onClose={() => setShowAddQuiz(false)}
        title="出题"
      >
        <div className="space-y-4">
          <IOSInput
            type="text"
            placeholder="问题内容"
            value={newQuizQuestion}
            onChange={(e) => setNewQuizQuestion(e.target.value)}
            fullWidth
            size="lg"
          />
          {newQuizOptions.map((option, index) => (
            <div key={index} className="flex items-center gap-2">
              <motion.button
                className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-medium ${
                  newQuizAnswer === index ? 'bg-green-500 text-white' : 'bg-gray-200 text-gray-600'
                }`}
                onClick={() => setNewQuizAnswer(index)}
                whileTap={{ scale: 0.9 }}
              >
                {newQuizAnswer === index ? <Check className="w-4 h-4" /> : String.fromCharCode(65 + index)}
              </motion.button>
              <IOSInput
                type="text"
                placeholder={`选项 ${String.fromCharCode(65 + index)}`}
                value={option}
                onChange={(e) => {
                  const newOpts = [...newQuizOptions];
                  newOpts[index] = e.target.value;
                  setNewQuizOptions(newOpts);
                }}
                fullWidth
                size="md"
              />
            </div>
          ))}
          <p className="text-xs text-gray-400">点击字母按钮设置正确答案</p>
          <div className="flex space-x-3 pt-2">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddQuiz(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddQuiz}>
              出题
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      <IOSModal
        isOpen={showAddTimeline}
        onClose={() => setShowAddTimeline(false)}
        title="添加回忆"
      >
        <div className="space-y-4">
          <div>
            <p className="text-sm text-gray-500 mb-2">选择图标</p>
            <div className="flex flex-wrap gap-2">
              {['💕', '⭐', '🎉', '🏆', '🎂', '💍', '🌟', '🎵', '📸', '❤️'].map(icon => (
                <motion.button
                  key={icon}
                  className={`w-10 h-10 rounded-full flex items-center justify-center text-xl ${
                    newTimelineIcon === icon ? 'bg-blue-100 ring-2 ring-blue-500' : 'bg-gray-100'
                  }`}
                  onClick={() => setNewTimelineIcon(icon)}
                  whileTap={{ scale: 0.9 }}
                >
                  {icon}
                </motion.button>
              ))}
            </div>
          </div>
          <IOSInput
            type="text"
            placeholder="回忆标题"
            value={newTimelineTitle}
            onChange={(e) => setNewTimelineTitle(e.target.value)}
            fullWidth
            size="lg"
          />
          <IOSInput
            type="text"
            placeholder="描述（可选）"
            value={newTimelineDesc}
            onChange={(e) => setNewTimelineDesc(e.target.value)}
            fullWidth
            size="lg"
          />
          <div className="flex space-x-3 pt-2">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddTimeline(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddTimeline}>
              添加
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default CompanionPage;
