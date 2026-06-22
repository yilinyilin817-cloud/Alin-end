import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence, useScroll, useTransform } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  MessageCircle, Users, User, Settings, Plus, 
  Heart, BookOpen, Sparkles, Calendar, Cloud,
  Bell, Gift, Star, ChevronRight, Timer, Mic
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSNavbar from '../components/layout/IOSNavbar';
import IOSTabBar from '../components/layout/IOSTabBar';
import IOSLoading from '../components/ui/IOSLoading';
import { useChatStore } from '../stores/chatStore';
import { useUserStore } from '../stores/userStore';
import { getThemeById, applyTheme } from '../styles/theme';

const HomePage: React.FC = () => {
  const navigate = useNavigate();
  const { characters, fetchCharacters, isLoading: charactersLoading } = useChatStore();
  const { user, fetchUserProfile, isLoading: userLoading } = useUserStore();
  const [greeting, setGreeting] = useState('');
  const { scrollY } = useScroll();
  const contentOpacity = useTransform(scrollY, [0, 200], [1, 0.97]);
  const headerShadow = useTransform(scrollY, [0, 60], ['0 0 0 rgba(0,0,0,0)', '0 4px 20px rgba(0,0,0,0.06)']);
  
  useEffect(() => {
    const themeId = parseInt(localStorage.getItem('themeId') || '0');
    const theme = getThemeById(themeId);
    applyTheme(theme);
    
    fetchCharacters();
    fetchUserProfile();
    
    const hour = new Date().getHours();
    if (hour < 6) setGreeting('夜深了');
    else if (hour < 12) setGreeting('早上好');
    else if (hour < 14) setGreeting('中午好');
    else if (hour < 18) setGreeting('下午好');
    else setGreeting('晚上好');
  }, [fetchCharacters, fetchUserProfile]);
  
  const recentChats = characters.slice(0, 5);
  const activeCharacter = characters.find(c => c.isActive) || characters[0];
  
  if (charactersLoading || userLoading) {
    return <IOSLoading fullScreen text="加载中..." />;
  }
  
  return (
    <div className="min-h-screen pb-24" style={{ background: 'var(--color-background)' }}>
      {/* 顶部导航 */}
      <motion.header
        className="sticky top-0 z-40 glass-effect"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
        style={{ boxShadow: headerShadow }}
      >
        <div className="flex items-center justify-between px-4 py-3">
          <div>
            <h1 className="text-xl font-bold" style={{ color: 'var(--color-text-primary)' }}>
              ALin
            </h1>
            <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
              {greeting}，{user?.nickname || localStorage.getItem('username') || '主人'}
            </p>
          </div>
          
          <div className="flex items-center space-x-2">
            <motion.button
              className="p-2 rounded-full"
              style={{ background: 'var(--color-primary-light)' }}
              whileHover={{ scale: 1.1 }}
              whileTap={{ scale: 0.9 }}
              onClick={() => navigate('/member')}
            >
              <Bell className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
            </motion.button>
          </div>
        </div>
      </motion.header>
      
      <motion.div className="p-4 space-y-7" style={{ opacity: contentOpacity }}>
        {/* 用户信息卡片 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <div 
            className="rounded-2xl p-5 shadow-lg relative overflow-hidden animate-gradient-shift"
            style={{ 
              background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 40%, var(--color-tertiary) 70%, var(--color-primary) 100%)',
              backgroundSize: '200% 200%'
            }}
          >
            <div className="absolute inset-0 pointer-events-none overflow-hidden">
              <div className="absolute rounded-full" style={{ width: 8, height: 8, background: 'rgba(255,255,255,0.5)', top: '12%', right: '22%', animation: 'floatParticle 4.5s ease-in-out infinite' }} />
              <div className="absolute rounded-full" style={{ width: 5, height: 5, background: 'rgba(255,255,255,0.35)', top: '55%', right: '12%', animation: 'floatParticle 5.5s ease-in-out infinite 0.8s' }} />
              <div className="absolute rounded-full" style={{ width: 6, height: 6, background: 'rgba(255,255,255,0.4)', top: '35%', left: '82%', animation: 'floatParticle 6.5s ease-in-out infinite 1.6s' }} />
            </div>
            <div className="absolute top-0 right-0 w-32 h-32 rounded-full opacity-20" 
                 style={{ background: 'white', transform: 'translate(30%, -30%)' }} />
            <div className="absolute bottom-0 left-0 w-24 h-24 rounded-full opacity-10" 
                 style={{ background: 'white', transform: 'translate(-30%, 30%)' }} />
            <div className="absolute inset-0 pointer-events-none" style={{ background: 'linear-gradient(105deg, transparent 38%, rgba(255,255,255,0.12) 48%, transparent 58%)', backgroundSize: '200% 100%', animation: 'shimmer 3.5s ease-in-out infinite' }} />
            
            <div className="relative z-10 flex items-center">
              <motion.div
                className="w-16 h-16 rounded-2xl flex items-center justify-center shadow-lg"
                style={{ background: 'rgba(255,255,255,0.2)' }}
                whileHover={{ scale: 1.05 }}
              >
                <span className="text-white text-2xl font-bold">
                  {(user?.nickname || localStorage.getItem('username') || 'U').charAt(0).toUpperCase()}
                </span>
              </motion.div>
              
              <div className="ml-4 flex-1">
                <h2 className="text-xl font-bold text-white">
                  {user?.nickname || localStorage.getItem('username') || '用户'}
                </h2>
                <div className="flex items-center space-x-3 mt-1">
                  <span className="text-sm text-white/80 px-2 py-0.5 rounded-full animate-glow" style={{ background: 'rgba(255,215,0,0.2)' }}>
                    Lv.{user?.level || 1}
                  </span>
                  <span className="text-sm text-white/80">·</span>
                  <span className="text-sm text-white/80">
                    {user?.points || 0} 积分
                  </span>
                  {user?.vipLevel && user.vipLevel > 0 && (
                    <>
                      <span className="text-sm text-white/80">·</span>
                      <span className="px-2 py-0.5 rounded-full text-xs font-medium"
                            style={{ background: 'rgba(255,215,0,0.3)', color: '#FFD700' }}>
                        {user.vipName || 'VIP'}
                      </span>
                    </>
                  )}
                </div>
              </div>
              
              <motion.button
                className="p-2 rounded-full"
                style={{ background: 'rgba(255,255,255,0.2)' }}
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
                onClick={() => navigate('/member')}
              >
                <ChevronRight className="w-5 h-5 text-white" />
              </motion.button>
            </div>
            
            {/* 等级进度条 */}
            <div className="mt-4 relative z-10">
              <div className="flex items-center justify-between mb-1">
                <span className="text-xs text-white/70">经验值</span>
                <span className="text-xs text-white/70">{user?.exp || 0}/{500 * (user?.level || 1)}</span>
              </div>
              <div className="w-full h-2 rounded-full overflow-hidden" style={{ background: 'rgba(255,255,255,0.2)' }}>
                <motion.div
                  className="h-full rounded-full"
                  style={{ background: 'white' }}
                  initial={{ width: 0 }}
                  animate={{ width: `${((user?.exp || 0) / (500 * (user?.level || 1))) * 100}%` }}
                  transition={{ duration: 1, delay: 0.5 }}
                />
              </div>
            </div>
          </div>
        </motion.div>
        
        {/* 伴侣卡片 */}
        {activeCharacter && (
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.2 }}
          >
            <div className="flex items-center justify-between mb-3">
              <div>
                <h2 className="text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                  我的伴侣
                </h2>
                <p className="text-xs mt-0.5" style={{ color: 'var(--color-text-tertiary)' }}>与你的AI伙伴互动</p>
              </div>
              <button
                className="text-sm font-medium"
                style={{ color: 'var(--color-primary)' }}
                onClick={() => navigate('/characters')}
              >
                查看全部
              </button>
            </div>
            
            <motion.div className="glass-effect rounded-2xl p-4 shadow-md" whileHover={{ y: -4, boxShadow: '0 16px 32px rgba(0,0,0,0.1)' }} transition={{ type: 'spring', stiffness: 300, damping: 22 }}>
              <div className="flex items-center mb-4">
                <motion.div
                  className="w-14 h-14 rounded-2xl flex items-center justify-center shadow-md"
                  style={{ background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)' }}
                  whileHover={{ scale: 1.05 }}
                >
                  <span className="text-white text-xl font-bold">
                    {activeCharacter.name.charAt(0)}
                  </span>
                </motion.div>
                
                <div className="ml-3 flex-1">
                  <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                    {activeCharacter.name}
                  </h3>
                  <p className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>
                    {activeCharacter.personality || '点击开始聊天'}
                  </p>
                </div>
                
                <div className="text-right">
                  <div className="flex items-center space-x-1">
                    <span className="w-2 h-2 rounded-full inline-block" style={{ background: activeCharacter.affinity > 50 ? '#4CAF50' : activeCharacter.affinity > 20 ? '#FF9800' : '#F44336', boxShadow: `0 0 6px ${activeCharacter.affinity > 50 ? '#4CAF50' : activeCharacter.affinity > 20 ? '#FF9800' : '#F44336'}50` }} />
                    <Heart className="w-4 h-4" style={{ color: 'var(--color-primary)' }} />
                    <span className="font-semibold" style={{ color: 'var(--color-primary)' }}>
                      {activeCharacter.affinity}
                    </span>
                  </div>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>好感度</p>
                </div>
              </div>
              
              {/* 好感度进度条 */}
              <div className="mb-4">
                <div className="w-full h-2 rounded-full overflow-hidden" style={{ background: 'var(--color-primary-light)' }}>
                  <motion.div
                    className="h-full rounded-full"
                    style={{ background: 'linear-gradient(90deg, var(--color-primary) 0%, var(--color-tertiary) 100%)' }}
                    initial={{ width: 0 }}
                    animate={{ width: `${Math.min(100, activeCharacter.affinity / 10)}%` }}
                    transition={{ duration: 1, delay: 0.5 }}
                  />
                </div>
              </div>
              
              {activeCharacter.isActive && (
                <div className="flex items-center space-x-1.5 mb-3 px-1">
                  <div className="flex space-x-1">
                    {[0, 1, 2].map(i => (
                      <span key={i} className="w-1.5 h-1.5 rounded-full inline-block" style={{ background: 'var(--color-primary)', animation: `typingDots 1.4s ease-in-out infinite ${i * 0.2}s` }} />
                    ))}
                  </div>
                  <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>正在思考...</span>
                </div>
              )}
              
              {/* 快速操作按钮 */}
              <div className="grid grid-cols-4 gap-3">
                {[
                  { icon: <MessageCircle className="w-5 h-5" />, label: '聊天', path: `/chat/${activeCharacter.id}`, color: 'var(--color-primary)' },
                  { icon: <Heart className="w-5 h-5" />, label: '伴侣空间', path: `/companion/${activeCharacter.id}`, color: '#FF6B6B' },
                  { icon: <Sparkles className="w-5 h-5" />, label: '互动', path: `/interaction/${activeCharacter.id}`, color: '#4ECDC4' },
                  { icon: <BookOpen className="w-5 h-5" />, label: '朋友圈', path: '/moments', color: '#45B7D1' },
                ].map((action, index) => (
                  <motion.button
                    key={index}
                    className="flex flex-col items-center py-3 rounded-xl"
                    style={{ background: `linear-gradient(135deg, ${action.color}1a, ${action.color}0a)` }}
                    onClick={() => navigate(action.path)}
                    whileHover={{ scale: 1.08, background: `linear-gradient(135deg, ${action.color}30, ${action.color}15)` }}
                    whileTap={{ scale: 0.92 }}
                  >
                    <div style={{ color: action.color }}>{action.icon}</div>
                    <span className="text-xs mt-1 font-medium" style={{ color: action.color }}>
                      {action.label}
                    </span>
                  </motion.button>
                ))}
              </div>
            </motion.div>
          </motion.div>
        )}
        
        {/* 更多功能 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <div className="mb-3">
             <h2 className="text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
               更多功能
             </h2>
             <p className="text-xs mt-0.5" style={{ color: 'var(--color-text-tertiary)' }}>探索更多有趣的功能</p>
           </div>
          
          <div className="grid grid-cols-3 gap-3">
            {[
              { icon: <Calendar className="w-7 h-7" />, label: '生活助手', path: '/life-assistant', color: '#FF9F43' },
              { icon: <Cloud className="w-7 h-7" />, label: '情感管理', path: '/emotion', color: '#6C5CE7' },
              { icon: <Timer className="w-7 h-7" />, label: '专注模式', path: '/focus', color: '#E17055', badge: 'NEW' },
              { icon: <Mic className="w-7 h-7" />, label: '语音通话', path: '/voice-call', color: '#00CEC9' },
              { icon: <Gift className="w-7 h-7" />, label: '礼物商城', path: '/gifts', color: '#FF6B6B' },
              { icon: <Star className="w-7 h-7" />, label: '成就系统', path: '/achievements', color: '#FECA57' },
              { icon: <Settings className="w-7 h-7" />, label: '设置', path: '/settings', color: '#95A5A6' },
              { icon: <Users className="w-7 h-7" />, label: '角色管理', path: '/characters', color: '#00B894' },
            ].map((feature, index) => (
              <motion.button
                key={index}
                className="glass-effect rounded-xl p-4 flex flex-col items-center shadow-sm relative"
                onClick={() => navigate(feature.path)}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: 0.3 + index * 0.06 }}
                whileHover={{ scale: 1.08, y: -6, boxShadow: '0 8px 20px rgba(0,0,0,0.1)' }}
                whileTap={{ scale: 0.93 }}
              >
                {feature.badge && (
                  <span className="absolute -top-1 -right-1 px-1.5 py-0.5 text-[9px] font-bold rounded-full text-white" style={{ background: '#FF4757' }}>
                    {feature.badge}
                  </span>
                )}
                <div 
                  className="w-12 h-12 rounded-2xl flex items-center justify-center mb-2"
                  style={{ background: `linear-gradient(135deg, ${feature.color}28, ${feature.color}10)` }}
                >
                  <div style={{ color: feature.color }}>{feature.icon}</div>
                </div>
                <span className="text-xs font-medium" style={{ color: 'var(--color-text-primary)' }}>
                  {feature.label}
                </span>
              </motion.button>
            ))}
          </div>
        </motion.div>
        
        {/* 最近聊天 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.4 }}
        >
          <div className="flex items-center justify-between mb-3">
            <div>
              <h2 className="text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                最近聊天
              </h2>
              <p className="text-xs mt-0.5" style={{ color: 'var(--color-text-tertiary)' }}>继续之前的对话</p>
            </div>
            <button
              className="text-sm font-medium"
              style={{ color: 'var(--color-primary)' }}
              onClick={() => navigate('/chat')}
            >
              查看全部
            </button>
          </div>
          
          {recentChats.length === 0 ? (
            <div className="glass-effect rounded-2xl p-8 text-center shadow-md">
              <motion.div
                className="w-20 h-20 rounded-full mx-auto mb-4 flex items-center justify-center"
                style={{ background: 'linear-gradient(135deg, var(--color-primary-light), var(--color-tertiary-light))' }}
                animate={{ y: [0, -8, 0], scale: [1, 1.05, 1] }}
                transition={{ duration: 3, repeat: Infinity, ease: 'easeInOut' }}
              >
                <MessageCircle className="w-10 h-10" style={{ color: 'var(--color-primary)' }} />
              </motion.div>
              <h3 className="font-medium mb-2" style={{ color: 'var(--color-text-primary)' }}>
                还没有聊天记录
              </h3>
              <p className="text-sm mb-4" style={{ color: 'var(--color-text-secondary)' }}>
                创建一个AI伴侣开始聊天吧
              </p>
              <motion.button
                className="px-6 py-2 rounded-full text-white font-medium"
                style={{ background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)' }}
                onClick={() => navigate('/characters')}
                whileHover={{ scale: 1.05 }}
                whileTap={{ scale: 0.95 }}
              >
                <Plus className="w-4 h-4 inline mr-1" />
                创建角色
              </motion.button>
            </div>
          ) : (
            <div className="space-y-2">
              {recentChats.map((character, index) => (
                <motion.div
                  key={character.id}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: 0.1 * index }}
                >
                  <motion.div
                    className="glass-effect rounded-xl p-4 shadow-sm cursor-pointer"
                    onClick={() => navigate(`/chat/${character.id}`)}
                    whileHover={{ scale: 1.02, x: 4, boxShadow: '0 8px 20px rgba(0,0,0,0.08)' }}
                    whileTap={{ scale: 0.98 }}
                  >
                    <div className="flex items-center">
                      <div className="relative">
                        <div 
                          className="w-12 h-12 rounded-xl flex items-center justify-center"
                          style={{ background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)' }}
                        >
                          <span className="text-white text-lg font-bold">
                            {character.name.charAt(0)}
                          </span>
                        </div>
                        <span className="absolute -bottom-0.5 -right-0.5 w-3 h-3 rounded-full border-2 border-white" style={{ background: character.isActive ? '#4CAF50' : '#BDBDBD' }} />
                      </div>
                      
                      <div className="ml-3 flex-1 min-w-0">
                        <div className="flex items-center justify-between">
                          <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                            {character.name}
                          </h3>
                          <ChevronRight className="w-4 h-4 flex-shrink-0 ml-1" style={{ color: 'var(--color-text-tertiary)' }} />
                        </div>
                        <p className="text-sm truncate" style={{ color: 'var(--color-text-secondary)' }}>
                          {character.personality || '点击开始聊天'}
                        </p>
                      </div>
                      
                      <div className="ml-2 text-right flex-shrink-0">
                        <div className="flex items-center space-x-1">
                          <Heart className="w-3 h-3" style={{ color: 'var(--color-primary)' }} />
                          <span className="text-sm font-medium" style={{ color: 'var(--color-primary)' }}>
                            {character.affinity}
                          </span>
                        </div>
                      </div>
                    </div>
                  </motion.div>
                  {index < recentChats.length - 1 && (
                    <div className="h-px mx-4" style={{ background: 'var(--color-primary-light)' }} />
                  )}
                </motion.div>
              ))}
            </div>
          )}
        </motion.div>
      </motion.div>
      
      <IOSTabBar
        activeTab="home"
        onTabChange={(tabId) => {
          const routes: Record<string, string> = {
            home: '/',
            chat: '/chat',
            characters: '/characters',
            member: '/member',
            settings: '/settings',
          };
          navigate(routes[tabId] || '/');
        }}
      />
    </div>
  );
};

export default HomePage;