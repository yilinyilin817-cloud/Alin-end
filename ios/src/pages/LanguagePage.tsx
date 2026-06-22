import React, { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Globe, Check, Search } from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSInput from '../components/ui/IOSInput';
import { getThemeById, applyTheme } from '../styles/theme';

interface Language {
  code: string;
  name: string;
  nativeName: string;
  flag: string;
}

const languages: Language[] = [
  { code: 'zh-CN', name: 'Chinese (Simplified)', nativeName: '简体中文', flag: '🇨🇳' },
  { code: 'zh-TW', name: 'Chinese (Traditional)', nativeName: '繁體中文', flag: '🇹🇼' },
  { code: 'en', name: 'English', nativeName: 'English', flag: '🇺🇸' },
  { code: 'ja', name: 'Japanese', nativeName: '日本語', flag: '🇯🇵' },
  { code: 'ko', name: 'Korean', nativeName: '한국어', flag: '🇰🇷' },
  { code: 'fr', name: 'French', nativeName: 'Français', flag: '🇫🇷' },
  { code: 'de', name: 'German', nativeName: 'Deutsch', flag: '🇩🇪' },
  { code: 'es', name: 'Spanish', nativeName: 'Español', flag: '🇪🇸' },
  { code: 'pt', name: 'Portuguese', nativeName: 'Português', flag: '🇵🇹' },
  { code: 'ru', name: 'Russian', nativeName: 'Русский', flag: '🇷🇺' },
  { code: 'ar', name: 'Arabic', nativeName: 'العربية', flag: '🇸🇦' },
  { code: 'th', name: 'Thai', nativeName: 'ไทย', flag: '🇹🇭' },
  { code: 'vi', name: 'Vietnamese', nativeName: 'Tiếng Việt', flag: '🇻🇳' },
  { code: 'id', name: 'Indonesian', nativeName: 'Bahasa Indonesia', flag: '🇮🇩' },
  { code: 'ms', name: 'Malay', nativeName: 'Bahasa Melayu', flag: '🇲🇾' },
];

const LanguagePage: React.FC = () => {
  const navigate = useNavigate();
  const [selectedLanguage, setSelectedLanguage] = useState('zh-CN');
  const [searchQuery, setSearchQuery] = useState('');
  
  useEffect(() => {
    const themeId = parseInt(localStorage.getItem('themeId') || '0');
    const theme = getThemeById(themeId);
    applyTheme(theme);
    
    const savedLang = localStorage.getItem('language') || 'zh-CN';
    setSelectedLanguage(savedLang);
  }, []);
  
  const handleSelectLanguage = (code: string) => {
    setSelectedLanguage(code);
    localStorage.setItem('language', code);
  };
  
  const filteredLanguages = languages.filter(lang => 
    lang.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
    lang.nativeName.includes(searchQuery) ||
    lang.code.toLowerCase().includes(searchQuery.toLowerCase())
  );
  
  return (
    <div className="min-h-screen pb-20" style={{ background: 'var(--color-background)' }}>
      {/* 顶部导航栏 */}
      <motion.header
        className="sticky top-0 z-40 glass-effect"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center px-4 py-3">
          <motion.button
            className="p-2 -ml-2 rounded-full"
            style={{ color: 'var(--color-text-primary)' }}
            onClick={() => navigate(-1)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ArrowLeft className="w-6 h-6" />
          </motion.button>
          
          <h1 className="ml-3 text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
            语言设置
          </h1>
        </div>
      </motion.header>
      
      <div className="p-4 space-y-4">
        {/* 搜索框 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <div className="relative">
            <Search className="absolute left-4 top-1/2 transform -translate-y-1/2 w-5 h-5" 
                    style={{ color: 'var(--color-text-tertiary)' }} />
            <input
              type="text"
              placeholder="搜索语言..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="w-full pl-12 pr-4 py-3 rounded-xl border-2 focus:outline-none"
              style={{ borderColor: '#E0E0E0', background: 'white' }}
              onFocus={(e) => e.target.style.borderColor = 'var(--color-primary)'}
              onBlur={(e) => e.target.style.borderColor = '#E0E0E0'}
            />
          </div>
        </motion.div>
        
        {/* 当前语言 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.15 }}
        >
          <div className="glass-effect rounded-2xl p-4 shadow-md">
            <div className="flex items-center">
              <div 
                className="w-10 h-10 rounded-xl flex items-center justify-center"
                style={{ background: 'var(--color-primary-light)' }}
              >
                <Globe className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
              </div>
              <div className="ml-3">
                <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>当前语言</p>
                <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                  {languages.find(l => l.code === selectedLanguage)?.nativeName || '简体中文'}
                </h3>
              </div>
            </div>
          </div>
        </motion.div>
        
        {/* 语言列表 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          <h2 className="text-sm font-medium mb-3" style={{ color: 'var(--color-text-secondary)' }}>
            选择语言
          </h2>
          
          <div className="glass-effect rounded-2xl overflow-hidden shadow-md">
            {filteredLanguages.map((lang, index) => (
              <motion.div
                key={lang.code}
                className={`flex items-center justify-between p-4 cursor-pointer ${
                  index < filteredLanguages.length - 1 ? 'border-b' : ''
                }`}
                style={{ borderColor: '#F0F0F0' }}
                onClick={() => handleSelectLanguage(lang.code)}
                whileHover={{ background: 'var(--color-surface-light)' }}
                whileTap={{ scale: 0.98 }}
              >
                <div className="flex items-center">
                  <span className="text-2xl mr-3">{lang.flag}</span>
                  <div>
                    <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>
                      {lang.nativeName}
                    </h3>
                    <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                      {lang.name}
                    </p>
                  </div>
                </div>
                
                {selectedLanguage === lang.code && (
                  <motion.div
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                    transition={{ type: 'spring', stiffness: 300, damping: 20 }}
                  >
                    <Check className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                  </motion.div>
                )}
              </motion.div>
            ))}
          </div>
        </motion.div>
        
        {/* 提示信息 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <div className="glass-effect rounded-2xl p-4 shadow-md">
            <p className="text-xs" style={{ color: 'var(--color-text-secondary)' }}>
              💡 语言设置会影响AI伴侣的对话语言和界面显示。更改语言后，AI伴侣将使用相应语言与您交流。
            </p>
          </div>
        </motion.div>
      </div>
    </div>
  );
};

export default LanguagePage;