import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { Plus, Edit, Trash, MessageCircle, ArrowLeft, Heart, Smile } from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import IOSSwitch from '../components/ui/IOSSwitch';
import IOSLoading from '../components/ui/IOSLoading';
import { useChatStore } from '../stores/chatStore';
import { Character, createDefaultCharacter } from '../types';
import { apiService, LLMModel } from '../services/api';

interface CharacterFormData {
  name: string;
  personality: string;
  systemPrompt: string;
  defaultModelId: string;
  contextLimit: number;
  coreMemory: string;
  enableVoiceReply: boolean;
  enableMultiBubble: boolean;
  showTimestamp: boolean;
  isMuted: boolean;
}

const defaultFormData: CharacterFormData = {
  name: '',
  personality: '',
  systemPrompt: '',
  defaultModelId: '',
  contextLimit: 20,
  coreMemory: '',
  enableVoiceReply: false,
  enableMultiBubble: false,
  showTimestamp: false,
  isMuted: false,
};

const moodEmotionMap: Record<string, string> = {
  '开心': '😊',
  '兴奋': '🤩',
  '平静': '😌',
  '害羞': '😳',
  '难过': '😢',
  '生气': '😤',
  '惊讶': '😲',
  '思念': '🥺',
};

const CharactersPage: React.FC = () => {
  const navigate = useNavigate();
  const {
    characters,
    isLoading,
    error,
    fetchCharacters,
    createCharacter,
    updateCharacter,
    deleteCharacter
  } = useChatStore();

  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showEditModal, setShowEditModal] = useState(false);
  const [showDeleteModal, setShowDeleteModal] = useState(false);
  const [selectedCharacter, setSelectedCharacter] = useState<Character | null>(null);
  const [formData, setFormData] = useState<CharacterFormData>(defaultFormData);
  const [llmModels, setLlmModels] = useState<LLMModel[]>([]);

  useEffect(() => {
    fetchCharacters();
    const models = apiService.loadLLMModels();
    setLlmModels(models);
  }, [fetchCharacters]);

  const updateFormField = <K extends keyof CharacterFormData>(key: K, value: CharacterFormData[K]) => {
    setFormData(prev => ({ ...prev, [key]: value }));
  };

  const handleCreate = async () => {
    if (!formData.name.trim()) return;

    await createCharacter({
      name: formData.name.trim(),
      personality: formData.personality.trim(),
      systemPrompt: formData.systemPrompt.trim(),
      defaultModelId: formData.defaultModelId,
      contextLimit: formData.contextLimit,
      coreMemory: formData.coreMemory.trim(),
      enableVoiceReply: formData.enableVoiceReply,
      enableMultiBubble: formData.enableMultiBubble,
      showTimestamp: formData.showTimestamp,
      isMuted: formData.isMuted,
    });
    setShowCreateModal(false);
    setFormData(defaultFormData);
  };

  const handleEdit = async () => {
    if (!selectedCharacter || !formData.name.trim()) return;

    await updateCharacter({
      ...selectedCharacter,
      name: formData.name.trim(),
      personality: formData.personality.trim(),
      systemPrompt: formData.systemPrompt.trim(),
      defaultModelId: formData.defaultModelId,
      contextLimit: formData.contextLimit,
      coreMemory: formData.coreMemory.trim(),
      enableVoiceReply: formData.enableVoiceReply,
      enableMultiBubble: formData.enableMultiBubble,
      showTimestamp: formData.showTimestamp,
      isMuted: formData.isMuted,
    });
    setShowEditModal(false);
    setSelectedCharacter(null);
    setFormData(defaultFormData);
  };

  const handleDelete = async () => {
    if (!selectedCharacter) return;

    await deleteCharacter(selectedCharacter.id);
    setShowDeleteModal(false);
    setSelectedCharacter(null);
  };

  const openCreateModal = () => {
    setFormData(defaultFormData);
    setShowCreateModal(true);
  };

  const openEditModal = (character: Character) => {
    setSelectedCharacter(character);
    setFormData({
      name: character.name,
      personality: character.personality,
      systemPrompt: character.systemPrompt,
      defaultModelId: character.defaultModelId || '',
      contextLimit: character.contextLimit,
      coreMemory: character.coreMemory,
      enableVoiceReply: character.enableVoiceReply,
      enableMultiBubble: character.enableMultiBubble,
      showTimestamp: character.showTimestamp,
      isMuted: character.isMuted,
    });
    setShowEditModal(true);
  };

  const openDeleteModal = (character: Character) => {
    setSelectedCharacter(character);
    setShowDeleteModal(true);
  };

  const getMoodEmoji = (emotion: string) => {
    return moodEmotionMap[emotion] || '😊';
  };

  const getAffinityColor = (affinity: number) => {
    if (affinity >= 800) return 'var(--color-error)';
    if (affinity >= 500) return 'var(--color-primary)';
    if (affinity >= 200) return 'var(--color-secondary)';
    return 'var(--color-text-tertiary)';
  };

  if (isLoading && characters.length === 0) {
    return <IOSLoading fullScreen text="加载角色列表..." />;
  }

  const renderFormFields = () => (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
      <IOSInput
        type="text"
        placeholder="角色名称"
        value={formData.name}
        onChange={(e) => updateFormField('name', e.target.value)}
        fullWidth
        size="lg"
        label="名称"
      />

      <IOSInput
        type="text"
        placeholder="性格描述（可选）"
        value={formData.personality}
        onChange={(e) => updateFormField('personality', e.target.value)}
        fullWidth
        size="lg"
        label="性格描述"
      />

      <div>
        <label style={{ display: 'block', fontSize: '14px', fontWeight: 500, color: 'var(--color-text-secondary)', marginBottom: '6px' }}>
          系统提示词
        </label>
        <textarea
          placeholder="设定角色的行为方式和回复风格..."
          value={formData.systemPrompt}
          onChange={(e) => updateFormField('systemPrompt', e.target.value)}
          style={{
            width: '100%',
            minHeight: '80px',
            padding: '12px 16px',
            borderRadius: '12px',
            border: '2px solid var(--color-surface-light)',
            background: 'var(--color-surface)',
            color: 'var(--color-text-primary)',
            fontSize: '15px',
            resize: 'vertical',
            outline: 'none',
            transition: 'border-color 0.2s',
            fontFamily: 'inherit',
          }}
          onFocus={(e) => {
            e.target.style.borderColor = 'var(--color-primary)';
            e.target.style.boxShadow = '0 0 0 3px var(--color-primary-light)';
          }}
          onBlur={(e) => {
            e.target.style.borderColor = 'var(--color-surface-light)';
            e.target.style.boxShadow = 'none';
          }}
        />
      </div>

      <div>
        <label style={{ display: 'block', fontSize: '14px', fontWeight: 500, color: 'var(--color-text-secondary)', marginBottom: '6px' }}>
          默认模型
        </label>
        <select
          value={formData.defaultModelId}
          onChange={(e) => updateFormField('defaultModelId', e.target.value)}
          style={{
            width: '100%',
            padding: '12px 16px',
            borderRadius: '12px',
            border: '2px solid var(--color-surface-light)',
            background: 'var(--color-surface)',
            color: 'var(--color-text-primary)',
            fontSize: '15px',
            outline: 'none',
            appearance: 'none',
            cursor: 'pointer',
            transition: 'border-color 0.2s',
          }}
          onFocus={(e) => {
            e.target.style.borderColor = 'var(--color-primary)';
          }}
          onBlur={(e) => {
            e.target.style.borderColor = 'var(--color-surface-light)';
          }}
        >
          <option value="">默认模型</option>
          {llmModels.map(model => (
            <option key={model.id} value={model.id}>
              {model.name}
            </option>
          ))}
        </select>
      </div>

      <div>
        <label style={{ display: 'block', fontSize: '14px', fontWeight: 500, color: 'var(--color-text-secondary)', marginBottom: '6px' }}>
          上下文长度: {formData.contextLimit}
        </label>
        <input
          type="range"
          min={5}
          max={100}
          value={formData.contextLimit}
          onChange={(e) => updateFormField('contextLimit', parseInt(e.target.value))}
          style={{
            width: '100%',
            height: '6px',
            borderRadius: '3px',
            appearance: 'none',
            background: `linear-gradient(to right, var(--color-primary) 0%, var(--color-primary) ${((formData.contextLimit - 5) / 95) * 100}%, var(--color-surface-light) ${((formData.contextLimit - 5) / 95) * 100}%, var(--color-surface-light) 100%)`,
            outline: 'none',
            cursor: 'pointer',
          }}
        />
        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', color: 'var(--color-text-tertiary)', marginTop: '4px' }}>
          <span>5</span>
          <span>100</span>
        </div>
      </div>

      <div>
        <label style={{ display: 'block', fontSize: '14px', fontWeight: 500, color: 'var(--color-text-secondary)', marginBottom: '6px' }}>
          核心记忆
        </label>
        <textarea
          placeholder="角色始终记住的关键信息..."
          value={formData.coreMemory}
          onChange={(e) => updateFormField('coreMemory', e.target.value)}
          style={{
            width: '100%',
            minHeight: '60px',
            padding: '12px 16px',
            borderRadius: '12px',
            border: '2px solid var(--color-surface-light)',
            background: 'var(--color-surface)',
            color: 'var(--color-text-primary)',
            fontSize: '15px',
            resize: 'vertical',
            outline: 'none',
            transition: 'border-color 0.2s',
            fontFamily: 'inherit',
          }}
          onFocus={(e) => {
            e.target.style.borderColor = 'var(--color-primary)';
            e.target.style.boxShadow = '0 0 0 3px var(--color-primary-light)';
          }}
          onBlur={(e) => {
            e.target.style.borderColor = 'var(--color-surface-light)';
            e.target.style.boxShadow = 'none';
          }}
        />
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', gap: '12px', paddingTop: '8px' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <span style={{ fontSize: '15px', color: 'var(--color-text-primary)', fontWeight: 500 }}>语音回复</span>
          <IOSSwitch
            checked={formData.enableVoiceReply}
            onChange={(val) => updateFormField('enableVoiceReply', val)}
          />
        </div>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <span style={{ fontSize: '15px', color: 'var(--color-text-primary)', fontWeight: 500 }}>多气泡模式</span>
          <IOSSwitch
            checked={formData.enableMultiBubble}
            onChange={(val) => updateFormField('enableMultiBubble', val)}
          />
        </div>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <span style={{ fontSize: '15px', color: 'var(--color-text-primary)', fontWeight: 500 }}>显示时间戳</span>
          <IOSSwitch
            checked={formData.showTimestamp}
            onChange={(val) => updateFormField('showTimestamp', val)}
          />
        </div>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <span style={{ fontSize: '15px', color: 'var(--color-text-primary)', fontWeight: 500 }}>静音模式</span>
          <IOSSwitch
            checked={formData.isMuted}
            onChange={(val) => updateFormField('isMuted', val)}
          />
        </div>
      </div>
    </div>
  );

  return (
    <div style={{ minHeight: '100vh', background: 'var(--color-background)', paddingBottom: '80px' }}>
      <motion.header
        style={{
          position: 'sticky',
          top: 0,
          zIndex: 40,
          background: 'rgba(255,255,255,0.8)',
          backdropFilter: 'blur(20px)',
          WebkitBackdropFilter: 'blur(20px)',
          borderBottom: '1px solid var(--color-surface-light)',
        }}
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '12px 16px' }}>
          <div style={{ display: 'flex', alignItems: 'center' }}>
            <motion.button
              style={{
                padding: '8px',
                marginLeft: '-8px',
                borderRadius: '50%',
                color: 'var(--color-text-secondary)',
                background: 'transparent',
                border: 'none',
                cursor: 'pointer',
              }}
              onClick={() => navigate(-1)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>

            <h1 style={{ marginLeft: '12px', fontSize: '18px', fontWeight: 600, color: 'var(--color-text-primary)' }}>
              我的角色
            </h1>
          </div>

          <motion.button
            style={{
              padding: '8px',
              borderRadius: '50%',
              color: 'var(--color-primary)',
              background: 'transparent',
              border: 'none',
              cursor: 'pointer',
            }}
            onClick={openCreateModal}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Plus className="w-6 h-6" />
          </motion.button>
        </div>
      </motion.header>

      <div style={{ padding: '16px' }}>
        <AnimatePresence>
          {error && (
            <motion.div
              style={{
                padding: '12px',
                background: 'var(--color-error)',
                color: 'var(--color-text-inverse)',
                borderRadius: '12px',
                fontSize: '14px',
                marginBottom: '16px',
                opacity: 0.9,
              }}
              initial={{ opacity: 0, y: -10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -10 }}
            >
              {error}
            </motion.div>
          )}
        </AnimatePresence>

        {characters.length === 0 ? (
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
          >
            <IOSCard variant="filled" padding="lg" rounded="xl">
              <div style={{ textAlign: 'center', padding: '48px 0' }}>
                <div style={{
                  width: '80px',
                  height: '80px',
                  background: 'var(--color-surface-light)',
                  borderRadius: '50%',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  margin: '0 auto 16px',
                }}>
                  <MessageCircle className="w-10 h-10" style={{ color: 'var(--color-text-tertiary)' }} />
                </div>
                <h2 style={{ fontSize: '20px', fontWeight: 600, color: 'var(--color-text-primary)', marginBottom: '8px' }}>
                  还没有创建角色
                </h2>
                <p style={{ color: 'var(--color-text-tertiary)', marginBottom: '24px' }}>
                  创建一个AI伴侣，开始你的聊天之旅
                </p>
                <IOSButton
                  variant="primary"
                  size="lg"
                  onClick={openCreateModal}
                  icon={<Plus className="w-5 h-5" />}
                >
                  创建第一个角色
                </IOSButton>
              </div>
            </IOSCard>
          </motion.div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            {characters.map((character, index) => (
              <motion.div
                key={character.id}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.1 }}
              >
                <IOSCard variant="elevated" padding="lg" rounded="xl">
                  <div style={{ display: 'flex', alignItems: 'flex-start' }}>
                    <motion.div
                      style={{
                        width: '56px',
                        height: '56px',
                        borderRadius: '50%',
                        background: 'linear-gradient(135deg, var(--color-primary), var(--color-secondary))',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        flexShrink: 0,
                      }}
                      whileHover={{ scale: 1.05 }}
                    >
                      <span style={{ color: 'var(--color-text-inverse)', fontSize: '22px', fontWeight: 700 }}>
                        {character.name.charAt(0)}
                      </span>
                    </motion.div>

                    <div style={{ marginLeft: '14px', flex: 1, minWidth: 0 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        <h3 style={{ fontSize: '17px', fontWeight: 600, color: 'var(--color-text-primary)', margin: 0 }}>
                          {character.name}
                        </h3>
                        {character.isActive && (
                          <motion.span
                            style={{
                              padding: '2px 8px',
                              borderRadius: '9999px',
                              fontSize: '11px',
                              fontWeight: 500,
                              background: 'var(--color-success)',
                              color: 'var(--color-text-inverse)',
                            }}
                            initial={{ scale: 0 }}
                            animate={{ scale: 1 }}
                            transition={{ type: 'spring', stiffness: 500, damping: 25 }}
                          >
                            活跃
                          </motion.span>
                        )}
                      </div>

                      <p style={{
                        fontSize: '14px',
                        color: 'var(--color-text-tertiary)',
                        marginTop: '4px',
                        overflow: 'hidden',
                        textOverflow: 'ellipsis',
                        whiteSpace: 'nowrap',
                      }}>
                        {character.personality || '暂无性格描述'}
                      </p>

                      <div style={{ display: 'flex', alignItems: 'center', gap: '16px', marginTop: '8px' }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
                          <Heart className="w-3.5 h-3.5" style={{ color: getAffinityColor(character.affinity) }} />
                          <span style={{ fontSize: '12px', color: 'var(--color-text-tertiary)' }}>
                            好感度 {character.affinity}
                          </span>
                        </div>

                        <div style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
                          <Smile className="w-3.5 h-3.5" style={{ color: 'var(--color-primary)' }} />
                          <span style={{ fontSize: '12px', color: 'var(--color-text-tertiary)' }}>
                            {getMoodEmoji(character.lastMoodEmotion)} {character.moodScore} {character.lastMoodEmotion}
                          </span>
                        </div>
                      </div>
                    </div>

                    <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', marginLeft: '8px' }}>
                      <motion.button
                        style={{
                          padding: '8px',
                          borderRadius: '50%',
                          color: 'var(--color-primary)',
                          background: 'transparent',
                          border: 'none',
                          cursor: 'pointer',
                        }}
                        onClick={() => navigate(`/chat/${character.id}`)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        <MessageCircle className="w-5 h-5" />
                      </motion.button>

                      <motion.button
                        style={{
                          padding: '8px',
                          borderRadius: '50%',
                          color: 'var(--color-text-tertiary)',
                          background: 'transparent',
                          border: 'none',
                          cursor: 'pointer',
                        }}
                        onClick={() => openEditModal(character)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Edit className="w-5 h-5" />
                      </motion.button>

                      <motion.button
                        style={{
                          padding: '8px',
                          borderRadius: '50%',
                          color: 'var(--color-error)',
                          background: 'transparent',
                          border: 'none',
                          cursor: 'pointer',
                        }}
                        onClick={() => openDeleteModal(character)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Trash className="w-5 h-5" />
                      </motion.button>
                    </div>
                  </div>
                </IOSCard>
              </motion.div>
            ))}
          </div>
        )}
      </div>

      <IOSModal
        isOpen={showCreateModal}
        onClose={() => setShowCreateModal(false)}
        title="创建新角色"
        size="lg"
      >
        <div style={{ maxHeight: '60vh', overflowY: 'auto', paddingRight: '4px' }}>
          {renderFormFields()}
        </div>
        <div style={{ display: 'flex', gap: '12px', paddingTop: '16px' }}>
          <IOSButton
            variant="outline"
            size="lg"
            fullWidth
            onClick={() => setShowCreateModal(false)}
          >
            取消
          </IOSButton>
          <IOSButton
            variant="primary"
            size="lg"
            fullWidth
            onClick={handleCreate}
            loading={isLoading}
          >
            创建
          </IOSButton>
        </div>
      </IOSModal>

      <IOSModal
        isOpen={showEditModal}
        onClose={() => setShowEditModal(false)}
        title="编辑角色"
        size="lg"
      >
        <div style={{ maxHeight: '60vh', overflowY: 'auto', paddingRight: '4px' }}>
          {renderFormFields()}
        </div>
        <div style={{ display: 'flex', gap: '12px', paddingTop: '16px' }}>
          <IOSButton
            variant="outline"
            size="lg"
            fullWidth
            onClick={() => setShowEditModal(false)}
          >
            取消
          </IOSButton>
          <IOSButton
            variant="primary"
            size="lg"
            fullWidth
            onClick={handleEdit}
            loading={isLoading}
          >
            保存
          </IOSButton>
        </div>
      </IOSModal>

      <IOSModal
        isOpen={showDeleteModal}
        onClose={() => setShowDeleteModal(false)}
        title="确认删除"
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
          <p style={{ color: 'var(--color-text-secondary)', fontSize: '15px' }}>
            确定要删除角色 "{selectedCharacter?.name}" 吗？此操作不可撤销。
          </p>

          <div style={{ display: 'flex', gap: '12px', paddingTop: '8px' }}>
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowDeleteModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="danger"
              size="lg"
              fullWidth
              onClick={handleDelete}
              loading={isLoading}
            >
              删除
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default CharactersPage;
