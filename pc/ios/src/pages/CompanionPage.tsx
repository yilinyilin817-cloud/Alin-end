import React, { useState, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate, useParams } from 'react-router-dom';
import { 
  ArrowLeft, Heart, BookOpen, Calendar, Gift, Star, 
  MessageCircle, Sparkles, Clock, Award, ChevronRight 
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSLoading from '../components/ui/IOSLoading';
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

interface QuizQuestion {
  id: string;
  question: string;
  options: string[];
  correctAnswer: number;
}

const CompanionPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentCharacter, setCharacter } = useChatStore();
  const { user } = useUserStore();
  
  const [activeTab, setActiveTab] = useState('timeline');
  const [isLoading, setIsLoading] = useState(false);
  
  useEffect(() => {
    if (id) {
      setCharacter(id);
    }
  }, [id, setCharacter]);
  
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
  
  const timelineEvents: TimelineEvent[] = [
    { id: '1', title: '初次相遇', description: '你们的故事从这里开始', date: '2024-01-01', icon: '💕' },
    { id: '2', title: '第一次对话', description: '第一次深入交流', date: '2024-01-02', icon: '💬' },
    { id: '3', title: '好感度提升', description: '关系更进一步', date: '2024-01-10', icon: '⭐' },
  ];
  
  const diaryEntries: DiaryEntry[] = [
    { id: '1', content: '今天和TA聊了很多有趣的话题，感觉很开心。', mood: '😊', date: '2024-01-15', isAI: false },
    { id: '2', content: '今天用户似乎心情不错，分享了很多生活趣事。', mood: '🥰', date: '2024-01-15', isAI: true },
  ];
  
  const dailyTasks = [
    { id: '1', title: '说早安', points: 10, completed: false },
    { id: '2', title: '分享今日心情', points: 15, completed: false },
    { id: '3', title: '给TA一个拥抱', points: 20, completed: true },
    { id: '4', title: '聊满10分钟', points: 30, completed: false },
  ];
  
  const renderTabContent = () => {
    switch (activeTab) {
      case 'timeline':
        return (
          <div className="space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">心动回忆</h3>
            {timelineEvents.map((event, index) => (
              <motion.div
                key={event.id}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: index * 0.1 }}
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
                  </div>
                </IOSCard>
              </motion.div>
            ))}
          </div>
        );
      
      case 'diary':
        return (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-semibold text-gray-900">共同日记</h3>
              <IOSButton variant="primary" size="sm" onClick={() => {}}>
                写日记
              </IOSButton>
            </div>
            {diaryEntries.map((entry, index) => (
              <motion.div
                key={entry.id}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.1 }}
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
                          {entry.isAI ? currentCharacter?.name : user?.nickname}
                        </span>
                        <span className="text-xs text-gray-400 ml-2">{entry.date}</span>
                      </div>
                      <p className="text-sm text-gray-600">{entry.content}</p>
                    </div>
                  </div>
                </IOSCard>
              </motion.div>
            ))}
          </div>
        );
      
      case 'scenario':
        return (
          <div className="space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">情景剧本</h3>
            {[
              { id: '1', title: '雨天的咖啡馆', description: '在一个下雨天，你们在咖啡馆相遇...', episodes: 3, unlocked: true },
              { id: '2', title: '校园时光', description: '回到校园，重温青春记忆...', episodes: 5, unlocked: true },
              { id: '3', title: '异世界冒险', description: '穿越到异世界，一起冒险...', episodes: 8, unlocked: false },
            ].map((scenario, index) => (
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
            {dailyTasks.map((task, index) => (
              <motion.div
                key={task.id}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: index * 0.1 }}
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
                        <h4 className="font-medium text-gray-900">{task.title}</h4>
                        <p className="text-xs text-gray-500">+{task.points} 积分</p>
                      </div>
                    </div>
                    {!task.completed && (
                      <IOSButton variant="outline" size="sm" onClick={() => {}}>
                        完成
                      </IOSButton>
                    )}
                  </div>
                </IOSCard>
              </motion.div>
            ))}
          </div>
        );
      
      case 'anniversary':
        return (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-semibold text-gray-900">纪念日</h3>
              <IOSButton variant="primary" size="sm" onClick={() => {}}>
                添加
              </IOSButton>
            </div>
            {[
              { id: '1', title: '相识纪念日', date: '2024-01-01', daysLeft: 30 },
              { id: '2', title: '生日', date: '2024-06-15', daysLeft: 120 },
            ].map((anniversary, index) => (
              <motion.div
                key={anniversary.id}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.1 }}
              >
                <IOSCard variant="elevated" padding="lg" rounded="xl">
                  <div className="flex items-center justify-between">
                    <div>
                      <h4 className="font-semibold text-gray-900">{anniversary.title}</h4>
                      <p className="text-sm text-gray-500">{anniversary.date}</p>
                    </div>
                    <div className="text-right">
                      <p className="text-2xl font-bold text-blue-500">{anniversary.daysLeft}</p>
                      <p className="text-xs text-gray-500">天后</p>
                    </div>
                  </div>
                </IOSCard>
              </motion.div>
            ))}
          </div>
        );
      
      case 'quiz':
        return (
          <div className="space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">默契问答</h3>
            <IOSCard variant="elevated" padding="lg" rounded="xl">
              <div className="text-center py-8">
                <div className="w-20 h-20 bg-yellow-100 rounded-full flex items-center justify-center mx-auto mb-4">
                  <span className="text-4">🎯</span>
                </div>
                <h4 className="text-xl font-semibold text-gray-900 mb-2">测试你们的默契度</h4>
                <p className="text-gray-500 mb-6">回答问题，看看你们有多了解对方</p>
                <IOSButton variant="primary" size="lg" onClick={() => navigate('/quiz')}>
                  开始测试
                </IOSButton>
              </div>
            </IOSCard>
          </div>
        );
      
      case 'token':
        return (
          <div className="space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">爱情信物</h3>
            <div className="grid grid-cols-3 gap-4">
              {[
                { id: '1', name: '初见之花', icon: '🌸', unlocked: true },
                { id: '2', name: '星空之戒', icon: '💍', unlocked: true },
                { id: '3', name: '时光沙漏', icon: '⏳', unlocked: false },
                { id: '4', name: '永恒之钥', icon: '🔑', unlocked: false },
                { id: '5', name: '心之碎片', icon: '💎', unlocked: true },
                { id: '6', name: '梦境羽毛', icon: '🪶', unlocked: false },
              ].map((token, index) => (
                <motion.div
                  key={token.id}
                  initial={{ opacity: 0, scale: 0.8 }}
                  animate={{ opacity: 1, scale: 1 }}
                  transition={{ delay: index * 0.05 }}
                >
                  <IOSCard 
                    variant="default" 
                    padding="md" 
                    rounded="xl"
                    className={`text-center ${!token.unlocked ? 'opacity-50' : ''}`}
                  >
                    <div className="w-12 h-12 bg-gradient-to-br from-yellow-100 to-orange-100 rounded-full flex items-center justify-center mx-auto mb-2">
                      <span className="text-2xl">{token.icon}</span>
                    </div>
                    <p className="text-xs font-medium text-gray-900">{token.name}</p>
                    {!token.unlocked && (
                      <p className="text-xs text-gray-400 mt-1">未解锁</p>
                    )}
                  </IOSCard>
                </motion.div>
              ))}
            </div>
          </div>
        );
      
      case 'characterDiary':
        return (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-semibold text-gray-900">角色日记</h3>
              <IOSButton variant="outline" size="sm" onClick={() => {}}>
                生成新日记
              </IOSButton>
            </div>
            {[
              { id: '1', title: '今天的心情', content: '今天和用户聊了很多，感觉很开心...', date: '2024-01-15', mood: '😊' },
              { id: '2', title: '深夜思考', content: '夜晚总是让人思绪万千...', date: '2024-01-14', mood: '🌙' },
            ].map((diary, index) => (
              <motion.div
                key={diary.id}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.1 }}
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
      {/* 顶部导航栏 */}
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
            伴侣空间
          </h1>
        </div>
      </motion.header>
      
      {/* 角色信息卡片 */}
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
              <p className="text-2xl font-bold text-white">😊</p>
              <p className="text-pink-100 text-xs">心情状态</p>
            </div>
          </div>
        </IOSCard>
      </motion.div>
      
      {/* 标签页导航 */}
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
      
      {/* 标签页内容 */}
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
    </div>
  );
};

export default CompanionPage;