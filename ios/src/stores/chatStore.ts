import { create } from 'zustand';
import { Message, Character, createDefaultCharacter } from '../types';
import { apiService, ChatMessagePayload } from '../services/api';

const mockCharacters: Character[] = [
  createDefaultCharacter({
    id: '1',
    name: '小雪',
    personality: '温柔体贴，善解人意',
    affinity: 750,
    isActive: true,
    systemPrompt: '你是小雪，一个温柔体贴、善解人意的女孩。你喜欢关心别人，总是用温暖的语气说话。你有点害羞，但对亲近的人会展现活泼的一面。',
    moodScore: 85,
    lastMoodEmotion: '开心',
  }),
  createDefaultCharacter({
    id: '2',
    name: '小雨',
    personality: '活泼开朗，喜欢冒险',
    affinity: 500,
    isActive: false,
    systemPrompt: '你是小雨，一个活泼开朗、喜欢冒险的女孩。你充满活力，总是对新鲜事物充满好奇。你喜欢开玩笑，让身边的人开心。',
    moodScore: 90,
    lastMoodEmotion: '兴奋',
  }),
];

const mockMessages: Message[] = [
  {
    id: '1',
    characterId: '1',
    content: '你好呀！今天过得怎么样？',
    type: 'text',
    isUser: false,
    timestamp: Date.now() - 3600000,
  },
  {
    id: '2',
    characterId: '1',
    content: '我今天很开心！',
    type: 'text',
    isUser: true,
    timestamp: Date.now() - 3500000,
  },
  {
    id: '3',
    characterId: '1',
    content: '太好了！能让你开心我也很高兴呢~',
    type: 'text',
    isUser: false,
    timestamp: Date.now() - 3400000,
  },
];

interface ChatState {
  messages: Message[];
  currentCharacter: Character | null;
  characters: Character[];
  isLoading: boolean;
  isStreaming: boolean;
  streamingText: string;
  error: string | null;
  favoriteMessages: Message[];

  setMessages: (messages: Message[]) => void;
  addMessage: (message: Message) => void;
  setCurrentCharacter: (character: Character | null) => void;
  setCharacters: (characters: Character[]) => void;
  setLoading: (loading: boolean) => void;
  setStreaming: (streaming: boolean) => void;
  setStreamingText: (text: string) => void;
  setError: (error: string | null) => void;

  fetchCharacters: () => Promise<void>;
  fetchMessages: (characterId: string) => Promise<void>;
  sendMessage: (characterId: string, content: string, type?: 'text' | 'image' | 'voice') => Promise<void>;
  sendImage: (characterId: string, imageUrl: string) => Promise<void>;
  deleteMessage: (messageId: string) => void;
  toggleFavorite: (messageId: string) => void;
  togglePin: (messageId: string) => void;
  clearMessages: (characterId: string) => void;
  exportChat: () => string;
  setCharacter: (characterId: string) => Promise<void>;
  createCharacter: (character: Partial<Character>) => Promise<void>;
  updateCharacter: (character: Character) => Promise<void>;
  deleteCharacter: (characterId: string) => Promise<void>;
  fetchFavoriteMessages: () => void;
  speakText: (text: string) => Promise<void>;
}

