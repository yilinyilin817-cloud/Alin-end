import React, { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { Mail, Lock, User, Eye, EyeOff, ArrowRight, Sparkles } from 'lucide-react';
import { apiService } from '../services/api';
import { getThemeById, applyTheme } from '../styles/theme';

const RegisterPage: React.FC = () => {
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  
  useEffect(() => {
    const themeId = parseInt(localStorage.getItem('themeId') || '0');
    const theme = getThemeById(themeId);
    applyTheme(theme);
  }, []);
  
  const handleRegister = async () => {
    if (!username || !email || !password || !confirmPassword) {
      setError('请填写所有字段');
      return;
    }
    
    if (password !== confirmPassword) {
      setError('两次输入的密码不一致');
      return;
    }
    
    if (password.length < 6) {
      setError('密码长度至少为6位');
      return;
    }
    
    setIsLoading(true);
    setError('');
    
    try {
      const data = await apiService.register(username, password, email);
      
      if (data.code !== 200 || !data.data) {
        throw new Error(data.message || '注册失败');
      }
      
      localStorage.setItem('token', `user_${data.data.user_id}`);
      localStorage.setItem('username', data.data.username);
      localStorage.setItem('userId', String(data.data.user_id));
      navigate('/');
    } catch (err) {
      setError(err instanceof Error ? err.message : '注册失败，请检查网络连接');
    } finally {
      setIsLoading(false);
    }
  };
  
  const handleKeyPress = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter') {
      handleRegister();
    }
  };
  
  return (
    <div className="min-h-screen relative overflow-hidden" style={{ background: 'var(--color-background)' }}>
      {/* 装饰性背景元素 */}
      <div className="absolute inset-0 overflow-hidden">
        <motion.div
          className="absolute -top-20 -left-20 w-64 h-64 rounded-full opacity-20"
          style={{ background: 'var(--color-secondary)' }}
          animate={{ 
            scale: [1, 1.2, 1],
            x: [0, -20, 0],
            y: [0, 20, 0]
          }}
          transition={{ duration: 8, repeat: Infinity, ease: "easeInOut" }}
        />
        <motion.div
          className="absolute -bottom-32 -right-32 w-96 h-96 rounded-full opacity-15"
          style={{ background: 'var(--color-primary)' }}
          animate={{ 
            scale: [1, 1.1, 1],
            x: [0, 20, 0],
            y: [0, -20, 0]
          }}
          transition={{ duration: 10, repeat: Infinity, ease: "easeInOut" }}
        />
      </div>
      
      {/* 粒子效果 */}
      {[...Array(15)].map((_, i) => (
        <motion.div
          key={i}
          className="absolute w-2 h-2 rounded-full"
          style={{ 
            background: 'var(--color-particle)',
            left: `${Math.random() * 100}%`,
            top: `${Math.random() * 100}%`
          }}
          animate={{
            y: [0, -80, 0],
            opacity: [0, 1, 0],
            scale: [0, 1, 0]
          }}
          transition={{
            duration: 3 + Math.random() * 4,
            repeat: Infinity,
            delay: Math.random() * 2,
            ease: "easeOut"
          }}
        />
      ))}
      
      <div className="relative z-10 flex items-center justify-center min-h-screen p-4">
        <motion.div
          className="w-full max-w-md"
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.6, ease: "easeOut" }}
        >
          {/* Logo区域 */}
          <div className="text-center mb-8">
            <motion.div
              className="w-24 h-24 mx-auto mb-6 relative"
              initial={{ scale: 0, rotate: -180 }}
              animate={{ scale: 1, rotate: 0 }}
              transition={{ type: 'spring', stiffness: 200, damping: 15, delay: 0.2 }}
            >
              <div 
                className="w-full h-full rounded-3xl flex items-center justify-center shadow-lg"
                style={{ background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)' }}
              >
                <span className="text-white text-4xl font-bold">A</span>
              </div>
              <motion.div
                className="absolute -top-2 -right-2"
                animate={{ rotate: [0, 15, -15, 0] }}
                transition={{ duration: 2, repeat: Infinity }}
              >
                <Sparkles className="w-6 h-6" style={{ color: 'var(--color-particle)' }} />
              </motion.div>
            </motion.div>
            
            <motion.h1 
              className="text-4xl font-bold mb-3"
              style={{ color: 'var(--color-text-primary)' }}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.3 }}
            >
              创建账号
            </motion.h1>
            <motion.p 
              className="text-lg"
              style={{ color: 'var(--color-text-secondary)' }}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.4 }}
            >
              注册您的 ALin 账号
            </motion.p>
          </div>
          
          {/* 注册卡片 */}
          <motion.div
            initial={{ opacity: 0, y: 30 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.5 }}
          >
            <div className="glass-effect rounded-3xl p-8 shadow-xl">
              <div className="space-y-4">
                {error && (
                  <motion.div
                    className="p-4 rounded-xl text-sm"
                    style={{ 
                      background: '#FFEBEE',
                      color: '#F44336',
                      border: '1px solid #FFCDD2'
                    }}
                    initial={{ opacity: 0, y: -10, scale: 0.95 }}
                    animate={{ opacity: 1, y: 0, scale: 1 }}
                    transition={{ type: "spring", stiffness: 300, damping: 25 }}
                  >
                    <div className="flex items-center">
                      <span className="mr-2">⚠️</span>
                      {error}
                    </div>
                  </motion.div>
                )}
                
                <div className="space-y-1">
                  <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                    用户名
                  </label>
                  <div className="relative">
                    <div className="absolute left-4 top-1/2 transform -translate-y-1/2">
                      <User className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                    </div>
                    <input
                      type="text"
                      placeholder="请输入用户名"
                      value={username}
                      onChange={(e) => setUsername(e.target.value)}
                      onKeyPress={handleKeyPress}
                      className="w-full pl-12 pr-4 py-3 rounded-xl border-2 focus:outline-none transition-all duration-200"
                      style={{ borderColor: '#E0E0E0', background: 'white' }}
                      onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                      onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                    />
                  </div>
                </div>
                
                <div className="space-y-1">
                  <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                    邮箱
                  </label>
                  <div className="relative">
                    <div className="absolute left-4 top-1/2 transform -translate-y-1/2">
                      <Mail className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                    </div>
                    <input
                      type="email"
                      placeholder="请输入邮箱"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      onKeyPress={handleKeyPress}
                      className="w-full pl-12 pr-4 py-3 rounded-xl border-2 focus:outline-none transition-all duration-200"
                      style={{ borderColor: '#E0E0E0', background: 'white' }}
                      onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                      onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                    />
                  </div>
                </div>
                
                <div className="space-y-1">
                  <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                    密码
                  </label>
                  <div className="relative">
                    <div className="absolute left-4 top-1/2 transform -translate-y-1/2">
                      <Lock className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                    </div>
                    <input
                      type={showPassword ? 'text' : 'password'}
                      placeholder="请输入密码（至少6位）"
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      onKeyPress={handleKeyPress}
                      className="w-full pl-12 pr-12 py-3 rounded-xl border-2 focus:outline-none transition-all duration-200"
                      style={{ borderColor: '#E0E0E0', background: 'white' }}
                      onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                      onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-4 top-1/2 transform -translate-y-1/2"
                    >
                      {showPassword ? (
                        <EyeOff className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                      ) : (
                        <Eye className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                      )}
                    </button>
                  </div>
                </div>
                
                <div className="space-y-1">
                  <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                    确认密码
                  </label>
                  <div className="relative">
                    <div className="absolute left-4 top-1/2 transform -translate-y-1/2">
                      <Lock className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                    </div>
                    <input
                      type={showConfirmPassword ? 'text' : 'password'}
                      placeholder="请确认密码"
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      onKeyPress={handleKeyPress}
                      className="w-full pl-12 pr-12 py-3 rounded-xl border-2 focus:outline-none transition-all duration-200"
                      style={{ borderColor: '#E0E0E0', background: 'white' }}
                      onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                      onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                    />
                    <button
                      type="button"
                      onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                      className="absolute right-4 top-1/2 transform -translate-y-1/2"
                    >
                      {showConfirmPassword ? (
                        <EyeOff className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                      ) : (
                        <Eye className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                      )}
                    </button>
                  </div>
                </div>
                
                <motion.button
                  className="w-full py-4 rounded-xl text-white font-semibold text-lg flex items-center justify-center space-x-2 shadow-lg"
                  style={{ background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)' }}
                  onClick={handleRegister}
                  disabled={isLoading}
                  whileHover={{ scale: 1.02, boxShadow: "0 10px 30px rgba(0,0,0,0.2)" }}
                  whileTap={{ scale: 0.98 }}
                >
                  {isLoading ? (
                    <motion.div
                      className="w-6 h-6 border-2 border-white border-t-transparent rounded-full"
                      animate={{ rotate: 360 }}
                      transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                    />
                  ) : (
                    <>
                      <span>注册</span>
                      <ArrowRight className="w-5 h-5" />
                    </>
                  )}
                </motion.button>
                
                <div className="text-center pt-2">
                  <button
                    type="button"
                    className="text-sm font-medium hover:underline transition-colors"
                    style={{ color: 'var(--color-primary)' }}
                    onClick={() => navigate('/login')}
                  >
                    已有账号？立即登录
                  </button>
                </div>
              </div>
            </div>
          </motion.div>
          
          {/* 底部装饰 */}
          <motion.div 
            className="text-center mt-8"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.8 }}
          >
            <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
              ALin AI 智能伴侣 · 让陪伴更有温度
            </p>
          </motion.div>
        </motion.div>
      </div>
    </div>
  );
};

export default RegisterPage;