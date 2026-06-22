import React, { useState, useEffect } from 'react';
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

const STORAGE_KEYS = {
  todos: 'todos_data',
  habits: 'habits_data',
  emotions: 'emotion_weather_data',
} as const;

const DEFAULT_TODOS: TodoItem[] = [
  { id: '1', title: '完成项目报告', category: '工作', priority: 'high', completed: false, dueDate: '今天' },
  { id: '2', title: '去超市购物', category: '生活', priority: 'medium', completed: false, dueDate: '明天' },
  { id: '3', title: '阅读30分钟', category: '学习', priority: 'low', completed: true },
  { id: '4', title: '锻炼身体', category: '健康', priority: 'medium', completed: false },
];

const DEFAULT_HABITS: HabitItem[] = [
  { id: '1', name: '早起', icon: '🌅', streak: 7, completedToday: true, targetDays: 30, completedDays: 7 },
  { id: '2', name: '阅读', icon: '📚', streak: 3, completedToday: false, targetDays: 30, completedDays: 3 },
  { id: '3', name: '运动', icon: '💪', streak: 5, completedToday: false, targetDays: 30, completedDays: 5 },
  { id: '4', name: '冥想', icon: '🧘', streak: 2, completedToday: true, targetDays: 30, completedDays: 2 },
];

function getRecentDayLabels(count: number): string[] {
  const days = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
  const labels: string[] = [];
  for (let i = count - 1; i >= 0; i--) {
    const d = new Date();
    d.setDate(d.getDate() - i);
    labels.push(days[d.getDay()]);
  }
  return labels;
}

const DEFAULT_EMOTIONS = (() => {
  const dayLabels = getRecentDayLabels(7);
  const moods: MoodLevel[] = ['good', 'great', 'neutral', 'good', 'great', 'good', 'neutral'];
  return {
    moodHistory: dayLabels.map((date, i) => ({ date, mood: moods[i] })),
    todayMood: null as MoodLevel | null,
  };
})();

function loadFromStorage<T>(key: string, defaultValue: T): T {
  try {
    const stored = localStorage.getItem(key);
    if (stored) {
      return JSON.parse(stored) as T;
    }
  } catch {
    // ignore parse errors
  }
  return defaultValue;
}

function saveToStorage<T>(key: string, value: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // ignore storage errors
  }
}

