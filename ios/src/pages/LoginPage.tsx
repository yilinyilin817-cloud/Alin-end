import React, { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { User, Lock, Eye, EyeOff, ArrowRight, Sparkles, Mail, Shield, ArrowLeft } from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSInput from '../components/ui/IOSInput';
import IOSButton from '../components/ui/IOSButton';
import { apiService } from '../services/api';
import { getThemeById, applyTheme } from '../styles/theme';

const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  
  const [showReset, setShowReset] = useState(false);
  const [resetEmail, setResetEmail] = useState('');
  const [resetCode, setResetCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [showNewPassword, setShowNewPassword] = useState(false);
  const [codeSent, setCodeSent] = useState(false);
  const [countdown, setCountdown] = useState(0);
  const [resetSuccess, setResetSuccess] = useState(false);
  
  useEffect(() => {
    const themeId = parseInt(localStorage.getItem('themeId') || '0');
    const theme = getThemeById(themeId);
    applyTheme(theme);
  }, []);
  
  useEffect(() => {
    if (countdown <= 0) return;
    const timer = setTimeout(() => setCountdown(countdown - 1), 1000);
    return () => clearTimeout(timer);
  }, [countdown]);
  
  const handleSendCode = async () => {
    if (!resetEmail) {
      setError('请输入邮箱地址');
      return;
    }
    setIsLoading(true);
    setError('');
    try {
      const res = await apiService.sendResetCode(resetEmail);
      if (res.code === 200 || res.success) {
        setCodeSent(true);
        setCountdown(60);
      } else {
        throw new Error(res.message || '发送验证码失败');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : '发送验证码失败');
    } finally {
      setIsLoading(false);
    }
  };
  
  const handleResetPassword = async () => {
    if (!resetEmail || !resetCode || !newPassword) {
      setError('请填写完整信息');
      return;
    }
    if (newPassword.length < 6) {
      setError('密码长度至少6位');
      return;
    }
    setIsLoading(true);
    setError('');
    try {
      const res = await apiService.resetPassword(resetEmail, resetCode, newPassword);
      if (res.code === 200 || res.success) {
        setResetSuccess(true);
      } else {
        throw new Error(res.message || '重置密码失败');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : '重置密码失败');
    } finally {
      setIsLoading(false);
    }
  };
  
  const handleResetBack = () => {
    setShowReset(false);
    setResetEmail('');
    setResetCode('');
    setNewPassword('');
    setCodeSent(false);
    setCountdown(0);
    setResetSuccess(false);
    setError('');
  };
  
  const handleLogin = async () => {
    if (!username || !password) {
      setError('请输入用户名和密码');
      return;
    }
    
    setIsLoading(true);
    setError('');
    
    try {
      const data = await apiService.login(username, password);
      
      if (data.code !== 200 || !data.data) {
        throw new Error(data.message || '登录失败');
      }
      
      localStorage.setItem('token', `user_${data.data.user_id}`);
      localStorage.setItem('username', data.data.username);
      localStorage.setItem('userId', String(data.data.user_id));
      navigate('/');
    } catch (err) {
      setError(err instanceof Error ? err.message : '登录失败，请检查网络连接');
    } finally {
      setIsLoading(false);
    }
  };
  
  const handleKeyPress = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter') {
      handleLogin();
    }
  };
  
  return (
    <div className="min-h-screen relative overflow-hidden" style={{ background: 'var(--color-background)' }}>
      {/* 装饰性背景元素 */}
      <div className="absolute inset-0 overflow-hidden">
        <motion.div
          className="absolute -top-20 -right-20 w-64 h-64 rounded-full opacity-20"
          style={{ background: 'var(--color-primary)' }}
          animate={{ 
            scale: [1, 1.2, 1],
            x: [0, 20, 0],
            y: [0, -20, 0]
          }}
          transition={{ duration: 8, repeat: Infinity, ease: "easeInOut" }}
        />
        <motion.div
          className="absolute -bottom-32 -left-32 w-96 h-96 rounded-full opacity-15"
          style={{ background: 'var(--color-secondary)' }}
          animate={{ 
            scale: [1, 1.1, 1],
            x: [0, -20, 0],
            y: [0, 20, 0]
          }}
          transition={{ duration: 10, repeat: Infinity, ease: "easeInOut" }}
        />
        <motion.div
          className="absolute top-1/3 left-1/4 w-48 h-48 rounded-full opacity-10"
          style={{ background: 'var(--color-tertiary)' }}
          animate={{ 
            scale: [1, 1.3, 1],
            rotate: [0, 180, 360]
          }}
          transition={{ duration: 15, repeat: Infinity, ease: "easeInOut" }}
        />
      </div>
      
      {/* 粒子效果 */}
      {[...Array(20)].map((_, i) => (
        <motion.div
          key={i}
          className="absolute w-2 h-2 rounded-full"
          style={{ 
            background: 'var(--color-particle)',
            left: `${Math.random() * 100}%`,
            top: `${Math.random() * 100}%`
          }}
          animate={{
            y: [0, -100, 0],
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
              欢迎回来
            </motion.h1>
            <motion.p 
              className="text-lg"
              style={{ color: 'var(--color-text-secondary)' }}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.4 }}
            >
              登录您的 ALin 账号
            </motion.p>
          </div>
          
          {/* 登录卡片 */}
          <motion.div
            initial={{ opacity: 0, y: 30 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.5 }}
          >
            <div className="glass-effect rounded-3xl p-8 shadow-xl">
              {!showReset ? (
                <div className="space-y-5">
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
                        className="w-full pl-12 pr-4 py-4 rounded-xl border-2 focus:outline-none transition-all duration-200"
                        style={{ 
                          borderColor: '#E0E0E0',
                          background: 'white'
                        }}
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
                        placeholder="请输入密码"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        onKeyPress={handleKeyPress}
                        className="w-full pl-12 pr-12 py-4 rounded-xl border-2 focus:outline-none transition-all duration-200"
                        style={{ 
                          borderColor: '#E0E0E0',
                          background: 'white'
                        }}
                        onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                        onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute right-4 top-1/2 transform -translate-y-1/2 p-1 rounded-full hover:bg-gray-100 transition-colors"
                      >
                        {showPassword ? (
                          <EyeOff className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                        ) : (
                          <Eye className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                        )}
                      </button>
                    </div>
                  </div>
                  
                  <motion.button
                    className="w-full py-4 rounded-xl text-white font-semibold text-lg flex items-center justify-center space-x-2 shadow-lg"
                    style={{ 
                      background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)'
                    }}
                    onClick={handleLogin}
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
                        <span>登录</span>
                        <ArrowRight className="w-5 h-5" />
                      </>
                    )}
                  </motion.button>
                  
                  <div className="flex items-center justify-between pt-2">
                    <button
                      type="button"
                      className="text-sm font-medium hover:underline transition-colors"
                      style={{ color: 'var(--color-text-tertiary)' }}
                      onClick={() => { setShowReset(true); setError(''); }}
                    >
                      忘记密码？
                    </button>
                    <button
                      type="button"
                      className="text-sm font-medium hover:underline transition-colors"
                      style={{ color: 'var(--color-primary)' }}
                      onClick={() => navigate('/register')}
                    >
                      没有账号？立即注册
                    </button>
                  </div>
                </div>
              ) : (
                <motion.div
                  className="space-y-5"
                  initial={{ opacity: 0, x: 30 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={{ opacity: 0, x: -30 }}
                  transition={{ type: 'spring', stiffness: 300, damping: 25 }}
                >
                  <div className="flex items-center mb-2">
                    <button
                      type="button"
                      onClick={handleResetBack}
                      className="flex items-center text-sm font-medium p-1 rounded-lg hover:bg-gray-100 transition-colors"
                      style={{ color: 'var(--color-primary)' }}
                    >
                      <ArrowLeft className="w-4 h-4 mr-1" />
                      返回登录
                    </button>
                  </div>
                  
                  <div className="text-center mb-2">
                    <div
                      className="w-16 h-16 mx-auto mb-3 rounded-2xl flex items-center justify-center"
                      style={{ background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)' }}
                    >
                      <Shield className="w-8 h-8 text-white" />
                    </div>
                    <h2 className="text-xl font-bold" style={{ color: 'var(--color-text-primary)' }}>
                      重置密码
                    </h2>
                    <p className="text-sm mt-1" style={{ color: 'var(--color-text-secondary)' }}>
                      {resetSuccess ? '密码重置成功！' : '输入注册邮箱以重置密码'}
                    </p>
                  </div>
                  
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
                  
                  {resetSuccess ? (
                    <motion.div
                      initial={{ opacity: 0, scale: 0.9 }}
                      animate={{ opacity: 1, scale: 1 }}
                      transition={{ type: 'spring', stiffness: 300, damping: 25 }}
                    >
                      <div className="text-center p-4 rounded-xl" style={{ background: '#E8F5E9' }}>
                        <span className="text-3xl mb-2 block">✅</span>
                        <p className="text-sm" style={{ color: '#2E7D32' }}>
                          密码已重置，请使用新密码登录
                        </p>
                      </div>
                      <motion.button
                        className="w-full py-4 mt-4 rounded-xl text-white font-semibold text-lg flex items-center justify-center space-x-2 shadow-lg"
                        style={{ 
                          background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)'
                        }}
                        onClick={handleResetBack}
                        whileHover={{ scale: 1.02, boxShadow: "0 10px 30px rgba(0,0,0,0.2)" }}
                        whileTap={{ scale: 0.98 }}
                      >
                        <ArrowLeft className="w-5 h-5" />
                        <span>返回登录</span>
                      </motion.button>
                    </motion.div>
                  ) : (
                    <>
                      <div className="space-y-1">
                        <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                          邮箱地址
                        </label>
                        <div className="relative">
                          <div className="absolute left-4 top-1/2 transform -translate-y-1/2">
                            <Mail className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                          </div>
                          <input
                            type="email"
                            placeholder="请输入注册邮箱"
                            value={resetEmail}
                            onChange={(e) => setResetEmail(e.target.value)}
                            className="w-full pl-12 pr-4 py-4 rounded-xl border-2 focus:outline-none transition-all duration-200"
                            style={{ 
                              borderColor: '#E0E0E0',
                              background: 'white'
                            }}
                            onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                            onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                          />
                        </div>
                      </div>
                      
                      <div className="space-y-1">
                        <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                          验证码
                        </label>
                        <div className="flex space-x-3">
                          <div className="relative flex-1">
                            <div className="absolute left-4 top-1/2 transform -translate-y-1/2">
                              <Shield className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                            </div>
                            <input
                              type="text"
                              placeholder="请输入验证码"
                              value={resetCode}
                              onChange={(e) => setResetCode(e.target.value)}
                              className="w-full pl-12 pr-4 py-4 rounded-xl border-2 focus:outline-none transition-all duration-200"
                              style={{ 
                                borderColor: '#E0E0E0',
                                background: 'white'
                              }}
                              onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                              onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                            />
                          </div>
                          <motion.button
                            className="px-4 py-4 rounded-xl text-sm font-semibold whitespace-nowrap shadow-sm"
                            style={{ 
                              background: codeSent || countdown > 0
                                ? '#E0E0E0'
                                : 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)',
                              color: codeSent || countdown > 0 ? '#999' : 'white',
                            }}
                            onClick={handleSendCode}
                            disabled={isLoading || countdown > 0}
                            whileHover={countdown <= 0 ? { scale: 1.02 } : {}}
                            whileTap={countdown <= 0 ? { scale: 0.98 } : {}}
                          >
                            {countdown > 0 ? `${countdown}s` : (codeSent ? '重新发送' : '发送验证码')}
                          </motion.button>
                        </div>
                      </div>
                      
                      {codeSent && (
                        <motion.div
                          className="space-y-1"
                          initial={{ opacity: 0, height: 0 }}
                          animate={{ opacity: 1, height: 'auto' }}
                          transition={{ type: 'spring', stiffness: 300, damping: 25 }}
                        >
                          <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                            新密码
                          </label>
                          <div className="relative">
                            <div className="absolute left-4 top-1/2 transform -translate-y-1/2">
                              <Lock className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                            </div>
                            <input
                              type={showNewPassword ? 'text' : 'password'}
                              placeholder="请输入新密码（至少6位）"
                              value={newPassword}
                              onChange={(e) => setNewPassword(e.target.value)}
                              className="w-full pl-12 pr-12 py-4 rounded-xl border-2 focus:outline-none transition-all duration-200"
                              style={{ 
                                borderColor: '#E0E0E0',
                                background: 'white'
                              }}
                              onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
                              onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
                            />
                            <button
                              type="button"
                              onClick={() => setShowNewPassword(!showNewPassword)}
                              className="absolute right-4 top-1/2 transform -translate-y-1/2 p-1 rounded-full hover:bg-gray-100 transition-colors"
                            >
                              {showNewPassword ? (
                                <EyeOff className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                              ) : (
                                <Eye className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
                              )}
                            </button>
                          </div>
                        </motion.div>
                      )}
                      
                      {codeSent && (
                        <motion.button
                          className="w-full py-4 rounded-xl text-white font-semibold text-lg flex items-center justify-center space-x-2 shadow-lg"
                          style={{ 
                            background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)'
                          }}
                          onClick={handleResetPassword}
                          disabled={isLoading}
                          initial={{ opacity: 0, y: 10 }}
                          animate={{ opacity: 1, y: 0 }}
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
                              <span>重置密码</span>
                              <ArrowRight className="w-5 h-5" />
                            </>
                          )}
                        </motion.button>
                      )}
                    </>
                  )}
                </motion.div>
              )}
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

export default LoginPage;