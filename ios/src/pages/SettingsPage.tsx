import React, { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  ArrowLeft, 
  User, 
  Palette, 
  Cloud, 
  Shield, 
  Info,
  LogOut,
  ChevronRight,
  Moon,
  Bell,
  Lock,
  Server,
  Globe,
  Volume2,
  MessageCircle,
  Crown
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSSwitch from '../components/ui/IOSSwitch';
import IOSModal from '../components/ui/IOSModal';
import IOSButton from '../components/ui/IOSButton';
import IOSInput from '../components/ui/IOSInput';
import { useAppStore } from '../stores/appStore';
import { useUserStore } from '../stores/userStore';
import { apiService } from '../services/api';
import { getThemeById, applyTheme, themePresets } from '../styles/theme';

const SettingsPage: React.FC = () => {
  const navigate = useNavigate();
  const { 
    themeId, 
    bubbleStyle, 
    enableParticles, 
    parallaxEnabled,
    isRealtimeBackup,
    isAutoBackup,
    setThemeId,
    setBubbleStyle,
    setParticles,
    setParallax,
    setRealtimeBackup,
    setAutoBackup,
  } = useAppStore();
  const { user, logout } = useUserStore();
  
  const [showLogoutModal, setShowLogoutModal] = useState(false);
  const [showThemeModal, setShowThemeModal] = useState(false);
  const [showBubbleModal, setShowBubbleModal] = useState(false);
  const [showApiModal, setShowApiModal] = useState(false);
  const [apiUrl, setApiUrl] = useState(localStorage.getItem('api_base_url') || 'http://127.0.0.1:8001');
  
  useEffect(() => {
    const theme = getThemeById(themeId);
    applyTheme(theme);
  }, [themeId]);
  
  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('userId');
    navigate('/login');
  };
  
  const handleSaveApi = () => {
    apiService.setBaseUrl(apiUrl);
    setShowApiModal(false);
  };
  
  const handleSelectTheme = (id: number) => {
    const theme = getThemeById(id);
    if (theme.isVipOnly && (!user?.vipLevel || user.vipLevel <= 0)) {
      return;
    }
    setThemeId(id);
    setShowThemeModal(false);
  };
  
  const currentTheme = getThemeById(themeId);
  
  const bubbleOptions = [
    { id: 0, name: '薄荷绿 (默认)' },
    { id: 1, name: '粉蓝流光 (VIP)' },
    { id: 2, name: '赛博霓虹 (VIP)' },
    { id: 3, name: '黑金尊享 (VIP)' },
    { id: 4, name: '薰衣草紫 (VIP)' },
    { id: 5, name: '极光绿 (VIP)' },
  ];
  
  const isVip = user?.vipLevel && user.vipLevel > 0;
  
  return (
    <div className="min-h-screen pb-20" style={{ backgroundColor: 'var(--color-background)' }}>
      <motion.header
        className="sticky top-0 z-40 backdrop-blur-lg"
        style={{ 
          backgroundColor: 'color-mix(in srgb, var(--color-surface) 80%, transparent)',
          borderBottom: '1px solid var(--color-surface-light)'
        }}
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center px-4 py-3">
          <motion.button
            className="p-2 -ml-2 rounded-full hover:bg-black/5"
            style={{ color: 'var(--color-text-secondary)' }}
            onClick={() => navigate(-1)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ArrowLeft className="w-6 h-6" />
          </motion.button>
          
          <h1 className="ml-3 text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
            设置
          </h1>
        </div>
      </motion.header>
      
      <div className="p-4 space-y-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <IOSCard
            variant="elevated"
            padding="lg"
            rounded="xl"
            hoverable
            pressable
            onClick={() => navigate('/member')}
          >
            <div className="flex items-center">
              <div 
                className="w-16 h-16 rounded-full flex items-center justify-center"
                style={{ background: `linear-gradient(135deg, var(--color-primary), var(--color-secondary))` }}
              >
                <span className="text-2xl font-bold" style={{ color: 'var(--color-text-inverse)' }}>
                  {user?.nickname?.charAt(0).toUpperCase() || localStorage.getItem('username')?.charAt(0).toUpperCase() || 'U'}
                </span>
              </div>
              
              <div className="ml-4 flex-1">
                <h2 className="text-xl font-bold" style={{ color: 'var(--color-text-primary)' }}>
                  {user?.nickname || localStorage.getItem('username') || '用户'}
                </h2>
                <p style={{ color: 'var(--color-text-tertiary)' }}>
                  {user?.email || '未设置邮箱'}
                </p>
                {user?.vipLevel && user.vipLevel > 0 && (
                  <span 
                    className="inline-block mt-1 px-2 py-1 text-xs font-medium rounded-full"
                    style={{ 
                      backgroundColor: 'var(--color-primary-light)',
                      color: 'var(--color-primary)'
                    }}
                  >
                    {user.vipName || 'VIP'}
                  </span>
                )}
              </div>
              
              <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
            </div>
          </IOSCard>
        </motion.div>
        
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.15 }}
        >
          <h2 className="text-lg font-semibold mb-4" style={{ color: 'var(--color-text-primary)' }}>
            API配置
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div style={{ borderColor: 'var(--color-surface-light)' }} className="divide-y">
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => setShowApiModal(true)}
              >
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-primary-light)' }}
                  >
                    <Server className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>服务器配置</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>
                      {apiUrl}
                    </p>
                  </div>
                </div>
                <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
              </div>
            </div>
          </IOSCard>
        </motion.div>
        
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.18 }}
        >
          <h2 className="text-lg font-semibold mb-4" style={{ color: 'var(--color-text-primary)' }}>
            服务商与语音
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div style={{ borderColor: 'var(--color-surface-light)' }} className="divide-y">
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => navigate('/provider')}
              >
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-primary-light)' }}
                  >
                    <MessageCircle className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>服务商配置</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>LLM模型、TTS语音服务商</p>
                  </div>
                </div>
                <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
              </div>
              
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => navigate('/voice')}
              >
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-tertiary-light)' }}
                  >
                    <Volume2 className="w-5 h-5" style={{ color: 'var(--color-tertiary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>语音设置</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>选择声音、调整语速音调</p>
                  </div>
                </div>
                <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
              </div>
              
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => navigate('/language')}
              >
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-secondary-light)' }}
                  >
                    <Globe className="w-5 h-5" style={{ color: 'var(--color-secondary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>语言设置</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>切换AI对话语言</p>
                  </div>
                </div>
                <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
              </div>
            </div>
          </IOSCard>
        </motion.div>
        
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          <h2 className="text-lg font-semibold mb-4" style={{ color: 'var(--color-text-primary)' }}>
            个性化设置
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div style={{ borderColor: 'var(--color-surface-light)' }} className="divide-y">
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => setShowThemeModal(true)}
              >
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-primary-light)' }}
                  >
                    <Palette className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>主题风格</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>
                      {currentTheme.name}
                    </p>
                  </div>
                </div>
                <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
              </div>
              
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => setShowBubbleModal(true)}
              >
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-tertiary-light)' }}
                  >
                    <Moon className="w-5 h-5" style={{ color: 'var(--color-tertiary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>气泡样式</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>
                      {bubbleOptions[bubbleStyle]?.name || '薄荷绿'}
                    </p>
                  </div>
                </div>
                <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
              </div>
              
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-secondary-light)' }}
                  >
                    <Bell className="w-5 h-5" style={{ color: 'var(--color-secondary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>粒子动效</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>聊天气泡上方漂浮微光</p>
                  </div>
                </div>
                <IOSSwitch
                  checked={enableParticles}
                  onChange={setParticles}
                />
              </div>
              
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-primary-light)' }}
                  >
                    <Lock className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>视差效果</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>背景跟随设备传感器移动</p>
                  </div>
                </div>
                <IOSSwitch
                  checked={parallaxEnabled}
                  onChange={setParallax}
                />
              </div>
            </div>
          </IOSCard>
        </motion.div>
        
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <h2 className="text-lg font-semibold mb-4" style={{ color: 'var(--color-text-primary)' }}>
            数据同步
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div style={{ borderColor: 'var(--color-surface-light)' }} className="divide-y">
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-primary-light)' }}
                  >
                    <Cloud className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>聊天记录自动备份</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>退出应用时静默备份最新消息</p>
                  </div>
                </div>
                <IOSSwitch
                  checked={isAutoBackup}
                  onChange={setAutoBackup}
                />
              </div>
              
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-secondary-light)' }}
                  >
                    <Shield className="w-5 h-5" style={{ color: 'var(--color-secondary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>VIP消息实时备份</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>发送或接收消息时立即上云</p>
                  </div>
                </div>
                <IOSSwitch
                  checked={isRealtimeBackup}
                  onChange={setRealtimeBackup}
                />
              </div>
            </div>
          </IOSCard>
        </motion.div>
        
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.4 }}
        >
          <h2 className="text-lg font-semibold mb-4" style={{ color: 'var(--color-text-primary)' }}>
            关于
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div style={{ borderColor: 'var(--color-surface-light)' }} className="divide-y">
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div 
                    className="w-10 h-10 rounded-lg flex items-center justify-center"
                    style={{ backgroundColor: 'var(--color-surface-light)' }}
                  >
                    <Info className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>版本信息</h3>
                    <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>ALin iOS v1.0.0</p>
                  </div>
                </div>
                <ChevronRight style={{ color: 'var(--color-text-tertiary)' }} className="w-5 h-5" />
              </div>
            </div>
          </IOSCard>
        </motion.div>
        
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.5 }}
        >
          <IOSButton
            variant="danger"
            size="lg"
            fullWidth
            onClick={() => setShowLogoutModal(true)}
            icon={<LogOut className="w-5 h-5" />}
          >
            退出登录
          </IOSButton>
        </motion.div>
      </div>
      
      <IOSModal
        isOpen={showLogoutModal}
        onClose={() => setShowLogoutModal(false)}
        title="确认退出"
      >
        <div className="space-y-4">
          <p style={{ color: 'var(--color-text-secondary)' }}>
            确定要退出登录吗？
          </p>
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowLogoutModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="danger"
              size="lg"
              fullWidth
              onClick={handleLogout}
            >
              退出
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      <IOSModal
        isOpen={showThemeModal}
        onClose={() => setShowThemeModal(false)}
        title="选择主题"
      >
        <div className="space-y-2 max-h-[60vh] overflow-y-auto">
          {themePresets.map((theme) => {
            const isLocked = theme.isVipOnly && !isVip;
            const isSelected = themeId === theme.id;
            
            return (
              <motion.button
                key={theme.id}
                className={`w-full p-3 rounded-xl text-left flex items-center ${
                  isSelected ? 'border-2' : 'border-2 border-transparent'
                } ${isLocked ? 'opacity-60' : ''}`}
                style={{
                  backgroundColor: isSelected ? 'var(--color-primary-light)' : 'var(--color-surface-light)',
                  borderColor: isSelected ? 'var(--color-primary)' : 'transparent',
                  cursor: isLocked ? 'not-allowed' : 'pointer',
                }}
                onClick={() => handleSelectTheme(theme.id)}
                whileHover={!isLocked ? { scale: 1.02 } : {}}
                whileTap={!isLocked ? { scale: 0.98 } : {}}
              >
                <div className="flex items-center gap-3 flex-1 min-w-0">
                  <div className="flex gap-1 shrink-0">
                    <div 
                      className="w-6 h-6 rounded-full border border-white/50"
                      style={{ backgroundColor: theme.primary }}
                    />
                    <div 
                      className="w-6 h-6 rounded-full border border-white/50"
                      style={{ backgroundColor: theme.secondary }}
                    />
                    <div 
                      className="w-6 h-6 rounded-full border border-white/50"
                      style={{ backgroundColor: theme.tertiary }}
                    />
                  </div>
                  
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-1.5">
                      <span className="font-medium truncate" style={{ color: 'var(--color-text-primary)' }}>
                        {theme.name}
                      </span>
                      <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                        {theme.nameEn}
                      </span>
                    </div>
                  </div>
                  
                  {isLocked && (
                    <Crown className="w-4 h-4 shrink-0" style={{ color: 'var(--color-warning)' }} />
                  )}
                  
                  {isSelected && !isLocked && (
                    <div 
                      className="w-5 h-5 rounded-full flex items-center justify-center shrink-0"
                      style={{ backgroundColor: 'var(--color-primary)' }}
                    >
                      <svg className="w-3 h-3 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={3}>
                        <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
                      </svg>
                    </div>
                  )}
                </div>
              </motion.button>
            );
          })}
          
          {!isVip && (
            <motion.button
              className="w-full p-3 rounded-xl text-center mt-2"
              style={{ 
                backgroundColor: 'var(--color-primary-light)',
                color: 'var(--color-primary)'
              }}
              onClick={() => navigate('/member')}
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
            >
              <div className="flex items-center justify-center gap-2">
                <Crown className="w-4 h-4" />
                <span className="font-medium">开通VIP解锁全部主题</span>
              </div>
            </motion.button>
          )}
        </div>
      </IOSModal>
      
      <IOSModal
        isOpen={showBubbleModal}
        onClose={() => setShowBubbleModal(false)}
        title="选择气泡样式"
      >
        <div className="space-y-3">
          {bubbleOptions.map((bubble) => (
            <motion.button
              key={bubble.id}
              className={`w-full p-3 rounded-xl text-left ${
                bubbleStyle === bubble.id
                  ? 'border-2'
                  : 'border-2 border-transparent'
              }`}
              style={{
                backgroundColor: bubbleStyle === bubble.id ? 'var(--color-primary-light)' : 'var(--color-surface-light)',
                borderColor: bubbleStyle === bubble.id ? 'var(--color-primary)' : 'transparent',
              }}
              onClick={() => {
                setBubbleStyle(bubble.id);
                setShowBubbleModal(false);
              }}
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
            >
              <p className="font-medium" style={{ color: 'var(--color-text-primary)' }}>{bubble.name}</p>
            </motion.button>
          ))}
        </div>
      </IOSModal>
      
      <IOSModal
        isOpen={showApiModal}
        onClose={() => setShowApiModal(false)}
        title="服务器配置"
      >
        <div className="space-y-4">
          <div>
            <p className="text-sm mb-2" style={{ color: 'var(--color-text-tertiary)' }}>API服务器地址</p>
            <IOSInput
              type="text"
              placeholder="http://127.0.0.1:8001"
              value={apiUrl}
              onChange={(e) => setApiUrl(e.target.value)}
              fullWidth
              size="lg"
            />
          </div>
          
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowApiModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleSaveApi}
            >
              保存
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default SettingsPage;
