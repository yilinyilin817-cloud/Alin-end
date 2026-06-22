import { create } from 'zustand';
import { Message, Character } from '../types';

interface ChatState {
  messages: Message[];
  currentCharacter: Character | null;
  characters: Character[];
  isLoading: boolean;
  isStreaming: boolean;
  streamingText: string;
  error: string | null;
  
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
  exportChat: () => void;
  clearExportedText: () => void;
  setCharacter: (characterId: string) => Promise<void>;
  createCharacter: (name: string, personality: string) => Promise<void>;
  updateCharacter: (character: Character) => Promise<void>;
  deleteCharacter: (characterId: string) => Promise<void>;
}

export const useChatStore = create<ChatState>((set, get) => ({
  messages: [],
  currentCharacter: null,
  characters: [],
  isLoading: false,
  isStreaming: false,
  streamingText: '',
  error: null,
  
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
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/characters', {
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('获取角色列表失败');
      }
      
      const data = await response.json();
      set({ 
        characters: data.characters,
        isLoading: false 
      });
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
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch(`/api/chat/${characterId}/messages`, {
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('获取消息历史失败');
      }
      
      const data = await response.json();
      set({ 
        messages: data.messages,
        isLoading: false 
      });
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '获取消息历史失败',
        isLoading: false 
      });
    }
  },
  
  sendMessage: async (characterId: string, content: string, type: 'text' | 'image' | 'voice' = 'text') => {
    const userMessage: Message = {
      id: Date.now().toString(),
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
    
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch(`/api/chat/${characterId}/send`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`,
        },
        body: JSON.stringify({ content, type }),
      });
      
      if (!response.ok) {
        throw new Error('发送消息失败');
      }
      
      const data = await response.json();
      
      const aiMessage: Message = {
        id: data.aiResponse.id,
        characterId,
        content: data.aiResponse.content,
        type: 'text',
        isUser: false,
        timestamp: Date.now(),
      };
      
      set((state) => ({ 
        messages: [...state.messages, aiMessage],
        isStreaming: false,
        streamingText: '',
      }));
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '发送消息失败',
        isStreaming: false,
        streamingText: '',
      });
    }
  },
  
  sendImage: async (characterId: string, imageUrl: string) => {
    await get().sendMessage(characterId, imageUrl, 'image');
  },
  
  exportChat: () => {
    const { messages, currentCharacter } = get();
    if (!currentCharacter) return;
    
    const exportedText = messages
      .map((msg) => {
        const sender = msg.isUser ? '我' : currentCharacter.name;
        const time = new Date(msg.timestamp).toLocaleString();
        return `[${time}] ${sender}: ${msg.content}`;
      })
      .join('\n');
    
    console.log('导出聊天记录:', exportedText);
  },
  
  clearExportedText: () => {
    set({ streamingText: '' });
  },
  
  setCharacter: async (characterId: string) => {
    const { characters } = get();
    const character = characters.find((c) => c.id === characterId);
    if (character) {
      set({ currentCharacter: character });
      await get().fetchMessages(characterId);
    }
  },
  
  createCharacter: async (name: string, personality: string) => {
    set({ isLoading: true, error: null });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/characters', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`,
        },
        body: JSON.stringify({ name, personality }),
      });
      
      if (!response.ok) {
        throw new Error('创建角色失败');
      }
      
      const data = await response.json();
      set((state) => ({ 
        characters: [...state.characters, data.character],
        isLoading: false 
      }));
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
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch(`/api/characters/${character.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`,
        },
        body: JSON.stringify(character),
      });
      
      if (!response.ok) {
        throw new Error('更新角色失败');
      }
      
      set((state) => ({ 
        characters: state.characters.map((c) => 
          c.id === character.id ? character : c
        ),
        currentCharacter: state.currentCharacter?.id === character.id ? character : state.currentCharacter,
        isLoading: false 
      }));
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
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch(`/api/characters/${characterId}`, {
        method: 'DELETE',
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('删除角色失败');
      }
      
      set((state) => ({ 
        characters: state.characters.filter((c) => c.id !== characterId),
        currentCharacter: state.currentCharacter?.id === characterId ? null : state.currentCharacter,
        isLoading: false 
      }));
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '删除角色失败',
        isLoading: false 
      });
    }
  },
}));