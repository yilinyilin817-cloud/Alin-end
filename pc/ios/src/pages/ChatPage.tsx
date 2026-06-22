import React, { useState, useRef, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useParams, useNavigate } from 'react-router-dom';
import { Send, Image, Smile, ArrowLeft, MoreVertical } from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSInput from '../components/ui/IOSInput';
import IOSLoading from '../components/ui/IOSLoading';
import { useChatStore } from '../stores/chatStore';
import { useUserStore } from '../stores/userStore';
import { Message } from '../types';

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
    fetchMessages,
    sendMessage,
    setCharacter,
  } = useChatStore();
  const { user } = useUserStore();
  
  const [inputText, setInputText] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);
  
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
  
  const handleSend = async () => {
    if (!inputText.trim() || !currentCharacter) return;
    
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
  
  const renderMessage = (message: Message, index: number) => {
    const isUser = message.isUser;
    
    return (
      <motion.div
        key={message.id}
        className={`flex ${isUser ? 'justify-end' : 'justify-start'} mb-4`}
        initial={{ opacity: 0, y: 10, scale: 0.95 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ delay: index * 0.05 }}
      >
        {!isUser && (
          <div className="w-8 h-8 bg-gradient-to-br from-pink-400 to-red-500 rounded-full flex items-center justify-center mr-2 flex-shrink-0">
            <span className="text-white text-sm font-bold">
              {currentCharacter?.name.charAt(0) || 'A'}
            </span>
          </div>
        )}
        
        <div
          className={`max-w-[70%] px-4 py-3 rounded-2xl ${
            isUser
              ? 'bg-blue-500 text-white rounded-br-md'
              : 'bg-white text-gray-900 rounded-bl-md shadow-sm'
          }`}
        >
          <p className="text-sm whitespace-pre-wrap">{message.content}</p>
          <p
            className={`text-xs mt-1 ${
              isUser ? 'text-blue-100' : 'text-gray-400'
            }`}
          >
            {new Date(message.timestamp).toLocaleTimeString([], {
              hour: '2-digit',
              minute: '2-digit',
            })}
          </p>
        </div>
        
        {isUser && (
          <div className="w-8 h-8 bg-gradient-to-br from-blue-400 to-purple-500 rounded-full flex items-center justify-center ml-2 flex-shrink-0">
            <span className="text-white text-sm font-bold">
              {user?.nickname.charAt(0) || 'U'}
            </span>
          </div>
        )}
      </motion.div>
    );
  };
  
  if (isLoading && messages.length === 0) {
    return <IOSLoading fullScreen text="加载聊天记录..." />;
  }
  
  return (
    <div className="min-h-screen bg-gray-50 flex flex-col">
      {/* 顶部导航栏 */}
      <motion.header
        className="sticky top-0 z-40 bg-white/80 backdrop-blur-lg border-b border-gray-100"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center justify-between px-4 py-3">
          <div className="flex items-center">
            <motion.button
              className="p-2 -ml-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100"
              onClick={() => navigate(-1)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>
            
            <div className="ml-3">
              <h1 className="text-lg font-semibold text-gray-900">
                {currentCharacter?.name || '选择聊天对象'}
              </h1>
              {currentCharacter && (
                <p className="text-sm text-gray-500">
                  好感度 {currentCharacter.affinity}
                </p>
              )}
            </div>
          </div>
          
          <motion.button
            className="p-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100"
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <MoreVertical className="w-6 h-6" />
          </motion.button>
        </div>
      </motion.header>
      
      {/* 聊天列表 */}
      <div className="flex-1 overflow-y-auto p-4 space-y-4">
        {!currentCharacter ? (
          <div className="flex flex-col items-center justify-center h-full">
            <div className="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center mb-4">
              <Smile className="w-10 h-10 text-gray-400" />
            </div>
            <h2 className="text-xl font-semibold text-gray-900 mb-2">
              选择聊天对象
            </h2>
            <p className="text-gray-500 text-center mb-6">
              从左侧列表选择一个角色开始聊天
            </p>
            <div className="grid grid-cols-2 gap-4 w-full max-w-sm">
              {characters.slice(0, 4).map((character) => (
                <motion.button
                  key={character.id}
                  className="p-4 bg-white rounded-xl shadow-sm hover:shadow-md transition-shadow"
                  onClick={() => navigate(`/chat/${character.id}`)}
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.98 }}
                >
                  <div className="w-12 h-12 bg-gradient-to-br from-pink-400 to-red-500 rounded-full flex items-center justify-center mx-auto mb-3">
                    <span className="text-white text-lg font-bold">
                      {character.name.charAt(0)}
                    </span>
                  </div>
                  <p className="text-sm font-medium text-gray-900 text-center">
                    {character.name}
                  </p>
                </motion.button>
              ))}
            </div>
          </div>
        ) : (
          <>
            {messages.map((message, index) => renderMessage(message, index))}
            
            {isStreaming && streamingText && (
              <motion.div
                className="flex justify-start mb-4"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
              >
                <div className="w-8 h-8 bg-gradient-to-br from-pink-400 to-red-500 rounded-full flex items-center justify-center mr-2 flex-shrink-0">
                  <span className="text-white text-sm font-bold">
                    {currentCharacter.name.charAt(0)}
                  </span>
                </div>
                <div className="max-w-[70%] px-4 py-3 rounded-2xl bg-white text-gray-900 rounded-bl-md shadow-sm">
                  <p className="text-sm whitespace-pre-wrap">{streamingText}</p>
                  <motion.div
                    className="w-2 h-2 bg-gray-400 rounded-full mt-2"
                    animate={{ opacity: [1, 0, 1] }}
                    transition={{ duration: 1.5, repeat: Infinity }}
                  />
                </div>
              </motion.div>
            )}
            
            <div ref={messagesEndRef} />
          </>
        )}
      </div>
      
      {/* 输入区域 */}
      {currentCharacter && (
        <motion.div
          className="sticky bottom-0 bg-white/80 backdrop-blur-lg border-t border-gray-100 p-4"
          initial={{ y: 20, opacity: 0 }}
          animate={{ y: 0, opacity: 1 }}
        >
          <div className="flex items-center space-x-3">
            <motion.button
              className="p-2 rounded-full text-gray-400 hover:text-gray-600 hover:bg-gray-100"
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <Image className="w-6 h-6" />
            </motion.button>
            
            <div className="flex-1">
              <IOSInput
                type="text"
                placeholder="输入消息..."
                value={inputText}
                onChange={(e) => setInputText(e.target.value)}
                onKeyPress={handleKeyPress}
                fullWidth
                size="md"
              />
            </div>
            
            <motion.button
              className={`p-3 rounded-full ${
                inputText.trim()
                  ? 'bg-blue-500 text-white'
                  : 'bg-gray-100 text-gray-400'
              }`}
              onClick={handleSend}
              disabled={!inputText.trim() || isStreaming}
              whileHover={{ scale: inputText.trim() ? 1.05 : 1 }}
              whileTap={{ scale: inputText.trim() ? 0.95 : 1 }}
            >
              <Send className="w-5 h-5" />
            </motion.button>
          </div>
        </motion.div>
      )}
    </div>
  );
};

export default ChatPage;