const LifeAssistantPage: React.FC = () => {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('todo');
  
  const [todos, setTodos] = useState<TodoItem[]>(() => loadFromStorage(STORAGE_KEYS.todos, DEFAULT_TODOS));
  const [habits, setHabits] = useState<HabitItem[]>(() => loadFromStorage(STORAGE_KEYS.habits, DEFAULT_HABITS));
  const [moodHistory, setMoodHistory] = useState<{ date: string; mood: MoodLevel }[]>(() =>
    loadFromStorage(STORAGE_KEYS.emotions, DEFAULT_EMOTIONS).moodHistory
  );
  const [todayMood, setTodayMood] = useState<MoodLevel | null>(() =>
    loadFromStorage(STORAGE_KEYS.emotions, DEFAULT_EMOTIONS).todayMood
  );
  
  const [showAddTodo, setShowAddTodo] = useState(false);
  const [showAddHabit, setShowAddHabit] = useState(false);
  const [newTodoTitle, setNewTodoTitle] = useState('');
  const [newTodoCategory, setNewTodoCategory] = useState('工作');
  const [newHabitName, setNewHabitName] = useState('');
  
  useEffect(() => {
    saveToStorage(STORAGE_KEYS.todos, todos);
  }, [todos]);

  useEffect(() => {
    saveToStorage(STORAGE_KEYS.habits, habits);
  }, [habits]);

  useEffect(() => {
    saveToStorage(STORAGE_KEYS.emotions, { moodHistory, todayMood });
  }, [moodHistory, todayMood]);
  
  const tabs = [
    { id: 'todo', label: '待办清单', icon: <CheckCircle className="w-5 h-5" /> },
    { id: 'habit', label: '习惯追踪', icon: <Target className="w-5 h-5" /> },
    { id: 'mood', label: '情绪天气', icon: <Cloud className="w-5 h-5" /> },
  ];
  
  const moodOptions: { level: MoodLevel; icon: string; label: string; color: string; bgColor: string }[] = [
    { level: 'great', icon: '😊', label: '很棒', color: 'var(--color-success)', bgColor: 'var(--color-surface-light)' },
    { level: 'good', icon: '🙂', label: '不错', color: 'var(--color-info)', bgColor: 'var(--color-secondary-light)' },
    { level: 'neutral', icon: '😐', label: '一般', color: 'var(--color-text-tertiary)', bgColor: 'var(--color-surface-light)' },
    { level: 'bad', icon: '😔', label: '不好', color: 'var(--color-warning)', bgColor: 'var(--color-tertiary-light)' },
    { level: 'terrible', icon: '😢', label: '很差', color: 'var(--color-error)', bgColor: 'var(--color-primary-light)' },
  ];
  
  const getMoodIcon = (mood: MoodLevel) => {
    return moodOptions.find(m => m.level === mood)?.icon || '😐';
  };
  
  const getMoodColor = (mood: MoodLevel) => {
    return moodOptions.find(m => m.level === mood)?.color || 'var(--color-text-tertiary)';
  };

  const getMoodBgColor = (mood: MoodLevel) => {
    return moodOptions.find(m => m.level === mood)?.bgColor || 'var(--color-surface-light)';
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
  
  const getDayLabel = (daysAgo: number): string => {
    const days = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
    const d = new Date();
    d.setDate(d.getDate() - daysAgo);
    return days[d.getDay()];
  };

  const handleSetMood = (mood: MoodLevel) => {
    setTodayMood(mood);
    setMoodHistory(prev => {
      const todayLabel = getDayLabel(0);
      const existing = prev.findIndex(item => item.date === todayLabel);
      if (existing >= 0) {
        const updated = [...prev];
        updated[existing] = { date: todayLabel, mood };
        return updated;
      }
      const newHistory = [...prev];
      if (newHistory.length >= 7) {
        newHistory.shift();
      }
      newHistory.push({ date: todayLabel, mood });
      return newHistory;
    });
  };
  
  const renderTodoTab = () => (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <h3 style={{ fontSize: 18, fontWeight: 600, color: 'var(--color-text-primary)' }}>待办清单</h3>
        <IOSButton variant="primary" size="sm" onClick={() => setShowAddTodo(true)} icon={<Plus className="w-4 h-4" />}>
          添加
        </IOSButton>
      </div>
      
      {['工作', '生活', '学习', '健康'].map(category => {
        const categoryTodos = todos.filter(t => t.category === category);
        if (categoryTodos.length === 0) return null;
        
        return (
          <div key={category}>
            <h4 style={{ fontSize: 14, fontWeight: 500, color: 'var(--color-text-tertiary)', marginBottom: 8 }}>{category}</h4>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {categoryTodos.map((todo, index) => (
                <motion.div
                  key={todo.id}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: index * 0.05 }}
                >
                  <IOSCard variant="default" padding="md" rounded="xl">
                    <div style={{ display: 'flex', alignItems: 'center' }}>
                      <motion.button
                        style={{ marginRight: 12, background: 'none', border: 'none', cursor: 'pointer', padding: 0 }}
                        onClick={() => handleToggleTodo(todo.id)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        {todo.completed ? (
                          <CheckCircle className="w-6 h-6" style={{ color: 'var(--color-success)' }} />
                        ) : (
                          <Circle className="w-6 h-6" style={{ color: 'var(--color-surface-light)' }} />
                        )}
                      </motion.button>
                      
                      <div style={{ flex: 1 }}>
                        <p style={{
                          fontWeight: 500,
                          color: todo.completed ? 'var(--color-text-tertiary)' : 'var(--color-text-primary)',
                          textDecoration: todo.completed ? 'line-through' : 'none',
                        }}>
                          {todo.title}
                        </p>
                        {todo.dueDate && (
                          <p style={{ fontSize: 12, color: 'var(--color-text-tertiary)', marginTop: 4 }}>
                            <Clock className="w-3 h-3" style={{ display: 'inline', marginRight: 4, verticalAlign: 'middle' }} />
                            {todo.dueDate}
                          </p>
                        )}
                      </div>
                      
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <span style={{
                          width: 8,
                          height: 8,
                          borderRadius: '50%',
                          display: 'inline-block',
                          backgroundColor:
                            todo.priority === 'high' ? 'var(--color-error)' :
                            todo.priority === 'medium' ? 'var(--color-warning)' : 'var(--color-success)',
                        }} />
                        <motion.button
                          style={{ padding: 4, background: 'none', border: 'none', cursor: 'pointer', color: 'var(--color-text-tertiary)' }}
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
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <h3 style={{ fontSize: 18, fontWeight: 600, color: 'var(--color-text-primary)' }}>习惯追踪</h3>
        <IOSButton variant="primary" size="sm" onClick={() => setShowAddHabit(true)} icon={<Plus className="w-4 h-4" />}>
          添加
        </IOSButton>
      </div>
      
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 16 }}>
        {habits.map((habit, index) => (
          <motion.div
            key={habit.id}
            initial={{ opacity: 0, scale: 0.9 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ delay: index * 0.1 }}
          >
            <div style={habit.completedToday ? { border: '2px solid var(--color-success)', borderRadius: 'var(--radius-xl)' } : undefined}>
            <IOSCard 
              variant="elevated" 
              padding="lg" 
              rounded="xl"
            >
              <motion.button
                style={{ width: '100%', background: 'none', border: 'none', cursor: 'pointer', padding: 0 }}
                onClick={() => handleToggleHabit(habit.id)}
                whileHover={{ scale: 1.02 }}
                whileTap={{ scale: 0.98 }}
              >
                <span style={{ fontSize: 36, display: 'block', marginBottom: 8 }}>{habit.icon}</span>
                <h4 style={{ fontWeight: 600, color: 'var(--color-text-primary)', marginBottom: 4 }}>{habit.name}</h4>
                <p style={{ fontSize: 14, color: 'var(--color-text-secondary)', marginBottom: 8 }}>连续 {habit.streak} 天</p>
                
                <div style={{
                  width: '100%',
                  height: 8,
                  borderRadius: 'var(--radius-full)',
                  background: 'var(--color-surface-light)',
                  marginBottom: 8,
                  overflow: 'hidden',
                }}>
                  <motion.div
                    style={{
                      height: 8,
                      borderRadius: 'var(--radius-full)',
                      background: 'linear-gradient(90deg, var(--color-primary), var(--color-tertiary))',
                    }}
                    initial={{ width: 0 }}
                    animate={{ width: `${(habit.completedDays / habit.targetDays) * 100}%` }}
                    transition={{ duration: 1, delay: 0.5 }}
                  />
                </div>
                
                <p style={{ fontSize: 12, color: 'var(--color-text-tertiary)' }}>
                  {habit.completedDays}/{habit.targetDays} 天
                </p>
                
                {habit.completedToday && (
                  <motion.div
                    style={{ marginTop: 8, color: 'var(--color-success)' }}
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                  >
                    <CheckCircle className="w-6 h-6" style={{ margin: '0 auto', display: 'block' }} />
                  </motion.div>
                )}
              </motion.button>
            </IOSCard>
            </div>
          </motion.div>
        ))}
      </div>
    </div>
  );
  
  const renderMoodTab = () => (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      <div>
        <h3 style={{ fontSize: 18, fontWeight: 600, color: 'var(--color-text-primary)', marginBottom: 16 }}>今天的心情</h3>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div style={{ display: 'flex', justifyContent: 'space-around' }}>
            {moodOptions.map((mood) => (
              <motion.button
                key={mood.level}
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  padding: 12,
                  borderRadius: 'var(--radius-xl)',
                  background: todayMood === mood.level ? getMoodBgColor(mood.level) : 'var(--color-surface-light)',
                  border: 'none',
                  cursor: 'pointer',
                }}
                onClick={() => handleSetMood(mood.level)}
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
              >
                <span style={{ fontSize: 28, marginBottom: 4 }}>{mood.icon}</span>
                <span style={{
                  fontSize: 12,
                  fontWeight: 500,
                  color: todayMood === mood.level ? getMoodColor(mood.level) : 'var(--color-text-secondary)',
                }}>{mood.label}</span>
              </motion.button>
            ))}
          </div>
          
          {todayMood && (
            <motion.div
              style={{
                marginTop: 16,
                padding: 12,
                borderRadius: 'var(--radius-xl)',
                background: 'var(--color-primary-light)',
                textAlign: 'center',
              }}
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
            >
              <p style={{ color: 'var(--color-primary)', fontSize: 14 }}>
                已记录今天的心情：{moodOptions.find(m => m.level === todayMood)?.label}
              </p>
            </motion.div>
          )}
        </IOSCard>
      </div>
      
      <div>
        <h3 style={{ fontSize: 18, fontWeight: 600, color: 'var(--color-text-primary)', marginBottom: 16 }}>本周情绪趋势</h3>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div style={{ display: 'flex', alignItems: 'flex-end', justifyContent: 'space-around', height: 160 }}>
            {moodHistory.map((item, index) => {
              const moodHeight = {
                great: 100,
                good: 75,
                neutral: 50,
                bad: 25,
                terrible: 10,
              };
              
              return (
                <div key={index} style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
                  <motion.div
                    style={{
                      width: 40,
                      borderRadius: 'var(--radius-md) var(--radius-md) 0 0',
                      background: getMoodBgColor(item.mood),
                    }}
                    initial={{ height: 0 }}
                    animate={{ height: `${moodHeight[item.mood]}%` }}
                    transition={{ duration: 0.5, delay: index * 0.1 }}
                  />
                  <span style={{ fontSize: 12, color: 'var(--color-text-tertiary)', marginTop: 8 }}>{item.date}</span>
                  <span style={{ fontSize: 18, marginTop: 4 }}>{getMoodIcon(item.mood)}</span>
                </div>
              );
            })}
          </div>
          
          <div style={{ marginTop: 16, paddingTop: 16, borderTop: '1px solid var(--color-surface-light)' }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
              <div style={{ display: 'flex', alignItems: 'center' }}>
                <TrendingUp className="w-5 h-5" style={{ color: 'var(--color-success)', marginRight: 8 }} />
                <span style={{ fontSize: 14, color: 'var(--color-text-secondary)' }}>本周情绪指数</span>
              </div>
              <span style={{ fontSize: 18, fontWeight: 600, color: 'var(--color-success)' }}>良好</span>
            </div>
          </div>
        </IOSCard>
      </div>
      
      <div>
        <h3 style={{ fontSize: 18, fontWeight: 600, color: 'var(--color-text-primary)', marginBottom: 16 }}>情绪建议</h3>
        
        <IOSCard variant="elevated" padding="lg" rounded="2xl">
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {[
              { icon: '🌟', text: '保持积极心态，每天给自己一个微笑' },
              { icon: '💤', text: '保证充足睡眠，让身心得到休息' },
              { icon: '🏃', text: '适当运动，释放压力和负面情绪' },
              { icon: '📖', text: '阅读或学习新知识，充实自己' },
            ].map((tip, index) => (
              <motion.div
                key={index}
                style={{
                  display: 'flex',
                  alignItems: 'flex-start',
                  padding: 12,
                  borderRadius: 'var(--radius-xl)',
                  background: 'var(--color-surface-light)',
                }}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: index * 0.1 }}
              >
                <span style={{ fontSize: 20, marginRight: 12 }}>{tip.icon}</span>
                <p style={{ fontSize: 14, color: 'var(--color-text-secondary)' }}>{tip.text}</p>
              </motion.div>
            ))}
          </div>
        </IOSCard>
      </div>
    </div>
  );
  
  return (
    <div style={{ minHeight: '100vh', background: 'var(--color-background)', paddingBottom: 80 }}>
      <motion.header
        style={{
          position: 'sticky',
          top: 0,
          zIndex: 40,
          backdropFilter: 'blur(20px)',
          WebkitBackdropFilter: 'blur(20px)',
          backgroundColor: 'color-mix(in srgb, var(--color-surface) 80%, transparent)',
          borderBottom: '1px solid var(--color-surface-light)',
        }}
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div style={{ display: 'flex', alignItems: 'center', padding: '12px 16px' }}>
          <motion.button
            style={{
              padding: 8,
              marginLeft: -8,
              borderRadius: '50%',
              background: 'none',
              border: 'none',
              cursor: 'pointer',
              color: 'var(--color-text-secondary)',
            }}
            onClick={() => navigate(-1)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ArrowLeft className="w-6 h-6" />
          </motion.button>
          
          <h1 style={{ marginLeft: 12, fontSize: 18, fontWeight: 600, color: 'var(--color-text-primary)' }}>
            生活助手
          </h1>
        </div>
      </motion.header>
      
      <div style={{ padding: '16px 16px 0' }}>
        <div style={{
          display: 'flex',
          background: 'var(--color-surface-light)',
          borderRadius: 'var(--radius-xl)',
          padding: 4,
        }}>
          {tabs.map((tab) => (
            <motion.button
              key={tab.id}
              style={{
                flex: 1,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                padding: '8px 16px',
                borderRadius: 'var(--radius-lg)',
                border: 'none',
                cursor: 'pointer',
                background: activeTab === tab.id ? 'var(--color-surface)' : 'transparent',
                color: activeTab === tab.id ? 'var(--color-primary)' : 'var(--color-text-tertiary)',
                boxShadow: activeTab === tab.id ? 'var(--shadow-sm)' : 'none',
                fontWeight: 500,
                fontSize: 14,
              }}
              onClick={() => setActiveTab(tab.id)}
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
            >
              {tab.icon}
              <span style={{ marginLeft: 8 }}>{tab.label}</span>
            </motion.button>
          ))}
        </div>
      </div>
      
      <div style={{ padding: 16 }}>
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
      
      <IOSModal
        isOpen={showAddTodo}
        onClose={() => setShowAddTodo(false)}
        title="添加待办"
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <IOSInput
            type="text"
            placeholder="待办内容"
            value={newTodoTitle}
            onChange={(e) => setNewTodoTitle(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <div>
            <p style={{ fontSize: 14, color: 'var(--color-text-tertiary)', marginBottom: 8 }}>分类</p>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {['工作', '生活', '学习', '健康'].map(category => (
                <motion.button
                  key={category}
                  style={{
                    padding: '8px 16px',
                    borderRadius: 'var(--radius-full)',
                    fontSize: 14,
                    border: 'none',
                    cursor: 'pointer',
                    background: newTodoCategory === category ? 'var(--color-primary)' : 'var(--color-surface-light)',
                    color: newTodoCategory === category ? 'var(--color-text-inverse)' : 'var(--color-text-secondary)',
                  }}
                  onClick={() => setNewTodoCategory(category)}
                  whileHover={{ scale: 1.05 }}
                  whileTap={{ scale: 0.95 }}
                >
                  {category}
                </motion.button>
              ))}
            </div>
          </div>
          
          <div style={{ display: 'flex', gap: 12, paddingTop: 16 }}>
            <IOSButton variant="outline" size="lg" fullWidth onClick={() => setShowAddTodo(false)}>
              取消
            </IOSButton>
            <IOSButton variant="primary" size="lg" fullWidth onClick={handleAddTodo}>
              添加
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      <IOSModal
        isOpen={showAddHabit}
        onClose={() => setShowAddHabit(false)}
        title="添加习惯"
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <IOSInput
            type="text"
            placeholder="习惯名称"
            value={newHabitName}
            onChange={(e) => setNewHabitName(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <div style={{ display: 'flex', gap: 12, paddingTop: 16 }}>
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
