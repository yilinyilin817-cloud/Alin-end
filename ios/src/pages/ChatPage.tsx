import React, { useState, useRef, useEffect, useCallback } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Send,
  Image,
  ArrowLeft,
  MoreVertical,
  Star,
  Trash2,
  Copy,
  Volume2,
  Download,
  Trash,
  Pin,
  Smile,
} from 'lucide-react';
import { useChatStore } from '../stores/chatStore';
import { useUserStore } from '../stores/userStore';
import { apiService } from '../services/api';
import { Message } from '../types';

interface ContextMenuState {
  visible: boolean;
  x: number;
  y: number;
  message: Message | null;
}

const ChatPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const {
    messages,
    currentCharacter,
    characters,
    isLoading,
    isStreaming,
    streamingText,
    fetchCharacters,
    sendMessage,
    setCharacter,
    deleteMessage,
    toggleFavorite,
    togglePin,
    clearMessages,
    exportChat,
  } = useChatStore();
  const { user } = useUserStore();

  const [inputText, setInputText] = useState('');
  const [showMenu, setShowMenu] = useState(false);
  const [contextMenu, setContextMenu] = useState<ContextMenuState>({
    visible: false,
    x: 0,
    y: 0,
    message: null,
  });

  const messagesEndRef = useRef<HTMLDivElement>(null);
  const chatContainerRef = useRef<HTMLDivElement>(null);
  const menuRef = useRef<HTMLDivElement>(null);
  const contextMenuRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    fetchCharacters();
  }, [fetchCharacters]);

  useEffect(() => {
    if (id) {
      setCharacter(id);
    }
  }, [id, setCharacter]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, streamingText]);

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setShowMenu(false);
      }
      if (contextMenuRef.current && !contextMenuRef.current.contains(e.target as Node)) {
        setContextMenu((prev) => ({ ...prev, visible: false }));
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const handleSend = async () => {
    if (!inputText.trim() || !currentCharacter || isStreaming) return;
    const message = inputText.trim();
    setInputText('');
    await sendMessage(currentCharacter.id, message);
  };

  const handleKeyPress = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const handleContextMenu = useCallback(
    (e: React.MouseEvent | React.TouchEvent, message: Message) => {
      e.preventDefault();
      let clientX: number, clientY: number;
      if ('touches' in e) {
        clientX = e.touches[0].clientX;
        clientY = e.touches[0].clientY;
      } else {
        clientX = e.clientX;
        clientY = e.clientY;
      }
      setContextMenu({
        visible: true,
        x: clientX,
        y: clientY,
        message,
      });
    },
    []
  );

  const handleCopy = useCallback(async (content: string) => {
    try {
      await navigator.clipboard.writeText(content);
    } catch {
      const textarea = document.createElement('textarea');
      textarea.value = content;
      document.body.appendChild(textarea);
      textarea.select();
      document.execCommand('copy');
      document.body.removeChild(textarea);
    }
    setContextMenu((prev) => ({ ...prev, visible: false }));
  }, []);

  const handleTTS = useCallback(async (content: string) => {
    const ttsProvider = apiService.getActiveTTSProvider();
    if (!ttsProvider || !ttsProvider.apiKey) return;
    try {
      const blob = await apiService.generateSpeech(ttsProvider, content);
      if (blob) {
        const url = URL.createObjectURL(blob);
        const audio = new Audio(url);
        const voiceSettings = JSON.parse(localStorage.getItem('voiceSettings') || '{}');
        audio.volume = parseFloat(voiceSettings.volume || '1.0');
        audio.play().catch(console.error);
        audio.onended = () => URL.revokeObjectURL(url);
      }
    } catch (error) {
      console.error('TTS播放失败:', error);
    }
    setContextMenu((prev) => ({ ...prev, visible: false }));
  }, []);

  const handleDelete = useCallback(
    (messageId: string) => {
      deleteMessage(messageId);
      setContextMenu((prev) => ({ ...prev, visible: false }));
    },
    [deleteMessage]
  );

  const handleToggleFavorite = useCallback(
    (messageId: string) => {
      toggleFavorite(messageId);
      setContextMenu((prev) => ({ ...prev, visible: false }));
    },
    [toggleFavorite]
  );

  const handleTogglePin = useCallback(
    (messageId: string) => {
      togglePin(messageId);
      setContextMenu((prev) => ({ ...prev, visible: false }));
    },
    [togglePin]
  );

  const handleExportChat = useCallback(() => {
    const text = exportChat();
    if (!text) return;
    const blob = new Blob([text], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `chat_${currentCharacter?.name || 'export'}_${new Date().toISOString().slice(0, 10)}.txt`;
    a.click();
    URL.revokeObjectURL(url);
    setShowMenu(false);
  }, [exportChat, currentCharacter]);

  const handleClearChat = useCallback(() => {
    if (!currentCharacter) return;
    if (window.confirm('确定要清空所有聊天记录吗？此操作不可撤销。')) {
      clearMessages(currentCharacter.id);
    }
    setShowMenu(false);
  }, [clearMessages, currentCharacter]);

  const getMoodEmoji = (moodScore: number): string => {
    if (moodScore >= 90) return '😍';
    if (moodScore >= 70) return '😊';
    if (moodScore >= 50) return '😐';
    if (moodScore >= 30) return '😔';
    return '😢';
  };

  const getMoodLabel = (moodScore: number): string => {
    if (moodScore >= 90) return '非常开心';
    if (moodScore >= 70) return '开心';
    if (moodScore >= 50) return '平静';
    if (moodScore >= 30) return '低落';
    return '难过';
  };

  const pinnedMessages = messages.filter((m) => m.isPinned);
  const normalMessages = messages.filter((m) => !m.isPinned);

  const renderAvatar = (name: string, isUser: boolean) => (
    <div
      className="avatar avatar-sm flex-shrink-0"
      style={{
        background: isUser
          ? 'linear-gradient(135deg, var(--color-secondary) 0%, var(--color-tertiary) 100%)'
          : 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)',
      }}
    >
      <span style={{ color: 'var(--color-text-inverse)', fontSize: '14px', fontWeight: 700 }}>
        {name.charAt(0)}
      </span>
    </div>
  );

  const renderMessageBubble = (message: Message, index: number) => {
    const isUser = message.isUser;
    const isSticker = message.type === 'sticker';
    const isLastMsg = index === normalMessages.length - 1;
    const nextMsg = normalMessages[index + 1];
    const isLastInGroup = isLastMsg || !nextMsg || nextMsg.isUser !== isUser;
    const showTimestamp = currentCharacter?.showTimestamp && (isLastInGroup || isUser);

    return (
      <motion.div
        key={message.id}
        className={`chat-bubble-wrap flex ${isUser ? 'justify-end' : 'justify-start'} mb-3`}
        initial={{ opacity: 0, y: 16, scale: 0.95 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.3, delay: Math.min(index * 0.04, 0.4), ease: [0.25, 0.46, 0.45, 0.94] }}
        onContextMenu={(e) => handleContextMenu(e, message)}
      >
        {!isUser && renderAvatar(currentCharacter?.name || 'A', false)}

        <div className="relative max-w-[75%]">
          {message.isPinned && (
            <div
              className="flex items-center gap-1 mb-1"
              style={{ color: 'var(--color-warning)', fontSize: '11px' }}
            >
              <Pin size={10} />
              <span>置顶</span>
            </div>
          )}

          <div
            className={`px-4 py-3 ${
              isUser ? 'rounded-2xl rounded-br-md' : 'rounded-2xl rounded-bl-md'
            }`}
            style={{
              background: isUser
                ? 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)'
                : 'linear-gradient(135deg, rgba(244, 143, 177, 0.05) 0%, rgba(255, 255, 255, 0.7) 100%)',
              backdropFilter: 'blur(20px)',
              WebkitBackdropFilter: 'blur(20px)',
              border: isUser ? 'none' : '1px solid rgba(255, 255, 255, 0.3)',
              color: isUser ? 'var(--color-text-inverse)' : 'var(--color-text-primary)',
              boxShadow: 'var(--shadow-sm)',
            }}
          >
            {isSticker ? (
              <img
                src={message.content}
                alt="sticker"
                style={{ maxWidth: '120px', maxHeight: '120px', borderRadius: '12px', display: 'block' }}
              />
            ) : (
              <p className="text-sm whitespace-pre-wrap leading-relaxed">{message.content}</p>
            )}

            <div
              className="flex items-center gap-2 mt-1.5"
              style={{ justifyContent: isUser ? 'flex-end' : 'flex-start' }}
            >
              {message.isFavorite && (
                <Star
                  size={12}
                  fill="var(--color-warning)"
                  style={{ color: 'var(--color-warning)' }}
                />
              )}
              {showTimestamp && (
                <span
                  className={`text-xs ${isLastInGroup ? '' : 'chat-timestamp-hover'}`}
                  style={{
                    color: isUser
                      ? 'rgba(255,255,255,0.7)'
                      : 'var(--color-text-tertiary)',
                  }}
                >
                  {new Date(message.timestamp).toLocaleTimeString([], {
                    hour: '2-digit',
                    minute: '2-digit',
                  })}
                </span>
              )}
            </div>
          </div>
        </div>

        {isUser && renderAvatar(user?.nickname || 'U', true)}
      </motion.div>
    );
  };

  const renderStreamingBubble = () => {
    if (!isStreaming || !streamingText) return null;

    return (
      <motion.div
        className="flex justify-start mb-3"
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.25 }}
      >
        {renderAvatar(currentCharacter?.name || 'A', false)}

        <div
          className="max-w-[75%] px-4 py-3 rounded-2xl rounded-bl-md"
          style={{
            background: 'linear-gradient(135deg, rgba(244, 143, 177, 0.05) 0%, rgba(255, 255, 255, 0.7) 100%)',
            backdropFilter: 'blur(20px)',
            WebkitBackdropFilter: 'blur(20px)',
            border: '1px solid rgba(255, 255, 255, 0.3)',
            color: 'var(--color-text-primary)',
            boxShadow: 'var(--shadow-sm)',
          }}
        >
          <p className="text-sm whitespace-pre-wrap leading-relaxed">{streamingText}</p>
          <motion.span
            className="inline-block w-[2px] h-[14px] ml-0.5 align-middle"
            style={{ background: 'var(--color-primary)' }}
            animate={{ opacity: [1, 0] }}
            transition={{ duration: 0.8, repeat: Infinity, repeatType: 'reverse' }}
          />
        </div>
      </motion.div>
    );
  };

  if (isLoading && messages.length === 0) {
    return (
      <div
        className="min-h-screen flex items-center justify-center"
        style={{ background: 'var(--color-background)' }}
      >
        <motion.div
          className="text-center"
          initial={{ opacity: 0, scale: 0.9 }}
          animate={{ opacity: 1, scale: 1 }}
        >
          <motion.div
            className="w-12 h-12 rounded-full mx-auto mb-4"
            style={{ background: 'var(--color-primary)' }}
            animate={{ scale: [1, 1.2, 1] }}
            transition={{ duration: 1.2, repeat: Infinity }}
          />
          <p style={{ color: 'var(--color-text-secondary)', fontSize: '14px' }}>
            加载聊天记录...
          </p>
        </motion.div>
      </div>
    );
  }

  return (
    <>
      <style>{`
        @keyframes inputGlow {
          0%, 100% { box-shadow: 0 0 8px rgba(244, 143, 177, 0.3); }
          50% { box-shadow: 0 0 20px rgba(244, 143, 177, 0.5); }
        }
        @keyframes sendPulse {
          0%, 100% { transform: scale(1); box-shadow: 0 2px 8px rgba(244, 143, 177, 0.3); }
          50% { transform: scale(1.06); box-shadow: 0 4px 16px rgba(244, 143, 177, 0.5); }
        }
        @keyframes emptyFloat {
          0%, 100% { transform: translateY(0); }
          50% { transform: translateY(-12px); }
        }
        @keyframes breathingGlow {
          0%, 100% { box-shadow: 0 0 15px rgba(244, 143, 177, 0.2), 0 0 30px rgba(206, 147, 216, 0.1); }
          50% { box-shadow: 0 0 25px rgba(244, 143, 177, 0.4), 0 0 50px rgba(206, 147, 216, 0.2); }
        }
        @keyframes moodPulse {
          0%, 100% { opacity: 1; }
          50% { opacity: 0.7; }
        }
        .chat-glow-input:focus {
          animation: inputGlow 2s ease-in-out infinite;
        }
        .chat-send-pulse {
          animation: sendPulse 2s ease-in-out infinite;
        }
        .chat-empty-float {
          animation: emptyFloat 4s ease-in-out infinite;
        }
        .chat-breathing-glow {
          animation: breathingGlow 3s ease-in-out infinite;
        }
        .chat-mood-pulse {
          animation: moodPulse 3s ease-in-out infinite;
        }
        .chat-timestamp-hover {
          opacity: 0;
          transition: opacity 0.2s ease;
        }
        .chat-bubble-wrap:hover .chat-timestamp-hover {
          opacity: 1;
        }
      `}</style>
    <div
      className="min-h-screen flex flex-col"
      style={{ background: 'var(--color-background)' }}
    >
      {/* 顶部导航栏 */}
      <motion.header
        className="sticky top-0 z-40"
        style={{
          background: 'linear-gradient(180deg, rgba(255, 255, 255, 0.85) 0%, rgba(255, 255, 255, 0.75) 100%)',
          backdropFilter: 'blur(24px) saturate(180%)',
          WebkitBackdropFilter: 'blur(24px) saturate(180%)',
          borderBottom: '1px solid rgba(0, 0, 0, 0.04)',
        }}
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
        transition={{ duration: 0.3 }}
      >
        <div className="flex items-center justify-between px-4 py-3">
          <div className="flex items-center">
            <motion.button
              className="p-2 -ml-2 rounded-full"
              style={{ color: 'var(--color-text-secondary)' }}
              onClick={() => navigate(-1)}
              whileHover={{ scale: 1.05, backgroundColor: 'var(--color-surface-light)' }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>

            <div className="ml-3">
              <h1
                className="text-lg font-semibold"
                style={{ color: 'var(--color-text-primary)' }}
              >
                {currentCharacter?.name || '选择聊天对象'}
              </h1>
              {currentCharacter && (
                <div className="flex items-center gap-2">
                  <span
                    className="text-xs"
                    style={{ color: 'var(--color-text-tertiary)' }}
                  >
                    好感度 {currentCharacter.affinity}
                  </span>
                  <span
                    className="text-xs"
                    style={{ color: 'var(--color-text-tertiary)' }}
                  >
                    ·
                  </span>
                  <span className="text-xs flex items-center gap-1">
                    <span
                      className="chat-mood-pulse"
                      style={{
                        display: 'inline-block',
                        width: '6px',
                        height: '6px',
                        borderRadius: '50%',
                        background: currentCharacter.moodScore >= 70
                          ? 'var(--color-success)'
                          : currentCharacter.moodScore >= 50
                          ? 'var(--color-warning)'
                          : 'var(--color-error)',
                      }}
                    />
                    <span>{getMoodEmoji(currentCharacter.moodScore)}</span>
                    <span style={{ color: 'var(--color-text-tertiary)' }}>
                      {getMoodLabel(currentCharacter.moodScore)}
                    </span>
                  </span>
                </div>
              )}
            </div>
          </div>

          <div className="relative" ref={menuRef}>
            <motion.button
              className="p-2 rounded-full"
              style={{ color: 'var(--color-text-secondary)' }}
              onClick={() => setShowMenu(!showMenu)}
              whileHover={{ scale: 1.05, backgroundColor: 'var(--color-surface-light)' }}
              whileTap={{ scale: 0.95 }}
            >
              <MoreVertical className="w-6 h-6" />
            </motion.button>

            <AnimatePresence>
              {showMenu && (
                <motion.div
                  className="absolute right-0 top-full mt-1 py-1.5 min-w-[160px] z-50"
                  style={{
                    background: 'rgba(255, 255, 255, 0.78)',
                    backdropFilter: 'blur(40px) saturate(180%)',
                    WebkitBackdropFilter: 'blur(40px) saturate(180%)',
                    borderRadius: '14px',
                    boxShadow: '0 8px 40px rgba(0, 0, 0, 0.12), 0 2px 10px rgba(0, 0, 0, 0.08)',
                    border: '0.5px solid rgba(255, 255, 255, 0.6)',
                    overflow: 'hidden',
                  }}
                  initial={{ opacity: 0, y: -8, scale: 0.9 }}
                  animate={{ opacity: 1, y: 0, scale: 1 }}
                  exit={{ opacity: 0, y: -8, scale: 0.9 }}
                  transition={{ duration: 0.15, ease: [0.25, 0.46, 0.45, 0.94] }}
                >
                  <div className="px-1.5">
                    <button
                      className="w-full flex items-center gap-3 px-3 py-2 text-left rounded-lg"
                      style={{ color: 'var(--color-text-primary)', fontSize: '14px' }}
                      onClick={handleExportChat}
                      onMouseEnter={(e) =>
                        (e.currentTarget.style.background = 'rgba(0, 0, 0, 0.04)')
                      }
                      onMouseLeave={(e) => (e.currentTarget.style.background = 'transparent')}
                    >
                      <Download size={15} style={{ color: 'var(--color-primary)' }} />
                      导出聊天
                    </button>
                  </div>
                  <div
                    style={{
                      height: '0.5px',
                      background: 'rgba(0, 0, 0, 0.08)',
                      margin: '2px 12px',
                    }}
                  />
                  <div className="px-1.5">
                    <button
                      className="w-full flex items-center gap-3 px-3 py-2 text-left rounded-lg"
                      style={{ color: 'var(--color-error)', fontSize: '14px' }}
                      onClick={handleClearChat}
                      onMouseEnter={(e) =>
                        (e.currentTarget.style.background = 'rgba(0, 0, 0, 0.04)')
                      }
                      onMouseLeave={(e) => (e.currentTarget.style.background = 'transparent')}
                    >
                      <Trash size={15} />
                      清空聊天
                    </button>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        </div>
      </motion.header>

      {/* 置顶消息区域 */}
      <AnimatePresence>
        {pinnedMessages.length > 0 && (
          <motion.div
            className="px-4 py-2.5"
            style={{
              background: 'linear-gradient(90deg, rgba(244, 143, 177, 0.06) 0%, rgba(255, 248, 250, 0.9) 30%, rgba(255, 248, 250, 0.9) 100%)',
              borderBottom: '1px solid rgba(0, 0, 0, 0.04)',
              borderLeft: '3px solid var(--color-primary)',
            }}
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.2 }}
          >
            {pinnedMessages.map((msg) => (
              <div
                key={`pinned-${msg.id}`}
                className="flex items-center gap-2 py-1.5"
                style={{ color: 'var(--color-text-secondary)', fontSize: '13px' }}
              >
                <Pin size={12} style={{ color: 'var(--color-primary)' }} />
                <span className="truncate flex-1">
                  {msg.isUser ? '我' : currentCharacter?.name}: {msg.content}
                </span>
              </div>
            ))}
          </motion.div>
        )}
      </AnimatePresence>

      {/* 聊天列表 */}
      <div
        ref={chatContainerRef}
        className="flex-1 overflow-y-auto p-4"
        style={{ scrollBehavior: 'smooth' }}
      >
        {!currentCharacter ? (
          <div className="flex flex-col items-center justify-center h-full">
            <div className="chat-empty-float mb-6">
              <div
                className="w-20 h-20 rounded-full flex items-center justify-center chat-breathing-glow"
                style={{
                  background: 'linear-gradient(135deg, rgba(244, 143, 177, 0.1) 0%, rgba(206, 147, 216, 0.1) 100%)',
                }}
              >
                <Smile size={40} style={{ color: 'var(--color-primary)' }} />
              </div>
            </div>
            <h2
              className="text-xl font-semibold mb-2"
              style={{ color: 'var(--color-text-primary)' }}
            >
              选择聊天对象
            </h2>
            <p
              className="text-center mb-2"
              style={{ color: 'var(--color-text-secondary)', fontSize: '14px' }}
            >
              从左侧列表选择一个角色开始聊天
            </p>
            <p
              className="text-center mb-6"
              style={{ color: 'var(--color-text-tertiary)', fontSize: '13px', fontStyle: 'italic' }}
            >
              "每一次对话，都是一段新的旅程"
            </p>
            <div className="grid grid-cols-2 gap-4 w-full max-w-sm">
              {characters.slice(0, 4).map((character, idx) => (
                <motion.button
                  key={character.id}
                  className="p-4"
                  style={{
                    background: 'var(--color-surface)',
                    borderRadius: 'var(--radius-lg)',
                    boxShadow: 'var(--shadow-sm)',
                  }}
                  onClick={() => navigate(`/chat/${character.id}`)}
                  whileHover={{ scale: 1.02, boxShadow: 'var(--shadow-md)' }}
                  whileTap={{ scale: 0.98 }}
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: idx * 0.05 }}
                >
                  <div
                    className="avatar avatar-lg mx-auto mb-3"
                    style={{
                      background:
                        'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)',
                    }}
                  >
                    <span style={{ color: 'var(--color-text-inverse)', fontSize: '24px', fontWeight: 700 }}>
                      {character.name.charAt(0)}
                    </span>
                  </div>
                  <p
                    className="text-sm font-medium text-center"
                    style={{ color: 'var(--color-text-primary)' }}
                  >
                    {character.name}
                  </p>
                </motion.button>
              ))}
            </div>
          </div>
        ) : normalMessages.length === 0 && !isStreaming ? (
          <motion.div
            className="flex flex-col items-center justify-center h-full"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5 }}
          >
            <div className="chat-empty-float mb-4">
              <div
                className="avatar avatar-xl chat-breathing-glow"
                style={{
                  background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)',
                }}
              >
                <span style={{ color: 'var(--color-text-inverse)', fontSize: '32px', fontWeight: 700 }}>
                  {currentCharacter.name.charAt(0)}
                </span>
              </div>
            </div>
            <h2
              className="text-lg font-semibold mb-1"
              style={{ color: 'var(--color-text-primary)' }}
            >
              {currentCharacter.name}
            </h2>
            <p
              className="text-center mb-6 max-w-xs"
              style={{ color: 'var(--color-text-tertiary)', fontSize: '13px', lineHeight: '1.6' }}
            >
              {currentCharacter.description || '你好呀！很高兴认识你，和我聊聊天吧~'}
            </p>
          </motion.div>
        ) : (
          <>
            {normalMessages.map((message, index) => renderMessageBubble(message, index))}
            {renderStreamingBubble()}
            <div ref={messagesEndRef} />
          </>
        )}
      </div>

      {/* 右键/长按菜单 */}
      <AnimatePresence>
        {contextMenu.visible && contextMenu.message && (
          <motion.div
            ref={contextMenuRef}
            className="fixed z-50 py-1.5 min-w-[160px]"
            style={{
              left: contextMenu.x,
              top: contextMenu.y,
              background: 'rgba(255, 255, 255, 0.78)',
              backdropFilter: 'blur(40px) saturate(180%)',
              WebkitBackdropFilter: 'blur(40px) saturate(180%)',
              borderRadius: '14px',
              boxShadow: '0 8px 40px rgba(0, 0, 0, 0.12), 0 2px 10px rgba(0, 0, 0, 0.08)',
              border: '0.5px solid rgba(255, 255, 255, 0.6)',
              overflow: 'hidden',
            }}
            initial={{ opacity: 0, scale: 0.85, y: -4 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.85, y: -4 }}
            transition={{ duration: 0.15, ease: [0.25, 0.46, 0.45, 0.94] }}
          >
            <div className="px-1.5">
              <button
                className="w-full flex items-center gap-3 px-3 py-2 text-left rounded-lg"
                style={{ color: 'var(--color-text-primary)', fontSize: '14px' }}
                onClick={() => handleCopy(contextMenu.message!.content)}
                onMouseEnter={(e) =>
                  (e.currentTarget.style.background = 'rgba(0, 0, 0, 0.04)')
                }
                onMouseLeave={(e) => (e.currentTarget.style.background = 'transparent')}
              >
                <Copy size={15} style={{ color: 'var(--color-primary)' }} />
                复制
              </button>
              <button
                className="w-full flex items-center gap-3 px-3 py-2 text-left rounded-lg"
                style={{ color: 'var(--color-text-primary)', fontSize: '14px' }}
                onClick={() => handleToggleFavorite(contextMenu.message!.id)}
                onMouseEnter={(e) =>
                  (e.currentTarget.style.background = 'rgba(0, 0, 0, 0.04)')
                }
                onMouseLeave={(e) => (e.currentTarget.style.background = 'transparent')}
              >
                <Star
                  size={15}
                  fill={contextMenu.message.isFavorite ? 'var(--color-warning)' : 'none'}
                  style={{
                    color: contextMenu.message.isFavorite
                      ? 'var(--color-warning)'
                      : 'var(--color-primary)',
                  }}
                />
                {contextMenu.message.isFavorite ? '取消收藏' : '收藏'}
              </button>
              <button
                className="w-full flex items-center gap-3 px-3 py-2 text-left rounded-lg"
                style={{ color: 'var(--color-text-primary)', fontSize: '14px' }}
                onClick={() => handleTogglePin(contextMenu.message!.id)}
                onMouseEnter={(e) =>
                  (e.currentTarget.style.background = 'rgba(0, 0, 0, 0.04)')
                }
                onMouseLeave={(e) => (e.currentTarget.style.background = 'transparent')}
              >
                <Pin size={15} style={{ color: 'var(--color-primary)' }} />
                {contextMenu.message.isPinned ? '取消置顶' : '置顶'}
              </button>
              <button
                className="w-full flex items-center gap-3 px-3 py-2 text-left rounded-lg"
                style={{ color: 'var(--color-text-primary)', fontSize: '14px' }}
                onClick={() => handleTTS(contextMenu.message!.content)}
                onMouseEnter={(e) =>
                  (e.currentTarget.style.background = 'rgba(0, 0, 0, 0.04)')
                }
                onMouseLeave={(e) => (e.currentTarget.style.background = 'transparent')}
              >
                <Volume2 size={15} style={{ color: 'var(--color-primary)' }} />
                朗读
              </button>
            </div>
            <div
              style={{
                height: '0.5px',
                background: 'rgba(0, 0, 0, 0.08)',
                margin: '2px 12px',
              }}
            />
            <div className="px-1.5">
              <button
                className="w-full flex items-center gap-3 px-3 py-2 text-left rounded-lg"
                style={{ color: 'var(--color-error)', fontSize: '14px' }}
                onClick={() => handleDelete(contextMenu.message!.id)}
                onMouseEnter={(e) =>
                  (e.currentTarget.style.background = 'rgba(0, 0, 0, 0.04)')
                }
                onMouseLeave={(e) => (e.currentTarget.style.background = 'transparent')}
              >
                <Trash2 size={15} />
                删除
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* 输入区域 */}
      {currentCharacter && (
        <motion.div
          className="sticky bottom-0 px-4 pt-3 pb-4"
          style={{
            background: 'linear-gradient(180deg, rgba(255, 255, 255, 0.6) 0%, rgba(255, 255, 255, 0.9) 20%)',
            backdropFilter: 'blur(24px) saturate(180%)',
            WebkitBackdropFilter: 'blur(24px) saturate(180%)',
            borderTop: '1px solid rgba(0, 0, 0, 0.04)',
          }}
          initial={{ y: 20, opacity: 0 }}
          animate={{ y: 0, opacity: 1 }}
          transition={{ duration: 0.3 }}
        >
          <div className="flex items-end gap-3">
            <motion.button
              className="p-2 rounded-full flex-shrink-0"
              style={{ color: 'var(--color-text-tertiary)' }}
              whileHover={{
                scale: 1.05,
                color: 'var(--color-text-secondary)',
                backgroundColor: 'var(--color-surface-light)',
              }}
              whileTap={{ scale: 0.95 }}
            >
              <Image className="w-6 h-6" />
            </motion.button>

            <div className="flex-1 relative">
              <input
                type="text"
                className={`w-full px-4 py-2.5 text-sm outline-none chat-glow-input`}
                style={{
                  background: 'rgba(245, 245, 245, 0.8)',
                  border: `2px solid ${inputText.trim() ? 'var(--color-primary)' : 'transparent'}`,
                  borderRadius: 'var(--radius-full)',
                  color: 'var(--color-text-primary)',
                  transition: 'all 0.25s ease',
                  boxShadow: inputText.trim() ? '0 0 12px rgba(244, 143, 177, 0.2)' : 'none',
                }}
                placeholder="输入消息..."
                value={inputText}
                onChange={(e) => setInputText(e.target.value)}
                onKeyDown={handleKeyPress}
                disabled={isStreaming}
              />
              {inputText.length > 0 && (
                <span
                  className="absolute right-3 bottom-1 text-xs select-none"
                  style={{ color: inputText.length > 500 ? 'var(--color-error)' : 'var(--color-text-tertiary)', fontSize: '10px' }}
                >
                  {inputText.length}
                </span>
              )}
            </div>

            <motion.button
              className={`p-3 rounded-full flex-shrink-0 ${inputText.trim() ? 'chat-send-pulse' : ''}`}
              style={{
                background: inputText.trim()
                  ? 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)'
                  : 'var(--color-surface-light)',
                color: inputText.trim()
                  ? 'var(--color-text-inverse)'
                  : 'var(--color-text-tertiary)',
                transition: 'all 0.25s ease',
                boxShadow: inputText.trim()
                  ? '0 2px 8px rgba(244, 143, 177, 0.3)'
                  : 'none',
              }}
              onClick={handleSend}
              disabled={!inputText.trim() || isStreaming}
              whileHover={inputText.trim() ? { scale: 1.08 } : {}}
              whileTap={inputText.trim() ? { scale: 0.92 } : {}}
            >
              <Send className="w-5 h-5" />
            </motion.button>
          </div>
        </motion.div>
      )}
    </div>
    </>
  );
};

export default ChatPage;
