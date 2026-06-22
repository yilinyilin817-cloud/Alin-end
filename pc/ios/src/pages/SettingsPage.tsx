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
  Wifi
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSSwitch from '../components/ui/IOSSwitch';
import IOSModal from '../components/ui/IOSModal';
import IOSButton from '../components/ui/IOSButton';
import IOSInput from '../components/ui/IOSInput';
import { useAppStore } from '../stores/appStore';
import { useUserStore } from '../stores/userStore';
import { apiService } from '../services/api';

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
  const [apiUrl, setApiUrl] = useState(localStorage.getItem('api_base_url') || 'http://localhost:8080');
  const [useMock, setUseMock] = useState(localStorage.getItem('use_mock') !== 'false');
  
  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('userId');
    navigate('/login');
  };
  
  const handleSaveApi = () => {
    apiService.setBaseUrl(apiUrl);
    apiService.setUseMock(useMock);
    setShowApiModal(false);
  };
  
  const themeOptions = [
    { id: 0, name: '默认', color: 'bg-blue-500' },
    { id: 1, name: '粉色', color: 'bg-pink-500' },
    { id: 2, name: '紫色', color: 'bg-purple-500' },
    { id: 3, name: '绿色', color: 'bg-green-500' },
    { id: 4, name: '橙色', color: 'bg-orange-500' },
  ];
  
  const bubbleOptions = [
    { id: 0, name: '薄荷绿 (默认)' },
    { id: 1, name: '粉蓝流光 (VIP)' },
    { id: 2, name: '赛博霓虹 (VIP)' },
    { id: 3, name: '黑金尊享 (VIP)' },
    { id: 4, name: '薰衣草紫 (VIP)' },
    { id: 5, name: '极光绿 (VIP)' },
  ];
  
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
            设置
          </h1>
        </div>
      </motion.header>
      
      <div className="p-4 space-y-6">
        {/* 用户信息 */}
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
              <div className="w-16 h-16 bg-gradient-to-br from-blue-400 to-purple-500 rounded-full flex items-center justify-center">
                <span className="text-white text-2xl font-bold">
                  {user?.nickname?.charAt(0).toUpperCase() || localStorage.getItem('username')?.charAt(0).toUpperCase() || 'U'}
                </span>
              </div>
              
              <div className="ml-4 flex-1">
                <h2 className="text-xl font-bold text-gray-900">
                  {user?.nickname || localStorage.getItem('username') || '用户'}
                </h2>
                <p className="text-gray-500">
                  {user?.email || '未设置邮箱'}
                </p>
                {user?.vipLevel && user.vipLevel > 0 && (
                  <span className="inline-block mt-1 px-2 py-1 bg-yellow-100 text-yellow-800 text-xs font-medium rounded-full">
                    {user.vipName || 'VIP'}
                  </span>
                )}
              </div>
              
              <ChevronRight className="w-5 h-5 text-gray-400" />
            </div>
          </IOSCard>
        </motion.div>
        
        {/* API配置 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.15 }}
        >
          <h2 className="text-lg font-semibold text-gray-900 mb-4">
            API配置
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div className="divide-y divide-gray-100">
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => setShowApiModal(true)}
              >
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-indigo-100 rounded-lg flex items-center justify-center">
                    <Server className="w-5 h-5 text-indigo-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">服务器配置</h3>
                    <p className="text-sm text-gray-500">
                      {useMock ? '模拟模式' : apiUrl}
                    </p>
                  </div>
                </div>
                <ChevronRight className="w-5 h-5 text-gray-400" />
              </div>
              
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-teal-100 rounded-lg flex items-center justify-center">
                    <Wifi className="w-5 h-5 text-teal-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">模拟模式</h3>
                    <p className="text-sm text-gray-500">无需后端服务器即可测试</p>
                  </div>
                </div>
                <IOSSwitch
                  checked={useMock}
                  onChange={(checked) => {
                    setUseMock(checked);
                    apiService.setUseMock(checked);
                  }}
                />
              </div>
            </div>
          </IOSCard>
        </motion.div>
        
        {/* 个性化设置 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          <h2 className="text-lg font-semibold text-gray-900 mb-4">
            个性化设置
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div className="divide-y divide-gray-100">
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => setShowThemeModal(true)}
              >
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-blue-100 rounded-lg flex items-center justify-center">
                    <Palette className="w-5 h-5 text-blue-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">主题风格</h3>
                    <p className="text-sm text-gray-500">
                      {themeOptions[themeId]?.name || '默认'}
                    </p>
                  </div>
                </div>
                <ChevronRight className="w-5 h-5 text-gray-400" />
              </div>
              
              <div 
                className="flex items-center justify-between p-4 cursor-pointer"
                onClick={() => setShowBubbleModal(true)}
              >
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-purple-100 rounded-lg flex items-center justify-center">
                    <Moon className="w-5 h-5 text-purple-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">气泡样式</h3>
                    <p className="text-sm text-gray-500">
                      {bubbleOptions[bubbleStyle]?.name || '薄荷绿'}
                    </p>
                  </div>
                </div>
                <ChevronRight className="w-5 h-5 text-gray-400" />
              </div>
              
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-green-100 rounded-lg flex items-center justify-center">
                    <Bell className="w-5 h-5 text-green-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">粒子动效</h3>
                    <p className="text-sm text-gray-500">聊天气泡上方漂浮微光</p>
                  </div>
                </div>
                <IOSSwitch
                  checked={enableParticles}
                  onChange={setParticles}
                />
              </div>
              
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-orange-100 rounded-lg flex items-center justify-center">
                    <Lock className="w-5 h-5 text-orange-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">视差效果</h3>
                    <p className="text-sm text-gray-500">背景跟随设备传感器移动</p>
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
        
        {/* 数据同步 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <h2 className="text-lg font-semibold text-gray-900 mb-4">
            数据同步
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div className="divide-y divide-gray-100">
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-blue-100 rounded-lg flex items-center justify-center">
                    <Cloud className="w-5 h-5 text-blue-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">聊天记录自动备份</h3>
                    <p className="text-sm text-gray-500">退出应用时静默备份最新消息</p>
                  </div>
                </div>
                <IOSSwitch
                  checked={isAutoBackup}
                  onChange={setAutoBackup}
                />
              </div>
              
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-green-100 rounded-lg flex items-center justify-center">
                    <Shield className="w-5 h-5 text-green-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">VIP消息实时备份</h3>
                    <p className="text-sm text-gray-500">发送或接收消息时立即上云</p>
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
        
        {/* 关于 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.4 }}
        >
          <h2 className="text-lg font-semibold text-gray-900 mb-4">
            关于
          </h2>
          
          <IOSCard variant="elevated" padding="none" rounded="xl">
            <div className="divide-y divide-gray-100">
              <div className="flex items-center justify-between p-4">
                <div className="flex items-center">
                  <div className="w-10 h-10 bg-gray-100 rounded-lg flex items-center justify-center">
                    <Info className="w-5 h-5 text-gray-500" />
                  </div>
                  <div className="ml-3">
                    <h3 className="font-medium text-gray-900">版本信息</h3>
                    <p className="text-sm text-gray-500">ALin iOS v1.0.0</p>
                  </div>
                </div>
                <ChevronRight className="w-5 h-5 text-gray-400" />
              </div>
            </div>
          </IOSCard>
        </motion.div>
        
        {/* 退出登录 */}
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
      
      {/* 退出登录确认模态框 */}
      <IOSModal
        isOpen={showLogoutModal}
        onClose={() => setShowLogoutModal(false)}
        title="确认退出"
      >
        <div className="space-y-4">
          <p className="text-gray-600">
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
      
      {/* 主题选择模态框 */}
      <IOSModal
        isOpen={showThemeModal}
        onClose={() => setShowThemeModal(false)}
        title="选择主题"
      >
        <div className="space-y-4">
          <div className="grid grid-cols-5 gap-4">
            {themeOptions.map((theme) => (
              <motion.button
                key={theme.id}
                className={`w-12 h-12 rounded-full ${theme.color} ${
                  themeId === theme.id ? 'ring-2 ring-offset-2 ring-blue-500' : ''
                }`}
                onClick={() => {
                  setThemeId(theme.id);
                  setShowThemeModal(false);
                }}
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
              />
            ))}
          </div>
        </div>
      </IOSModal>
      
      {/* 气泡样式选择模态框 */}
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
                  ? 'bg-blue-50 border-2 border-blue-500'
                  : 'bg-gray-50 border-2 border-transparent'
              }`}
              onClick={() => {
                setBubbleStyle(bubble.id);
                setShowBubbleModal(false);
              }}
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
            >
              <p className="font-medium text-gray-900">{bubble.name}</p>
            </motion.button>
          ))}
        </div>
      </IOSModal>
      
      {/* API配置模态框 */}
      <IOSModal
        isOpen={showApiModal}
        onClose={() => setShowApiModal(false)}
        title="服务器配置"
      >
        <div className="space-y-4">
          <div>
            <p className="text-sm text-gray-500 mb-2">API服务器地址</p>
            <IOSInput
              type="text"
              placeholder="http://localhost:8080"
              value={apiUrl}
              onChange={(e) => setApiUrl(e.target.value)}
              fullWidth
              size="lg"
            />
          </div>
          
          <div className="flex items-center justify-between p-3 bg-gray-50 rounded-xl">
            <div>
              <p className="font-medium text-gray-900">模拟模式</p>
              <p className="text-sm text-gray-500">使用模拟数据，无需后端服务器</p>
            </div>
            <IOSSwitch
              checked={useMock}
              onChange={setUseMock}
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