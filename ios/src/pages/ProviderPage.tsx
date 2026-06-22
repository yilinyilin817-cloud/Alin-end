import React, { useState, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  ArrowLeft, Server, Mic, Volume2, ChevronDown, ChevronRight,
  Plus, Edit, Trash, Check, X, Wifi, Globe, Key, Link,
  MessageCircle, AudioLines, RefreshCw, Save, Loader2
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import IOSSwitch from '../components/ui/IOSSwitch';
import { getThemeById, applyTheme } from '../styles/theme';
import { apiService, LLMProviderConfig, TTSProviderConfig, LLMModel, TTSVoice } from '../services/api';

const ProviderPage: React.FC = () => {
  const navigate = useNavigate();
  const [expandedSection, setExpandedSection] = useState<string | null>('llm');
  
  const [llmProviders, setLlmProviders] = useState<LLMProviderConfig[]>([]);
  const [ttsProviders, setTtsProviders] = useState<TTSProviderConfig[]>([]);
  
  const [llmModels, setLlmModels] = useState<LLMModel[]>([]);
  const [ttsVoices, setTtsVoices] = useState<TTSVoice[]>([]);
  
  const [showLLMModal, setShowLLMModal] = useState(false);
  const [showTTSModal, setShowTTSModal] = useState(false);
  const [editingLLM, setEditingLLM] = useState<LLMProviderConfig | null>(null);
  const [editingTTS, setEditingTTS] = useState<TTSProviderConfig | null>(null);
  
  const [isFetchingModels, setIsFetchingModels] = useState(false);
  const [isFetchingVoices, setIsFetchingVoices] = useState(false);
  
  // LLM表单状态
  const [llmName, setLlmName] = useState('');
  const [llmType, setLlmType] = useState<'openai' | 'claude' | 'gemini' | 'custom'>('openai');
  const [llmBaseUrl, setLlmBaseUrl] = useState('');
  const [llmApiKey, setLlmApiKey] = useState('');
  const [llmModelId, setLlmModelId] = useState('');
  
  // TTS表单状态
  const [ttsName, setTtsName] = useState('');
  const [ttsType, setTtsType] = useState<'openai' | 'fish' | 'wusheng' | 'siliconflow' | 'custom'>('openai');
  const [ttsBaseUrl, setTtsBaseUrl] = useState('');
  const [ttsApiKey, setTtsApiKey] = useState('');
  const [ttsModelId, setTtsModelId] = useState('');
  const [ttsVoiceId, setTtsVoiceId] = useState('');
  const [ttsLanguage, setTtsLanguage] = useState('zh-CN');
  
  useEffect(() => {
    const themeId = parseInt(localStorage.getItem('themeId') || '0');
    const theme = getThemeById(themeId);
    applyTheme(theme);
    
    // 加载保存的配置
    setLlmProviders(apiService.loadLLMProviders());
    setTtsProviders(apiService.loadTTSProviders());
    setLlmModels(apiService.loadLLMModels());
    setTtsVoices(apiService.loadTTSVoices());
  }, []);
  
  const handleFetchLLMModels = async (provider: LLMProviderConfig) => {
    setIsFetchingModels(true);
    try {
      const models = await apiService.fetchLLMModels(provider);
      setLlmModels(models);
      apiService.saveLLMModels(models);
    } catch (error) {
      console.error('获取LLM模型失败:', error);
    } finally {
      setIsFetchingModels(false);
    }
  };
  
  const handleFetchTTSVoices = async (provider: TTSProviderConfig) => {
    setIsFetchingVoices(true);
    try {
      const voices = await apiService.fetchTTSVoices(provider);
      setTtsVoices(voices);
      apiService.saveTTSVoices(voices);
    } catch (error) {
      console.error('获取TTS语音失败:', error);
    } finally {
      setIsFetchingVoices(false);
    }
  };
  
  const handleSaveLLM = () => {
    if (!llmName || !llmBaseUrl || !llmApiKey || !llmModelId) return;
    
    const newProvider: LLMProviderConfig = {
      id: editingLLM?.id || `llm_${Date.now()}`,
      name: llmName,
      type: llmType,
      baseUrl: llmBaseUrl,
      apiKey: llmApiKey,
      modelId: llmModelId,
      isActive: true,
    };
    
    let newProviders: LLMProviderConfig[];
    if (editingLLM) {
      newProviders = llmProviders.map(p => p.id === editingLLM.id ? newProvider : p);
    } else {
      newProviders = [...llmProviders, newProvider];
    }
    
    setLlmProviders(newProviders);
    apiService.saveLLMProviders(newProviders);
    resetLLMForm();
    setShowLLMModal(false);
  };
  
  const handleSaveTTS = () => {
    if (!ttsName || !ttsBaseUrl || !ttsApiKey || !ttsModelId || !ttsVoiceId) return;
    
    const newProvider: TTSProviderConfig = {
      id: editingTTS?.id || `tts_${Date.now()}`,
      name: ttsName,
      type: ttsType,
      baseUrl: ttsBaseUrl,
      apiKey: ttsApiKey,
      modelId: ttsModelId,
      voiceId: ttsVoiceId,
      language: ttsLanguage,
      isActive: true,
    };
    
    let newProviders: TTSProviderConfig[];
    if (editingTTS) {
      newProviders = ttsProviders.map(p => p.id === editingTTS.id ? newProvider : p);
    } else {
      newProviders = [...ttsProviders, newProvider];
    }
    
    setTtsProviders(newProviders);
    apiService.saveTTSProviders(newProviders);
    resetTTSForm();
    setShowTTSModal(false);
  };
  
  const resetLLMForm = () => {
    setLlmName('');
    setLlmType('openai');
    setLlmBaseUrl('');
    setLlmApiKey('');
    setLlmModelId('');
    setEditingLLM(null);
  };
  
  const resetTTSForm = () => {
    setTtsName('');
    setTtsType('openai');
    setTtsBaseUrl('');
    setTtsApiKey('');
    setTtsModelId('');
    setTtsVoiceId('');
    setTtsLanguage('zh-CN');
    setEditingTTS(null);
  };
  
  const editLLM = (provider: LLMProviderConfig) => {
    setEditingLLM(provider);
    setLlmName(provider.name);
    setLlmType(provider.type);
    setLlmBaseUrl(provider.baseUrl);
    setLlmApiKey(provider.apiKey);
    setLlmModelId(provider.modelId);
    setShowLLMModal(true);
  };
  
  const editTTS = (provider: TTSProviderConfig) => {
    setEditingTTS(provider);
    setTtsName(provider.name);
    setTtsType(provider.type);
    setTtsBaseUrl(provider.baseUrl);
    setTtsApiKey(provider.apiKey);
    setTtsModelId(provider.modelId);
    setTtsVoiceId(provider.voiceId);
    setTtsLanguage(provider.language);
    setShowTTSModal(true);
  };
  
  const deleteLLM = (id: string) => {
    const newProviders = llmProviders.filter(p => p.id !== id);
    setLlmProviders(newProviders);
    apiService.saveLLMProviders(newProviders);
  };
  
  const deleteTTS = (id: string) => {
    const newProviders = ttsProviders.filter(p => p.id !== id);
    setTtsProviders(newProviders);
    apiService.saveTTSProviders(newProviders);
  };
  
  const getTtsTypeLabel = (type: string) => {
    switch (type) {
      case 'openai': return 'OpenAI';
      case 'wusheng': return '悟声';
      case 'fish': return 'Fish Audio';
      case 'siliconflow': return 'SiliconFlow';
      default: return '自定义';
    }
  };
  
  const getLlmTypeLabel = (type: string) => {
    switch (type) {
      case 'openai': return 'OpenAI';
      case 'claude': return 'Claude';
      case 'gemini': return 'Gemini';
      default: return '自定义';
    }
  };
  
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
            服务商配置
          </h1>
        </div>
      </motion.header>
      
      <div className="p-4 space-y-4">
        {/* LLM服务商部分 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <div 
            className="glass-effect rounded-2xl overflow-hidden shadow-md cursor-pointer"
            onClick={() => setExpandedSection(expandedSection === 'llm' ? null : 'llm')}
          >
            <div className="flex items-center justify-between p-4">
              <div className="flex items-center">
                <div 
                  className="w-10 h-10 rounded-xl flex items-center justify-center"
                  style={{ background: 'var(--color-primary-light)' }}
                >
                  <MessageCircle className="w-5 h-5" style={{ color: 'var(--color-primary)' }} />
                </div>
                <div className="ml-3">
                  <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                    LLM 模型服务
                  </h3>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                    配置AI对话模型服务商
                  </p>
                </div>
              </div>
              <motion.div
                animate={{ rotate: expandedSection === 'llm' ? 180 : 0 }}
                transition={{ duration: 0.2 }}
              >
                <ChevronDown className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
              </motion.div>
            </div>
            
            <AnimatePresence>
              {expandedSection === 'llm' && (
                <motion.div
                  initial={{ height: 0, opacity: 0 }}
                  animate={{ height: 'auto', opacity: 1 }}
                  exit={{ height: 0, opacity: 0 }}
                  transition={{ duration: 0.3 }}
                  className="overflow-hidden"
                >
                  <div className="px-4 pb-4 space-y-3">
                    {/* 已配置的服务商 */}
                    {llmProviders.map((provider) => (
                      <div 
                        key={provider.id}
                        className="p-3 rounded-xl"
                        style={{ background: provider.isActive ? 'var(--color-primary-light)' : 'var(--color-surface-light)' }}
                      >
                        <div className="flex items-center justify-between">
                          <div className="flex-1">
                            <div className="flex items-center">
                              <h4 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>
                                {provider.name}
                              </h4>
                              <span className="ml-2 px-2 py-0.5 rounded-full text-xs" 
                                    style={{ background: 'var(--color-surface)', color: 'var(--color-text-secondary)' }}>
                                {getLlmTypeLabel(provider.type)}
                              </span>
                              {provider.isActive && (
                                <span className="ml-2 px-2 py-0.5 rounded-full text-xs" 
                                      style={{ background: 'var(--color-primary)', color: 'white' }}>
                                  活跃
                                </span>
                              )}
                            </div>
                            <p className="text-xs mt-1" style={{ color: 'var(--color-text-secondary)' }}>
                              模型: {provider.modelId}
                            </p>
                            <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                              {provider.baseUrl}
                            </p>
                          </div>
                          
                          <div className="flex items-center space-x-2">
                            <motion.button
                              className="p-2 rounded-full"
                              style={{ background: 'var(--color-surface)' }}
                              onClick={(e) => { 
                                e.stopPropagation(); 
                                handleFetchLLMModels(provider);
                              }}
                              whileHover={{ scale: 1.1 }}
                              whileTap={{ scale: 0.9 }}
                              disabled={isFetchingModels}
                            >
                              {isFetchingModels ? (
                                <Loader2 className="w-4 h-4 animate-spin" style={{ color: 'var(--color-primary)' }} />
                              ) : (
                                <RefreshCw className="w-4 h-4" style={{ color: 'var(--color-primary)' }} />
                              )}
                            </motion.button>
                            <motion.button
                              className="p-2 rounded-full"
                              style={{ background: 'var(--color-surface)' }}
                              onClick={(e) => { e.stopPropagation(); editLLM(provider); }}
                              whileHover={{ scale: 1.1 }}
                              whileTap={{ scale: 0.9 }}
                            >
                              <Edit className="w-4 h-4" style={{ color: 'var(--color-primary)' }} />
                            </motion.button>
                            <motion.button
                              className="p-2 rounded-full"
                              style={{ background: 'var(--color-surface)' }}
                              onClick={(e) => { e.stopPropagation(); deleteLLM(provider.id); }}
                              whileHover={{ scale: 1.1 }}
                              whileTap={{ scale: 0.9 }}
                            >
                              <Trash className="w-4 h-4" style={{ color: '#F44336' }} />
                            </motion.button>
                          </div>
                        </div>
                      </div>
                    ))}
                    
                    {/* 可用模型列表 */}
                    {llmModels.length > 0 && (
                      <div className="p-3 rounded-xl" style={{ background: 'var(--color-surface)' }}>
                        <h4 className="text-sm font-medium mb-2" style={{ color: 'var(--color-text-secondary)' }}>
                          可用模型 ({llmModels.length})
                        </h4>
                        <div className="flex flex-wrap gap-2">
                          {llmModels.slice(0, 8).map((model) => (
                            <span 
                              key={model.id}
                              className="px-2 py-1 rounded-lg text-xs"
                              style={{ background: 'var(--color-primary-light)', color: 'var(--color-primary)' }}
                            >
                              {model.name}
                            </span>
                          ))}
                          {llmModels.length > 8 && (
                            <span className="px-2 py-1 rounded-lg text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                              +{llmModels.length - 8} 更多
                            </span>
                          )}
                        </div>
                      </div>
                    )}
                    
                    <motion.button
                      className="w-full p-3 rounded-xl border-2 border-dashed flex items-center justify-center"
                      style={{ borderColor: 'var(--color-primary)', color: 'var(--color-primary)' }}
                      onClick={(e) => { e.stopPropagation(); resetLLMForm(); setShowLLMModal(true); }}
                      whileHover={{ scale: 1.02 }}
                      whileTap={{ scale: 0.98 }}
                    >
                      <Plus className="w-5 h-5 mr-2" />
                      <span className="font-medium">添加 LLM 服务商</span>
                    </motion.button>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        </motion.div>
        
        {/* TTS服务商部分 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          <div 
            className="glass-effect rounded-2xl overflow-hidden shadow-md cursor-pointer"
            onClick={() => setExpandedSection(expandedSection === 'tts' ? null : 'tts')}
          >
            <div className="flex items-center justify-between p-4">
              <div className="flex items-center">
                <div 
                  className="w-10 h-10 rounded-xl flex items-center justify-center"
                  style={{ background: 'var(--color-secondary-light)' }}
                >
                  <AudioLines className="w-5 h-5" style={{ color: 'var(--color-secondary)' }} />
                </div>
                <div className="ml-3">
                  <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>
                    语音服务配置
                  </h3>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                    配置TTS语音合成服务商
                  </p>
                </div>
              </div>
              <motion.div
                animate={{ rotate: expandedSection === 'tts' ? 180 : 0 }}
                transition={{ duration: 0.2 }}
              >
                <ChevronDown className="w-5 h-5" style={{ color: 'var(--color-text-tertiary)' }} />
              </motion.div>
            </div>
            
            <AnimatePresence>
              {expandedSection === 'tts' && (
                <motion.div
                  initial={{ height: 0, opacity: 0 }}
                  animate={{ height: 'auto', opacity: 1 }}
                  exit={{ height: 0, opacity: 0 }}
                  transition={{ duration: 0.3 }}
                  className="overflow-hidden"
                >
                  <div className="px-4 pb-4 space-y-3">
                    {/* 已配置的服务商 */}
                    {ttsProviders.map((provider) => (
                      <div 
                        key={provider.id}
                        className="p-3 rounded-xl"
                        style={{ background: provider.isActive ? 'var(--color-secondary-light)' : 'var(--color-surface-light)' }}
                      >
                        <div className="flex items-center justify-between">
                          <div className="flex-1">
                            <div className="flex items-center">
                              <h4 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>
                                {provider.name}
                              </h4>
                              <span className="ml-2 px-2 py-0.5 rounded-full text-xs" 
                                    style={{ background: 'var(--color-surface)', color: 'var(--color-text-secondary)' }}>
                                {getTtsTypeLabel(provider.type)}
                              </span>
                              {provider.isActive && (
                                <span className="ml-2 px-2 py-0.5 rounded-full text-xs" 
                                      style={{ background: 'var(--color-secondary)', color: 'white' }}>
                                  活跃
                                </span>
                              )}
                            </div>
                            <p className="text-xs mt-1" style={{ color: 'var(--color-text-secondary)' }}>
                              模型: {provider.modelId} | 声音: {provider.voiceId}
                            </p>
                            <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                              语言: {provider.language} | {provider.baseUrl}
                            </p>
                          </div>
                          
                          <div className="flex items-center space-x-2">
                            <motion.button
                              className="p-2 rounded-full"
                              style={{ background: 'var(--color-surface)' }}
                              onClick={(e) => { 
                                e.stopPropagation(); 
                                handleFetchTTSVoices(provider);
                              }}
                              whileHover={{ scale: 1.1 }}
                              whileTap={{ scale: 0.9 }}
                              disabled={isFetchingVoices}
                            >
                              {isFetchingVoices ? (
                                <Loader2 className="w-4 h-4 animate-spin" style={{ color: 'var(--color-secondary)' }} />
                              ) : (
                                <RefreshCw className="w-4 h-4" style={{ color: 'var(--color-secondary)' }} />
                              )}
                            </motion.button>
                            <motion.button
                              className="p-2 rounded-full"
                              style={{ background: 'var(--color-surface)' }}
                              onClick={(e) => { e.stopPropagation(); editTTS(provider); }}
                              whileHover={{ scale: 1.1 }}
                              whileTap={{ scale: 0.9 }}
                            >
                              <Edit className="w-4 h-4" style={{ color: 'var(--color-secondary)' }} />
                            </motion.button>
                            <motion.button
                              className="p-2 rounded-full"
                              style={{ background: 'var(--color-surface)' }}
                              onClick={(e) => { e.stopPropagation(); deleteTTS(provider.id); }}
                              whileHover={{ scale: 1.1 }}
                              whileTap={{ scale: 0.9 }}
                            >
                              <Trash className="w-4 h-4" style={{ color: '#F44336' }} />
                            </motion.button>
                          </div>
                        </div>
                      </div>
                    ))}
                    
                    {/* 可用语音列表 */}
                    {ttsVoices.length > 0 && (
                      <div className="p-3 rounded-xl" style={{ background: 'var(--color-surface)' }}>
                        <h4 className="text-sm font-medium mb-2" style={{ color: 'var(--color-text-secondary)' }}>
                          可用语音 ({ttsVoices.length})
                        </h4>
                        <div className="flex flex-wrap gap-2">
                          {ttsVoices.slice(0, 6).map((voice) => (
                            <span 
                              key={voice.id}
                              className="px-2 py-1 rounded-lg text-xs"
                              style={{ background: 'var(--color-secondary-light)', color: 'var(--color-secondary)' }}
                            >
                              {voice.name}
                            </span>
                          ))}
                          {ttsVoices.length > 6 && (
                            <span className="px-2 py-1 rounded-lg text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                              +{ttsVoices.length - 6} 更多
                            </span>
                          )}
                        </div>
                      </div>
                    )}
                    
                    <motion.button
                      className="w-full p-3 rounded-xl border-2 border-dashed flex items-center justify-center"
                      style={{ borderColor: 'var(--color-secondary)', color: 'var(--color-secondary)' }}
                      onClick={(e) => { e.stopPropagation(); resetTTSForm(); setShowTTSModal(true); }}
                      whileHover={{ scale: 1.02 }}
                      whileTap={{ scale: 0.98 }}
                    >
                      <Plus className="w-5 h-5 mr-2" />
                      <span className="font-medium">添加 TTS 服务商</span>
                    </motion.button>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        </motion.div>
        
        {/* 支持的服务商说明 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <div className="glass-effect rounded-2xl p-4 shadow-md">
            <div className="flex items-start">
              <div 
                className="w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0"
                style={{ background: 'var(--color-tertiary-light)' }}
              >
                <Globe className="w-5 h-5" style={{ color: 'var(--color-tertiary)' }} />
              </div>
              <div className="ml-3">
                <h4 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>
                  支持的服务商
                </h4>
                <div className="mt-2 space-y-2">
                  <div>
                    <p className="text-xs font-medium" style={{ color: 'var(--color-text-secondary)' }}>LLM 模型:</p>
                    <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                      OpenAI, Claude, Gemini, 国内大模型等
                    </p>
                  </div>
                  <div>
                    <p className="text-xs font-medium" style={{ color: 'var(--color-text-secondary)' }}>TTS 语音:</p>
                    <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                      OpenAI TTS, Fish Audio, 悟声, SiliconFlow等
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </motion.div>
      </div>
      
      {/* LLM服务商编辑模态框 */}
      <IOSModal
        isOpen={showLLMModal}
        onClose={() => { setShowLLMModal(false); resetLLMForm(); }}
        title={editingLLM ? '编辑 LLM 服务商' : '添加 LLM 服务商'}
      >
        <div className="space-y-4">
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>服务商类型</label>
            <select
              className="w-full p-3 rounded-xl border-2 focus:outline-none"
              style={{ borderColor: '#E0E0E0', background: 'white' }}
              value={llmType}
              onChange={(e) => {
                const type = e.target.value as any;
                setLlmType(type);
                // 自动填充默认URL
                if (type === 'openai') setLlmBaseUrl('https://api.openai.com/v1');
                else if (type === 'claude') setLlmBaseUrl('https://api.anthropic.com/v1');
                else if (type === 'gemini') setLlmBaseUrl('https://generativelanguage.googleapis.com/v1');
              }}
            >
              <option value="openai">OpenAI</option>
              <option value="claude">Claude</option>
              <option value="gemini">Gemini</option>
              <option value="custom">自定义</option>
            </select>
          </div>
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>服务商名称</label>
            <IOSInput
              type="text"
              placeholder="例如: OpenAI, Claude"
              value={llmName}
              onChange={(e) => setLlmName(e.target.value)}
              fullWidth
              size="md"
            />
          </div>
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>API 地址</label>
            <IOSInput
              type="text"
              placeholder="https://api.openai.com/v1"
              value={llmBaseUrl}
              onChange={(e) => setLlmBaseUrl(e.target.value)}
              fullWidth
              size="md"
            />
          </div>
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>API Key</label>
            <IOSInput
              type="password"
              placeholder="sk-xxx"
              value={llmApiKey}
              onChange={(e) => setLlmApiKey(e.target.value)}
              fullWidth
              size="md"
            />
          </div>
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
              模型 ID
              {llmModels.length > 0 && (
                <span className="ml-2 text-xs" style={{ color: 'var(--color-primary)' }}>
                  (点击选择)
                </span>
              )}
            </label>
            <IOSInput
              type="text"
              placeholder="gpt-4o, claude-3-opus"
              value={llmModelId}
              onChange={(e) => setLlmModelId(e.target.value)}
              fullWidth
              size="md"
            />
            {llmModels.length > 0 && (
              <div className="flex flex-wrap gap-2 mt-2">
                {llmModels.slice(0, 5).map((model) => (
                  <motion.button
                    key={model.id}
                    className="px-2 py-1 rounded-lg text-xs"
                    style={{ 
                      background: llmModelId === model.id ? 'var(--color-primary)' : 'var(--color-primary-light)',
                      color: llmModelId === model.id ? 'white' : 'var(--color-primary)'
                    }}
                    onClick={() => setLlmModelId(model.id)}
                    whileHover={{ scale: 1.05 }}
                    whileTap={{ scale: 0.95 }}
                  >
                    {model.name}
                  </motion.button>
                ))}
              </div>
            )}
          </div>
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => { setShowLLMModal(false); resetLLMForm(); }}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleSaveLLM}
            >
              保存
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      {/* TTS服务商编辑模态框 */}
      <IOSModal
        isOpen={showTTSModal}
        onClose={() => { setShowTTSModal(false); resetTTSForm(); }}
        title={editingTTS ? '编辑 TTS 服务商' : '添加 TTS 服务商'}
      >
        <div className="space-y-4">
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>服务商类型</label>
            <select
              className="w-full p-3 rounded-xl border-2 focus:outline-none"
              style={{ borderColor: '#E0E0E0', background: 'white' }}
              value={ttsType}
              onChange={(e) => {
                const type = e.target.value as any;
                setTtsType(type);
                // 自动填充默认URL
                if (type === 'openai') setTtsBaseUrl('https://api.openai.com/v1');
                else if (type === 'wusheng') setTtsBaseUrl('https://api.wusheng.com');
                else if (type === 'fish') setTtsBaseUrl('https://api.fish.audio');
              }}
            >
              <option value="openai">OpenAI TTS</option>
              <option value="wusheng">悟声</option>
              <option value="fish">Fish Audio</option>
              <option value="siliconflow">SiliconFlow</option>
              <option value="custom">自定义</option>
            </select>
          </div>
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>服务商名称</label>
            <IOSInput
              type="text"
              placeholder="例如: OpenAI TTS, 悟声"
              value={ttsName}
              onChange={(e) => setTtsName(e.target.value)}
              fullWidth
              size="md"
            />
          </div>
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>API 地址</label>
            <IOSInput
              type="text"
              placeholder="https://api.openai.com/v1"
              value={ttsBaseUrl}
              onChange={(e) => setTtsBaseUrl(e.target.value)}
              fullWidth
              size="md"
            />
          </div>
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>API Key</label>
            <IOSInput
              type="password"
              placeholder="sk-xxx"
              value={ttsApiKey}
              onChange={(e) => setTtsApiKey(e.target.value)}
              fullWidth
              size="md"
            />
          </div>
          
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>模型 ID</label>
              <IOSInput
                type="text"
                placeholder="tts-1"
                value={ttsModelId}
                onChange={(e) => setTtsModelId(e.target.value)}
                fullWidth
                size="md"
              />
            </div>
            <div>
              <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>
                声音 ID
                {ttsVoices.length > 0 && (
                  <span className="ml-2 text-xs" style={{ color: 'var(--color-secondary)' }}>
                    (点击选择)
                  </span>
                )}
              </label>
              <IOSInput
                type="text"
                placeholder="alloy"
                value={ttsVoiceId}
                onChange={(e) => setTtsVoiceId(e.target.value)}
                fullWidth
                size="md"
              />
            </div>
          </div>
          
          {ttsVoices.length > 0 && (
            <div className="flex flex-wrap gap-2">
              {ttsVoices.slice(0, 6).map((voice) => (
                <motion.button
                  key={voice.id}
                  className="px-2 py-1 rounded-lg text-xs"
                  style={{ 
                    background: ttsVoiceId === voice.id ? 'var(--color-secondary)' : 'var(--color-secondary-light)',
                    color: ttsVoiceId === voice.id ? 'white' : 'var(--color-secondary)'
                  }}
                  onClick={() => setTtsVoiceId(voice.id)}
                  whileHover={{ scale: 1.05 }}
                  whileTap={{ scale: 0.95 }}
                >
                  {voice.name}
                </motion.button>
              ))}
            </div>
          )}
          
          <div>
            <label className="text-sm font-medium" style={{ color: 'var(--color-text-secondary)' }}>语言</label>
            <select
              className="w-full p-3 rounded-xl border-2 focus:outline-none"
              style={{ borderColor: '#E0E0E0', background: 'white' }}
              value={ttsLanguage}
              onChange={(e) => setTtsLanguage(e.target.value)}
            >
              <option value="zh-CN">中文 (简体)</option>
              <option value="zh-TW">中文 (繁体)</option>
              <option value="en-US">英语 (美国)</option>
              <option value="en-GB">英语 (英国)</option>
              <option value="ja-JP">日语</option>
              <option value="ko-KR">韩语</option>
            </select>
          </div>
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => { setShowTTSModal(false); resetTTSForm(); }}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleSaveTTS}
            >
              保存
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default ProviderPage;