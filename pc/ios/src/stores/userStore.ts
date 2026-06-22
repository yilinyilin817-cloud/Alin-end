import { create } from 'zustand';
import { User, VipStatus, Task, Achievement, CheckinStatus, PointsInfo } from '../types';

interface UserState {
  user: User | null;
  vipStatus: VipStatus | null;
  tasks: Task[];
  achievements: Achievement[];
  checkinStatus: CheckinStatus | null;
  pointsInfo: PointsInfo | null;
  isLoading: boolean;
  error: string | null;
  
  setUser: (user: User | null) => void;
  setVipStatus: (status: VipStatus | null) => void;
  setTasks: (tasks: Task[]) => void;
  setAchievements: (achievements: Achievement[]) => void;
  setCheckinStatus: (status: CheckinStatus | null) => void;
  setPointsInfo: (info: PointsInfo | null) => void;
  setLoading: (loading: boolean) => void;
  setError: (error: string | null) => void;
  
  fetchUserProfile: () => Promise<void>;
  fetchDailyTasks: () => Promise<void>;
  fetchAchievements: () => Promise<void>;
  checkin: () => Promise<void>;
  claimTaskPoints: (taskId: string) => Promise<void>;
  exchangePoints: (points: number) => Promise<void>;
  redeemCode: (code: string) => Promise<void>;
  sendGift: (characterId: string, giftName: string, price: number, affinity: number) => Promise<void>;
  getRechargeUrl: (callback: (url: string) => void) => void;
  deleteCloudChat: () => Promise<void>;
  uploadChat: () => Promise<void>;
  downloadChat: () => Promise<void>;
  logout: () => void;
}

export const useUserStore = create<UserState>((set, get) => ({
  user: null,
  vipStatus: null,
  tasks: [],
  achievements: [],
  checkinStatus: null,
  pointsInfo: null,
  isLoading: false,
  error: null,
  
  setUser: (user) => set({ user }),
  setVipStatus: (status) => set({ vipStatus: status }),
  setTasks: (tasks) => set({ tasks }),
  setAchievements: (achievements) => set({ achievements }),
  setCheckinStatus: (status) => set({ checkinStatus: status }),
  setPointsInfo: (info) => set({ pointsInfo: info }),
  setLoading: (loading) => set({ isLoading: loading }),
  setError: (error) => set({ error }),
  
  fetchUserProfile: async () => {
    set({ isLoading: true, error: null });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/profile', {
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('获取用户信息失败');
      }
      
      const data = await response.json();
      set({ 
        user: data.user,
        vipStatus: data.vipStatus,
        isLoading: false 
      });
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '获取用户信息失败',
        isLoading: false 
      });
    }
  },
  
  fetchDailyTasks: async () => {
    try {
      const token = localStorage.getItem('token');
      if (!token) return;
      
      const response = await fetch('/api/user/tasks', {
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (response.ok) {
        const data = await response.json();
        set({ tasks: data.tasks });
      }
    } catch (error) {
      console.error('获取任务失败:', error);
    }
  },
  
  fetchAchievements: async () => {
    try {
      const token = localStorage.getItem('token');
      if (!token) return;
      
      const response = await fetch('/api/user/achievements', {
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (response.ok) {
        const data = await response.json();
        set({ achievements: data.achievements });
      }
    } catch (error) {
      console.error('获取成就失败:', error);
    }
  },
  
  checkin: async () => {
    set({ isLoading: true });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/checkin', {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('签到失败');
      }
      
      const data = await response.json();
      set({ 
        checkinStatus: {
          checkedToday: true,
          streak: data.streak,
          lastCheckin: new Date().toISOString(),
        },
        isLoading: false 
      });
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '签到失败',
        isLoading: false 
      });
    }
  },
  
  claimTaskPoints: async (taskId: string) => {
    try {
      const token = localStorage.getItem('token');
      if (!token) return;
      
      const response = await fetch(`/api/user/tasks/${taskId}/claim`, {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (response.ok) {
        const data = await response.json();
        set((state) => ({
          tasks: state.tasks.map((task) =>
            task.taskId === taskId ? { ...task, isClaimed: true } : task
          ),
          pointsInfo: state.pointsInfo ? {
            ...state.pointsInfo,
            totalPoints: state.pointsInfo.totalPoints + data.points,
          } : null,
        }));
      }
    } catch (error) {
      console.error('领取任务奖励失败:', error);
    }
  },
  
  exchangePoints: async (points: number) => {
    set({ isLoading: true });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/exchange', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`,
        },
        body: JSON.stringify({ points }),
      });
      
      if (!response.ok) {
        throw new Error('兑换失败');
      }
      
      const data = await response.json();
      set((state) => ({
        user: state.user ? {
          ...state.user,
          points: state.user.points - points,
          exp: state.user.exp + data.exp,
        } : null,
        isLoading: false,
      }));
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '兑换失败',
        isLoading: false 
      });
    }
  },
  
  redeemCode: async (code: string) => {
    set({ isLoading: true });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/redeem', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`,
        },
        body: JSON.stringify({ code }),
      });
      
      if (!response.ok) {
        throw new Error('兑换码无效');
      }
      
      const data = await response.json();
      set((state) => ({
        user: state.user ? {
          ...state.user,
          vipLevel: data.vipLevel || state.user.vipLevel,
          vipName: data.vipName || state.user.vipName,
          vipExpiry: data.vipExpiry || state.user.vipExpiry,
          points: state.user.points + (data.points || 0),
        } : null,
        isLoading: false,
      }));
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '兑换码无效',
        isLoading: false 
      });
    }
  },
  
  sendGift: async (characterId: string, giftName: string, price: number, affinity: number) => {
    set({ isLoading: true });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/gift', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`,
        },
        body: JSON.stringify({ characterId, giftName, price, affinity }),
      });
      
      if (!response.ok) {
        throw new Error('赠送礼物失败');
      }
      
      set({ isLoading: false });
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '赠送礼物失败',
        isLoading: false 
      });
    }
  },
  
  getRechargeUrl: (callback: (url: string) => void) => {
    callback('https://example.com/recharge');
  },
  
  deleteCloudChat: async () => {
    set({ isLoading: true });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/cloud-chat', {
        method: 'DELETE',
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('删除云端记录失败');
      }
      
      set({ isLoading: false });
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '删除云端记录失败',
        isLoading: false 
      });
    }
  },
  
  uploadChat: async () => {
    set({ isLoading: true });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/cloud-chat/upload', {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('备份聊天记录失败');
      }
      
      set({ isLoading: false });
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '备份聊天记录失败',
        isLoading: false 
      });
    }
  },
  
  downloadChat: async () => {
    set({ isLoading: true });
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('未登录');
      }
      
      const response = await fetch('/api/user/cloud-chat/download', {
        headers: {
          'Authorization': `Bearer ${token}`,
        },
      });
      
      if (!response.ok) {
        throw new Error('拉取聊天记录失败');
      }
      
      set({ isLoading: false });
    } catch (error) {
      set({ 
        error: error instanceof Error ? error.message : '拉取聊天记录失败',
        isLoading: false 
      });
    }
  },
  
  logout: () => {
    localStorage.removeItem('token');
    set({
      user: null,
      vipStatus: null,
      tasks: [],
      achievements: [],
      checkinStatus: null,
      pointsInfo: null,
      isLoading: false,
      error: null,
    });
  },
}));