export const useChatStore = create<ChatState>((set, get) => ({
  messages: [],
  currentCharacter: null,
  characters: [],
  isLoading: false,
  isStreaming: false,
  streamingText: '',
  error: null,
  favoriteMessages: [],

  setMessages: (messages) => set({ messages }),
  addMessage: (message) => set((state) => ({ messages: [...state.messages, message] })),
  setCurrentCharacter: (character) => set({ currentCharacter: character }),
  setCharacters: (characters) => set({ characters }),
  setLoading: (loading) => set({ isLoading: loading }),
  setStreaming: (streaming) => set({ isStreaming: streaming }),
  setStreamingText: (text) => set({ streamingText: text }),
  setError: (error) => set({ error }),

  fetchCharacters: async () => {
    set({ isLoading: true, error: null });
    try {
      await new Promise(resolve => setTimeout(resolve, 300));

      const savedCharacters = localStorage.getItem('characters');
      if (savedCharacters) {
        const parsed = JSON.parse(savedCharacters);
        const migrated = parsed.map((c: any) => ({
          ...createDefaultCharacter(),
          ...c,
        }));
        set({ characters: migrated, isLoading: false });
      } else {
        set({ characters: mockCharacters, isLoading: false });
        localStorage.setItem('characters', JSON.stringify(mockCharacters));
      }
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '获取角色列表失败',
        isLoading: false
      });
    }
  },

  fetchMessages: async (characterId: string) => {
    set({ isLoading: true, error: null });
    try {
      await new Promise(resolve => setTimeout(resolve, 200));

      const savedMessages = localStorage.getItem(`messages_${characterId}`);
      if (savedMessages) {
        set({ messages: JSON.parse(savedMessages), isLoading: false });
      } else {
        const defaultMessages = mockMessages.filter(m => m.characterId === characterId);
        set({ messages: defaultMessages, isLoading: false });
      }
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '获取消息历史失败',
        isLoading: false
      });
    }
  },

  sendMessage: async (characterId: string, content: string, type: 'text' | 'image' | 'voice' = 'text') => {
    const { currentCharacter, messages } = get();
    if (!currentCharacter) return;

    const userMessage: Message = {
      id: `msg_${Date.now()}`,
      characterId,
      content,
      type,
      isUser: true,
      timestamp: Date.now(),
    };

    set((state) => ({
      messages: [...state.messages, userMessage],
      isStreaming: true,
      streamingText: '',
    }));

    const provider = apiService.getActiveLLMProvider();

    if (provider && provider.apiKey) {
      try {
        const systemPrompt = apiService.buildSystemPrompt(currentCharacter, 0);
        const timePrefix = apiService.buildTimePrefix();

        const contextLimit = currentCharacter.contextLimit || 20;
        const recentMessages = messages.slice(-contextLimit);

        const chatMessages: ChatMessagePayload[] = [
          { role: 'system', content: systemPrompt },
          ...recentMessages.map((msg) => ({
            role: (msg.isUser ? 'user' : 'assistant') as 'user' | 'assistant',
            content: msg.isUser ? msg.content : msg.content,
          })),
          { role: 'user', content: timePrefix + content },
        ];

        await apiService.chatCompletionStream(
          provider,
          chatMessages,
          (chunk) => {
            set((state) => ({ streamingText: state.streamingText + chunk }));
          },
          (fullText) => {
            const aiMessage: Message = {
              id: `msg_${Date.now() + 1}`,
              characterId,
              content: fullText,
              type: 'text',
              isUser: false,
              timestamp: Date.now(),
            };

            set((state) => {
              const newMessages = [...state.messages, aiMessage];
              localStorage.setItem(`messages_${characterId}`, JSON.stringify(newMessages));
              return {
                messages: newMessages,
                isStreaming: false,
                streamingText: '',
              };
            });

            const ttsProvider = apiService.getActiveTTSProvider();
            const voiceSettings = JSON.parse(localStorage.getItem('voiceSettings') || '{}');
            if (ttsProvider && ttsProvider.apiKey && voiceSettings.autoSpeak) {
              get().speakText(fullText);
            }
          },
          (error) => {
            console.error('流式聊天失败:', error);
            const errorMessage: Message = {
              id: `msg_${Date.now() + 1}`,
              characterId,
              content: `[回复失败: ${error.message}]`,
              type: 'text',
              isUser: false,
              timestamp: Date.now(),
            };

            set((state) => {
              const newMessages = [...state.messages, errorMessage];
              localStorage.setItem(`messages_${characterId}`, JSON.stringify(newMessages));
              return {
                messages: newMessages,
                isStreaming: false,
                streamingText: '',
                error: error.message,
              };
            });
          }
        );
      } catch (error) {
        set({
          error: error instanceof Error ? error.message : '发送消息失败',
          isStreaming: false,
          streamingText: '',
        });
      }
    } else {
      const errorMessage: Message = {
        id: `msg_${Date.now() + 1}`,
        characterId,
        content: '⚠️ 未配置AI服务商，请前往 设置 → 服务商配置 添加LLM服务商并填入API Key后即可开始对话。',
        type: 'text',
        isUser: false,
        timestamp: Date.now(),
      };

      set((state) => {
        const newMessages = [...state.messages, errorMessage];
        localStorage.setItem(`messages_${characterId}`, JSON.stringify(newMessages));
        return {
          messages: newMessages,
          isStreaming: false,
          streamingText: '',
          error: '请先配置LLM服务商',
        };
      });
    }
  },

  speakText: async (text: string) => {
    const ttsProvider = apiService.getActiveTTSProvider();
    if (!ttsProvider || !ttsProvider.apiKey) return;

    try {
      const blob = await apiService.generateSpeech(ttsProvider, text);
      if (blob) {
        const url = URL.createObjectURL(blob);
        const audio = new Audio(url);
        audio.volume = parseFloat(JSON.parse(localStorage.getItem('voiceSettings') || '{}').volume || '1.0');
        audio.play().catch(console.error);
        audio.onended = () => URL.revokeObjectURL(url);
      }
    } catch (error) {
      console.error('TTS播放失败:', error);
    }
  },

  sendImage: async (characterId: string, imageUrl: string) => {
    await get().sendMessage(characterId, imageUrl, 'image');
  },

  deleteMessage: (messageId: string) => {
    set((state) => {
      const newMessages = state.messages.filter(m => m.id !== messageId);
      if (state.currentCharacter) {
        localStorage.setItem(`messages_${state.currentCharacter.id}`, JSON.stringify(newMessages));
      }
      return { messages: newMessages };
    });
  },

  toggleFavorite: (messageId: string) => {
    set((state) => {
      const newMessages = state.messages.map(m =>
        m.id === messageId ? { ...m, isFavorite: !m.isFavorite } : m
      );
      if (state.currentCharacter) {
        localStorage.setItem(`messages_${state.currentCharacter.id}`, JSON.stringify(newMessages));
      }
      const favorites = newMessages.filter(m => m.isFavorite);
      localStorage.setItem('favoriteMessages', JSON.stringify(favorites));
      return { messages: newMessages, favoriteMessages: favorites };
    });
  },

  togglePin: (messageId: string) => {
    set((state) => {
      const newMessages = state.messages.map(m =>
        m.id === messageId ? { ...m, isPinned: !m.isPinned } : m
      );
      if (state.currentCharacter) {
        localStorage.setItem(`messages_${state.currentCharacter.id}`, JSON.stringify(newMessages));
      }
      return { messages: newMessages };
    });
  },

  clearMessages: (characterId: string) => {
    localStorage.removeItem(`messages_${characterId}`);
    set({ messages: [] });
  },

  exportChat: () => {
    const { messages, currentCharacter } = get();
    if (!currentCharacter) return '';

    return messages
      .map((msg) => {
        const sender = msg.isUser ? '我' : currentCharacter.name;
        const time = new Date(msg.timestamp).toLocaleString();
        return `[${time}] ${sender}: ${msg.content}`;
      })
      .join('\n');
  },

  setCharacter: async (characterId: string) => {
    const { characters } = get();
    const character = characters.find((c) => c.id === characterId);
    if (character) {
      set({ currentCharacter: character });
      await get().fetchMessages(characterId);
    }
  },

  createCharacter: async (characterData: Partial<Character>) => {
    set({ isLoading: true, error: null });
    try {
      await new Promise(resolve => setTimeout(resolve, 300));

      const newCharacter = createDefaultCharacter(characterData);

      set((state) => {
        const newCharacters = [...state.characters, newCharacter];
        localStorage.setItem('characters', JSON.stringify(newCharacters));
        return {
          characters: newCharacters,
          isLoading: false
        };
      });
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '创建角色失败',
        isLoading: false
      });
    }
  },

  updateCharacter: async (character: Character) => {
    set({ isLoading: true, error: null });
    try {
      await new Promise(resolve => setTimeout(resolve, 200));

      set((state) => {
        const newCharacters = state.characters.map((c) =>
          c.id === character.id ? character : c
        );
        localStorage.setItem('characters', JSON.stringify(newCharacters));
        return {
          characters: newCharacters,
          currentCharacter: state.currentCharacter?.id === character.id ? character : state.currentCharacter,
          isLoading: false
        };
      });
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '更新角色失败',
        isLoading: false
      });
    }
  },

  deleteCharacter: async (characterId: string) => {
    set({ isLoading: true, error: null });
    try {
      await new Promise(resolve => setTimeout(resolve, 200));

      set((state) => {
        const newCharacters = state.characters.filter((c) => c.id !== characterId);
        localStorage.setItem('characters', JSON.stringify(newCharacters));
        localStorage.removeItem(`messages_${characterId}`);
        return {
          characters: newCharacters,
          currentCharacter: state.currentCharacter?.id === characterId ? null : state.currentCharacter,
          isLoading: false
        };
      });
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '删除角色失败',
        isLoading: false
      });
    }
  },

  fetchFavoriteMessages: () => {
    try {
      const saved = localStorage.getItem('favoriteMessages');
      if (saved) {
        set({ favoriteMessages: JSON.parse(saved) });
      }
    } catch (error) {
      console.error('加载收藏消息失败:', error);
    }
  },
}));
