import React, { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  ArrowLeft, Calendar, BookOpen, MessageCircle, Gift, 
  Plus, Heart, Star, Award, ChevronRight, Sparkles
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';

interface Anniversary {
  id: string;
  title: string;
  date: string;
  daysLeft: number;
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

const EmotionPage: React.FC = () => {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('anniversary');
  
  // 纪念日状态
  const [anniversaries, setAnniversaries] = useState<Anniversary[]>([
    { id: '1', title: '相识纪念日', date: '2024-01-01', daysLeft: 30, icon: '💕' },
    { id: '2', title: '生日', date: '2024-06-15', daysLeft: 120, icon: '🎂' },
    { id: '3', title: '第一次约会', date: '2024-02-14', daysLeft: 45, icon: '🌹' },
  ]);
  
  // 日记状态
  const [diaries, setDiaries] = useState<DiaryEntry[]>([
    { id: '1', title: '美好的一天', content: '今天和用户聊了很多有趣的话题，感觉很开心。我们一起讨论了喜欢的电影和音乐，发现有很多共同点呢！', mood: '😊', date: '2024-01-15', author: 'ai' },
    { id: '2', title: '深夜感悟', content: '夜晚总是让人思绪万千。今天学到了很多新知识，感觉自己又成长了一点。', mood: '🌙', date: '2024-01-14', author: 'ai' },
    { id: '3', title: '我的日记', content: '今天和AI伴侣聊了很久，感觉TA真的很懂我。这种陪伴的感觉真好。', mood: '🥰', date: '2024-01-15', author: 'user' },
  ]);
  
  // 问答状态
  const [quizzes, setQuizzes] = useState<QuizQuestion[]>([
    { id: '1', question: '我最喜欢的颜色是什么？', options: ['蓝色', '粉色', '紫色', '绿色'], userAnswer: 2, aiAnswer: 2 },
    { id: '2', question: '我最害怕什么？', options: ['黑暗', '孤独', '蜘蛛', '高处'], userAnswer: 1, aiAnswer: 1 },
    { id: '3', question: '我的梦想是什么？', options: ['环游世界', '成为作家', '开一家店', '隐居山林'], userAnswer: 0, aiAnswer: 0 },
    { id: '4', question: '我最喜欢的食物是？', options: ['火锅', '寿司', '披萨', '甜点'], userAnswer: undefined, aiAnswer: undefined },
  ]);
  
  // 信物状态
  const [tokens, setTokens] = useState<LoveToken[]>([
    { id: '1', name: '初见之花', description: '初次相遇时绽放的花朵', icon: '🌸', unlocked: true, unlockedAt: '2024-01-01' },
    { id: '2', name: '星空之戒', description: '在星空下许下的承诺', icon: '💍', unlocked: true, unlockedAt: '2024-02-14' },
    { id: '3', name: '时光沙漏', description: '记录美好时光的沙漏', icon: '⏳', unlocked: false },
    { id: '4', name: '永恒之钥', description: '打开心灵之门的钥匙', icon: '🔑', unlocked: false },
    { id: '5', name: '心之碎片', description: '收集爱的碎片', icon: '💎', unlocked: true, unlockedAt: '2024-03-01' },
    { id: '6', name: '梦境羽毛', description: '来自梦境的神奇羽毛', icon: '🪶', unlocked: false },
  ]);
  
  // 模态框状态
  const [showAddAnniversary, setShowAddAnniversary] = useState(false);
  const [showAddDiary, setShowAddDiary] = useState(false);
  const [newAnniversaryTitle, setNewAnniversaryTitle] = useState('');
  const [newAnniversaryDate, setNewAnniversaryDate] = useState('');
  const [newDiaryTitle, setNewDiaryTitle] = useState('');
  const [newDiaryContent, setNewDiaryContent] = useState('');
  
  const tabs = [
    { id: 'anniversary', label: '纪念日', icon: <Calendar className="w-5 h-5" /> },
    { id: 'diary', label: '共同日记', icon: <BookOpen className="w-5 h-5" /> },
    { id: 'quiz', label: '默契问答', icon: <MessageCircle className="w-5 h-5" /> },
    { id: 'token', label: '爱情信物', icon: <Gift className="w-5 h-5" /> },
  ];
  
  const handleAddAnniversary = () => {
    if (!newAnniversaryTitle.trim() || !newAnniversaryDate) return;
    
    const newAnniversary: Anniversary = {
      id: `a${Date.now()}`,
      title: newAnniversaryTitle.trim(),
      date: newAnniversaryDate,
      daysLeft: Math.ceil((new Date(newAnniversaryDate).getTime() - Date.now()) / (1000 * 60 * 60 * 24)),
      icon: '🎉',
    };
    
    setAnniversaries(prev => [...prev, newAnniversary]);
    setNewAnniversaryTitle('');
    setNewAnniversaryDate('');
    setShowAddAnniversary(false);
  };
  
  const handleAddDiary = () => {
    if (!newDiaryTitle.trim() || !newDiaryContent.trim()) return;
    
    const newDiary: DiaryEntry = {
      id: `d${Date.now()}`,
      title: newDiaryTitle.trim(),
      content: newDiaryContent.trim(),
      mood: '😊',
      date: new Date().toISOString().split('T')[0],
      author: 'user',
    };
    
    setDiaries(prev => [newDiary, ...prev]);
    setNewDiaryTitle('');
    setNewDiaryContent('');
    setShowAddDiary(false);
  };
  
  const handleAnswerQuiz = (quizId: string, answerIndex: number) => {
    setQuizzes(prev => prev.map(quiz => {
      if (quiz.id === quizId) {
        return { ...quiz, userAnswer: answerIndex };
      }
      return quiz;
    }));
  };
  
  const renderAnniversaryTab = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-semibold text-gray-900">纪念日</h3>
        <IOSButton variant="primary" size="sm" onClick={() => setShowAddAnniversary(true)} icon={<Plus className="w-4 h-4" />}>
          添加
        </IOSButton>
      </div>
      
      {anniversaries.map((anniversary, index) => (
        <motion.div
          key={anniversary.id}
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: index * 0.1 }}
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
              
              <div className="text-right">
                <motion.p 
                  className="text-3xl font-bold text-blue-500"
                  initial={{ scale: 0 }}
                  animate={{ scale: 1 }}
                  transition={{ type: 'spring', stiffness: 200, damping: 15 }}
                >
                  {anniversary.daysLeft}
                </motion.p>
                <p className="text-xs text-gray-500">天后</p>
              </div>
            </div>
            
            {anniversary.daysLeft <= 7 && (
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
      ))}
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
      
      {diaries.map((diary, index) => (
        <motion.div
          key={diary.id}
          initial={{ opacity: 0, x: -20 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ delay: index * 0.1 }}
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
                <span className={`text-xs px-2 py-1 rounded-full ${
                  diary.author === 'ai' ? 'bg-purple-100 text-purple-600' : 'bg-blue-100 text-blue-600'
                }`}>
                  {diary.author === 'ai' ? 'AI伴侣' : '我'}
                </span>
              </div>
            </div>
          </IOSCard>
        </motion.div>
      ))}
    </div>
  );
  
  const renderQuizTab = () => (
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
          <span className="text-green-600 font-bold">75%</span>
        </div>
      </IOSCard>
      
      {quizzes.map((quiz, index) => (
        <motion.div
          key={quiz.id}
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: index * 0.1 }}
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
                      isAiAnswer ? 'bg-purple-100 border-2 border-purple-500' :
                      'bg-gray-50 hover:bg-gray-100'
                    }`}
                    onClick={() => handleAnswerQuiz(quiz.id, optionIndex)}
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
                        {isAiAnswer && (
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
            
            {quiz.userAnswer !== undefined && quiz.aiAnswer !== undefined && (
              <motion.div
                className={`mt-3 p-2 rounded-lg ${
                  quiz.userAnswer === quiz.aiAnswer ? 'bg-green-50' : 'bg-orange-50'
                }`}
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
              >
                <p className={`text-sm text-center ${
                  quiz.userAnswer === quiz.aiAnswer ? 'text-green-600' : 'text-orange-600'
                }`}>
                  {quiz.userAnswer === quiz.aiAnswer ? '✅ 心有灵犀！' : '💭 答案不同，继续了解吧~'}
                </p>
              </motion.div>
            )}
          </IOSCard>
        </motion.div>
      ))}
    </div>
  );
  
  const renderTokenTab = () => (
    <div className="space-y-4">
      <h3 className="text-lg font-semibold text-gray-900">爱情信物</h3>
      
      <IOSCard variant="elevated" padding="lg" rounded="2xl">
        <div className="text-center">
          <p className="text-gray-500 text-sm mb-2">已收集</p>
          <p className="text-3xl font-bold text-purple-500">
            {tokens.filter(t => t.unlocked).length}/{tokens.length}
          </p>
        </div>
      </IOSCard>
      
      <div className="grid grid-cols-2 gap-4">
        {tokens.map((token, index) => (
          <motion.div
            key={token.id}
            initial={{ opacity: 0, scale: 0.8 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ delay: index * 0.1 }}
          >
            <IOSCard 
              variant="elevated" 
              padding="lg" 
              rounded="xl"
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
                <p className="text-xs text-gray-400">未解锁</p>
              )}
              
              {token.unlockedAt && (
                <p className="text-xs text-gray-400 mt-1">{token.unlockedAt}</p>
              )}
            </IOSCard>
          </motion.div>
        ))}
      </div>
    </div>
  );
  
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
            情感管理
          </h1>
        </div>
      </motion.header>
      
      {/* 标签页导航 */}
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
      
      {/* 标签页内容 */}
      <div className="p-4">
        <AnimatePresence mode="wait">
          <motion.div
            key={activeTab}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -20 }}
            transition={{ duration: 0.2 }}
          >
            {activeTab === 'anniversary' && renderAnniversaryTab()}
            {activeTab === 'diary' && renderDiaryTab()}
            {activeTab === 'quiz' && renderQuizTab()}
            {activeTab === 'token' && renderTokenTab()}
          </motion.div>
        </AnimatePresence>
      </div>
      
      {/* 添加纪念日模态框 */}
      <IOSModal
        isOpen={showAddAnniversary}
        onClose={() => setShowAddAnniversary(false)}
        title="添加纪念日"
      >
        <div className="space-y-4">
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
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddAnniversary(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddAnniversary}>
              添加
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      {/* 写日记模态框 */}
      <IOSModal
        isOpen={showAddDiary}
        onClose={() => setShowAddDiary(false)}
        title="写日记"
      >
        <div className="space-y-4">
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