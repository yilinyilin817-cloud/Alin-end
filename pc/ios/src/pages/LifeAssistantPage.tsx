import React, { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  ArrowLeft, CheckCircle, Circle, Plus, Trash2, 
  Calendar, TrendingUp, Cloud, Sun, CloudRain, 
  Zap, Star, Target, Clock
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import IOSSwitch from '../components/ui/IOSSwitch';

interface TodoItem {
  id: string;
  title: string;
  category: string;
  priority: 'high' | 'medium' | 'low';
  completed: boolean;
  dueDate?: string;
}

interface HabitItem {
  id: string;
  name: string;
  icon: string;
  streak: number;
  completedToday: boolean;
  targetDays: number;
  completedDays: number;
}

type MoodLevel = 'great' | 'good' | 'neutral' | 'bad' | 'terrible';

const LifeAssistantPage: React.FC = () => {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('todo');
  
  // 待办事项状态
  const [todos, setTodos] = useState<TodoItem[]>([
    { id: '1', title: '完成项目报告', category: '工作', priority: 'high', completed: false, dueDate: '今天' },
    { id: '2', title: '去超市购物', category: '生活', priority: 'medium', completed: false, dueDate: '明天' },
    { id: '3', title: '阅读30分钟', category: '学习', priority: 'low', completed: true },
    { id: '4', title: '锻炼身体', category: '健康', priority: 'medium', completed: false },
  ]);
  
  // 习惯追踪状态
  const [habits, setHabits] = useState<HabitItem[]>([
    { id: '1', name: '早起', icon: '🌅', streak: 7, completedToday: true, targetDays: 30, completedDays: 7 },
    { id: '2', name: '阅读', icon: '📚', streak: 3, completedToday: false, targetDays: 30, completedDays: 3 },
    { id: '3', name: '运动', icon: '💪', streak: 5, completedToday: false, targetDays: 30, completedDays: 5 },
    { id: '4', name: '冥想', icon: '🧘', streak: 2, completedToday: true, targetDays: 30, completedDays: 2 },
  ]);
  
  // 情绪天气状态
  const [moodHistory, setMoodHistory] = useState<{ date: string; mood: MoodLevel }[]>([
    { date: '周一', mood: 'good' },
    { date: '周二', mood: 'great' },
    { date: '周三', mood: 'neutral' },
    { date: '周四', mood: 'good' },
    { date: '周五', mood: 'great' },
    { date: '周六', mood: 'good' },
    { date: '周日', mood: 'neutral' },
  ]);
  const [todayMood, setTodayMood] = useState<MoodLevel | null>(null);
  
  // 模态框状态
  const [showAddTodo, setShowAddTodo] = useState(false);
  const [showAddHabit, setShowAddHabit] = useState(false);
  const [newTodoTitle, setNewTodoTitle] = useState('');
  const [newTodoCategory, setNewTodoCategory] = useState('工作');
  const [newHabitName, setNewHabitName] = useState('');
  
  const tabs = [
    { id: 'todo', label: '待办清单', icon: <CheckCircle className="w-5 h-5" /> },
    { id: 'habit', label: '习惯追踪', icon: <Target className="w-5 h-5" /> },
    { id: 'mood', label: '情绪天气', icon: <Cloud className="w-5 h-5" /> },
  ];
  
  const moodOptions: { level: MoodLevel; icon: string; label: string; color: string }[] = [
    { level: 'great', icon: '😊', label: '很棒', color: 'bg-green-100 text-green-600' },
    { level: 'good', icon: '🙂', label: '不错', color: 'bg-blue-100 text-blue-600' },
    { level: 'neutral', icon: '😐', label: '一般', color: 'bg-gray-100 text-gray-600' },
    { level: 'bad', icon: '😔', label: '不好', color: 'bg-orange-100 text-orange-600' },
    { level: 'terrible', icon: '😢', label: '很差', color: 'bg-red-100 text-red-600' },
  ];
  
  const getMoodIcon = (mood: MoodLevel) => {
    return moodOptions.find(m => m.level === mood)?.icon || '😐';
  };
  
  const getMoodColor = (mood: MoodLevel) => {
    return moodOptions.find(m => m.level === mood)?.color || 'bg-gray-100 text-gray-600';
  };
  
  const handleToggleTodo = (id: string) => {
    setTodos(prev => prev.map(todo => 
      todo.id === id ? { ...todo, completed: !todo.completed } : todo
    ));
  };
  
  const handleDeleteTodo = (id: string) => {
    setTodos(prev => prev.filter(todo => todo.id !== id));
  };
  
  const handleAddTodo = () => {
    if (!newTodoTitle.trim()) return;
    
    const newTodo: TodoItem = {
      id: `t${Date.now()}`,
      title: newTodoTitle.trim(),
      category: newTodoCategory,
      priority: 'medium',
      completed: false,
    };
    
    setTodos(prev => [...prev, newTodo]);
    setNewTodoTitle('');
    setShowAddTodo(false);
  };
  
  const handleToggleHabit = (id: string) => {
    setHabits(prev => prev.map(habit => {
      if (habit.id === id) {
        const completedToday = !habit.completedToday;
        return {
          ...habit,
          completedToday,
          streak: completedToday ? habit.streak + 1 : Math.max(0, habit.streak - 1),
          completedDays: completedToday ? habit.completedDays + 1 : Math.max(0, habit.completedDays - 1),
        };
      }
      return habit;
    }));
  };
  
  const handleAddHabit = () => {
    if (!newHabitName.trim()) return;
    
    const newHabit: HabitItem = {
      id: `h${Date.now()}`,
      name: newHabitName.trim(),
      icon: '✨',
      streak: 0,
      completedToday: false,
      targetDays: 30,
      completedDays: 0,
    };
    
    setHabits(prev => [...prev, newHabit]);
    setNewHabitName('');
    setShowAddHabit(false);
  };
  
  const handleSetMood = (mood: MoodLevel) => {
    setTodayMood(mood);
    setMoodHistory(prev => {
      const newHistory = [...prev];
      if (newHistory.length >= 7) {
        newHistory.shift();
      }
      newHistory.push({ date: '今天', mood });
      return newHistory;
    });
  };
  
  const renderTodoTab = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-semibold text-gray-900">待办清单</h3>
        <IOSButton variant="primary" size="sm" onClick={() => setShowAddTodo(true)} icon={<Plus className="w-4 h-4" />}>
          添加
        </IOSButton>
      </div>
      
      {['工作', '生活', '学习', '健康'].map(category => {
        const categoryTodos = todos.filter(t => t.category === category);
        if (categoryTodos.length === 0) return null;
        
        return (
          <div key={category}>
            <h4 className="text-sm font-medium text-gray-500 mb-2">{category}</h4>
            <div className="space-y-2">
              {categoryTodos.map((todo, index) => (
                <motion.div
                  key={todo.id}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: index * 0.05 }}
                >
                  <IOSCard variant="default" padding="md" rounded="xl">
                    <div className="flex items-center">
                      <motion.button
                        className="mr-3"
                        onClick={() => handleToggleTodo(todo.id)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        {todo.completed ? (
                          <CheckCircle className="w-6 h-6 text-green-500" />
                        ) : (
                          <Circle className="w-6 h-6 text-gray-300" />
                        )}
                      </motion.button>
                      
                      <div className="flex-1">
                        <p className={`font-medium ${todo.completed ? 'line-through text-gray-400' : 'text-gray-900'}`}>
                          {todo.title}
                        </p>
                        {todo.dueDate && (
                          <p className="text-xs text-gray-400 mt-1">
                            <Clock className="w-3 h-3 inline mr-1" />
                            {todo.dueDate}
                          </p>
                        )}
                      </div>
                      
                      <div className="flex items-center space-x-2">
                        <span className={`w-2 h-2 rounded-full ${
                          todo.priority === 'high' ? 'bg-red-500' :
                          todo.priority === 'medium' ? 'bg-yellow-500' : 'bg-green-500'
                        }`} />
                        <motion.button
                          className="p-1 text-gray-400 hover:text-red-500"
                          onClick={() => handleDeleteTodo(todo.id)}
                          whileHover={{ scale: 1.1 }}
                          whileTap={{ scale: 0.9 }}
                        >
                          <Trash2 className="w-4 h-4" />
                        </motion.button>
                      </div>
                    </div>
                  </IOSCard>
                </motion.div>
              ))}
            </div>
          </div>
        );
      })}
    </div>
  );
  
  const renderHabitTab = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-semibold text-gray-900">习惯追踪</h3>
        <IOSButton variant="primary" size="sm" onClick={() => setShowAddHabit(true)} icon={<Plus className="w-4 h-4" />}>
          添加
        </IOSButton>
      </div>
      
      <div className="grid grid-cols-2 gap-4">
        {habits.map((habit, index) => (
          <motion.div
            key={habit.id}
            initial={{ opacity: 0, scale: 0.9 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ delay: index * 0.1 }}
          >
            <IOSCard 
              variant="elevated" 
              padding="lg" 
              rounded="xl"
              className={`text-center ${habit.completedToday ? 'border-2 border-green-200' : ''}`}
            >
              <motion.button
                className="w-full"
                onClick={() => handleToggleHabit(habit.id)}
                whileHover={{ scale: 1.02 }}
                whileTap={{ scale: 0.98 }}
              >
                <span className="text-4xl mb-2 block">{habit.icon}</span>
                <h4 className="font-semibold text-gray-900 mb-1">{habit.name}</h4>
                <p className="text-sm text-gray-500 mb-2">连续 {habit.streak} 天</p>
                
                <div className="w-full bg-gray-100 rounded-full h-2 mb-2">
                  <motion.div
                    className="bg-gradient-to-r from-blue-500 to-purple-500 rounded-full h-2"
                    initial={{ width: 0 }}
                    animate={{ width: `${(habit.completedDays / habit.targetDays) * 100}%` }}
                    transition={{ duration: 1, delay: 0.5 }}
                  />
                </div>
                
                <p className="text-xs text-gray-400">
                  {habit.completedDays}/{habit.targetDays} 天
                </p>
                
                {habit.completedToday && (
                  <motion.div
                    className="mt-2 text-green-500"
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                  >
                    <CheckCircle className="w-6 h-6 mx-auto" />
                  </motion.div>
                )}
              </motion.button>
            </IOSCard>
          </motion.div>
        ))}
      </div>
    </div>
  );
  
  const renderMoodTab = () => (
    <div className="space-y-6">
      <div>
        <h3 className="text-lg font-semibold text-gray-900 mb-4">今天的心情</h3>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div className="flex justify-around">
            {moodOptions.map((mood) => (
              <motion.button
                key={mood.level}
                className={`flex flex-col items-center p-3 rounded-xl ${
                  todayMood === mood.level ? mood.color : 'bg-gray-50'
                }`}
                onClick={() => handleSetMood(mood.level)}
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
              >
                <span className="text-3xl mb-1">{mood.icon}</span>
                <span className="text-xs font-medium">{mood.label}</span>
              </motion.button>
            ))}
          </div>
          
          {todayMood && (
            <motion.div
              className="mt-4 p-3 bg-blue-50 rounded-xl text-center"
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
            >
              <p className="text-blue-600 text-sm">
                已记录今天的心情：{moodOptions.find(m => m.level === todayMood)?.label}
              </p>
            </motion.div>
          )}
        </IOSCard>
      </div>
      
      <div>
        <h3 className="text-lg font-semibold text-gray-900 mb-4">本周情绪趋势</h3>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div className="flex items-end justify-around h-40">
            {moodHistory.map((item, index) => {
              const moodHeight = {
                great: 100,
                good: 75,
                neutral: 50,
                bad: 25,
                terrible: 10,
              };
              
              return (
                <div key={index} className="flex flex-col items-center">
                  <motion.div
                    className={`w-10 rounded-t-lg ${getMoodColor(item.mood)}`}
                    initial={{ height: 0 }}
                    animate={{ height: `${moodHeight[item.mood]}%` }}
                    transition={{ duration: 0.5, delay: index * 0.1 }}
                  />
                  <span className="text-xs text-gray-500 mt-2">{item.date}</span>
                  <span className="text-lg mt-1">{getMoodIcon(item.mood)}</span>
                </div>
              );
            })}
          </div>
          
          <div className="mt-4 pt-4 border-t border-gray-100">
            <div className="flex items-center justify-between">
              <div className="flex items-center">
                <TrendingUp className="w-5 h-5 text-green-500 mr-2" />
                <span className="text-sm text-gray-600">本周情绪指数</span>
              </div>
              <span className="text-lg font-semibold text-green-500">良好</span>
            </div>
          </div>
        </IOSCard>
      </div>
      
      <div>
        <h3 className="text-lg font-semibold text-gray-900 mb-4">情绪建议</h3>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div className="space-y-3">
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
                <span className="text-xl mr-3">{tip.icon}</span>
                <p className="text-sm text-gray-600">{tip.text}</p>
              </motion.div>
            ))}
          </div>
        </IOSCard>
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
            生活助手
          </h1>
        </div>
      </motion.header>
      
      {/* 标签页导航 */}
      <div className="px-4 pt-4">
        <div className="flex bg-gray-100 rounded-xl p-1">
          {tabs.map((tab) => (
            <motion.button
              key={tab.id}
              className={`flex-1 flex items-center justify-center py-2 px-4 rounded-lg ${
                activeTab === tab.id
                  ? 'bg-white text-blue-600 shadow-sm'
                  : 'text-gray-500'
              }`}
              onClick={() => setActiveTab(tab.id)}
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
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
            {activeTab === 'todo' && renderTodoTab()}
            {activeTab === 'habit' && renderHabitTab()}
            {activeTab === 'mood' && renderMoodTab()}
          </motion.div>
        </AnimatePresence>
      </div>
      
      {/* 添加待办模态框 */}
      <IOSModal
        isOpen={showAddTodo}
        onClose={() => setShowAddTodo(false)}
        title="添加待办"
      >
        <div className="space-y-4">
          <IOSInput
            type="text"
            placeholder="待办内容"
            value={newTodoTitle}
            onChange={(e) => setNewTodoTitle(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <div>
            <p className="text-sm text-gray-500 mb-2">分类</p>
            <div className="flex flex-wrap gap-2">
              {['工作', '生活', '学习', '健康'].map(category => (
                <motion.button
                  key={category}
                  className={`px-4 py-2 rounded-full text-sm ${
                    newTodoCategory === category
                      ? 'bg-blue-500 text-white'
                      : 'bg-gray-100 text-gray-600'
                  }`}
                  onClick={() => setNewTodoCategory(category)}
                  whileHover={{ scale: 1.05 }}
                  whileTap={{ scale: 0.95 }}
                >
                  {category}
                </motion.button>
              ))}
            </div>
          </div>
          
          <div className="flex space-x-3 pt-4">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddTodo(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddTodo}>
              添加
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      {/* 添加习惯模态框 */}
      <IOSModal
        isOpen={showAddHabit}
        onClose={() => setShowAddHabit(false)}
        title="添加习惯"
      >
        <div className="space-y-4">
          <IOSInput
            type="text"
            placeholder="习惯名称"
            value={newHabitName}
            onChange={(e) => setNewHabitName(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <div className="flex space-x-3 pt-4">
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddHabit(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddHabit}>
              添加
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default LifeAssistantPage;