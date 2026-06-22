import { create } from 'zustand';
import { User, VipStatus, Task, Achievement, CheckinStatus, PointsInfo } from '../types';
import { apiService } from '../services/api';

const STORAGE_KEY_USER = 'user_data';
const STORAGE_KEY_VIP = 'vip_status';
const STORAGE_KEY_CHECKIN = 'checkin_status';
const STORAGE_KEY_POINTS = 'points_info';
const STORAGE_KEY_TASKS = 'daily_tasks';

function loadFromStorage<T>(key: string, fallback: T): T {
  try {
    const saved = localStorage.getItem(key);
    if (saved) return JSON.parse(saved);
  } catch {}
  return fallback;
}

function saveToStorage<T>(key: string, data: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(data));
  } catch {}
}

function todayKey(): string {
  return new Date().toISOString().slice(0, 10);
}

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
  deleteCloudChat: () => Promise<boolean>;
  uploadChat: () => Promise<boolean>;
  downloadChat: () => Promise<boolean>;
  uploadMoments: () => Promise<boolean>;
  downloadMoments: () => Promise<boolean>;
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

  setUser: (user) => {
    set({ user });
    if (user) saveToStorage(STORAGE_KEY_USER, user);
  },
  setVipStatus: (status) => {
    set({ vipStatus: status });
    if (status) saveToStorage(STORAGE_KEY_VIP, status);
  },
  setTasks: (tasks) => {
    set({ tasks });
    saveToStorage(STORAGE_KEY_TASKS, tasks);
  },
  setAchievements: (achievements) => set({ achievements }),
  setCheckinStatus: (status) => {
    set({ checkinStatus: status });
    if (status) saveToStorage(STORAGE_KEY_CHECKIN, status);
  },
  setPointsInfo: (info) => {
    set({ pointsInfo: info });
    if (info) saveToStorage(STORAGE_KEY_POINTS, info);
  },
  setLoading: (loading) => set({ isLoading: loading }),
  setError: (error) => set({ error }),

  fetchUserProfile: async () => {
    set({ isLoading: true, error: null });
    try {
      const username = localStorage.getItem('username') || 'test_user';

      const [vipResponse, pointsResponse, checkinResponse] = await Promise.all([
        apiService.getVipStatus(username),
        apiService.getUserPoints(username),
        apiService.getCheckinStatus(username),
      ]);

      const totalPoints = pointsResponse.data?.total_points ?? 0;
      const level = pointsResponse.data?.level ?? 1;
      const exp = pointsResponse.data?.exp ?? 0;

      const today = todayKey();
      let checkedToday = checkinResponse.data?.checked_today ?? false;
      let streak = checkinResponse.data?.streak ?? 0;

      const savedCheckin = loadFromStorage<CheckinStatus | null>(STORAGE_KEY_CHECKIN, null);
      if (savedCheckin && savedCheckin.lastCheckin?.startsWith(today)) {
        checkedToday = true;
        streak = savedCheckin.streak;
      }

      const user: User = {
        id: localStorage.getItem('userId') || '1',
        email: '',
        nickname: username,
        level,
        exp,
        points: totalPoints,
        vipLevel: vipResponse.data?.vip_level || 0,
        vipName: vipResponse.data?.vip_name || '普通用户',
        vipExpiry: vipResponse.data?.expire_time,
      };

      const vipStatus: VipStatus = {
        vipLevel: vipResponse.data?.vip_level || 0,
        vipName: vipResponse.data?.vip_name || '普通用户',
        expireTime: vipResponse.data?.expire_time || '',
      };

      const pointsInfo: PointsInfo = {
        totalPoints,
        todayEarned: 0,
        todaySpent: 0,
      };

      const checkinStatus: CheckinStatus = {
        checkedToday,
        streak,
        lastCheckin: savedCheckin?.lastCheckin,
      };

      saveToStorage(STORAGE_KEY_USER, user);
      saveToStorage(STORAGE_KEY_VIP, vipStatus);
      saveToStorage(STORAGE_KEY_CHECKIN, checkinStatus);
      saveToStorage(STORAGE_KEY_POINTS, pointsInfo);

      set({ user, vipStatus, checkinStatus, pointsInfo, isLoading: false });
    } catch (error) {
      const cachedUser = loadFromStorage<User | null>(STORAGE_KEY_USER, null);
      if (cachedUser) {
        set({
          user: cachedUser,
          vipStatus: loadFromStorage(STORAGE_KEY_VIP, null),
          checkinStatus: loadFromStorage(STORAGE_KEY_CHECKIN, null),
          pointsInfo: loadFromStorage(STORAGE_KEY_POINTS, null),
          isLoading: false,
        });
      } else {
        set({
          error: error instanceof Error ? error.message : '获取用户信息失败',
          isLoading: false,
        });
      }
    }
  },

  fetchDailyTasks: async () => {
    try {
      const username = localStorage.getItem('username') || 'test_user';
      const response = await apiService.getDailyTasks(username);

      if (response.code === 200 && response.data) {
        const tasks: Task[] = response.data.map((t: any) => ({
          taskId: t.task_id,
          title: t.title,
          points: t.points,
          isCompleted: t.is_completed,
          isClaimed: t.is_claimed,
        }));
        get().setTasks(tasks);
      }
    } catch (error) {
      console.error('获取任务失败:', error);
    }
  },

  fetchAchievements: async () => {
    try {
      const username = localStorage.getItem('username') || 'test_user';
      const response = await apiService.getAchievements(username);

      if (response.code === 200 && response.data) {
        const achievementMeta: Record<string, { title: string; desc: string; icon: string }> = {
          first_chat: { title: '初次对话', desc: '发送了第一条消息', icon: '💬' },
          streak_7: { title: '坚持签到', desc: '连续签到7天', icon: '🔥' },
          streak_30: { title: '签到达人', desc: '连续签到30天', icon: '⭐' },
          affinity_1000: { title: '心动瞬间', desc: '好感度达到1000', icon: '💕' },
          affinity_5000: { title: '灵魂伴侣', desc: '好感度达到5000', icon: '💖' },
          affinity_10000: { title: '命定之人', desc: '好感度达到10000', icon: '👑' },
          messages_100: { title: '话痨达人', desc: '发送100条消息', icon: '🗣️' },
          messages_1000: { title: '聊天之王', desc: '发送1000条消息', icon: '🏆' },
          vip_activate: { title: '尊贵会员', desc: '首次开通VIP', icon: '👑' },
          first_gift: { title: '初次赠礼', desc: '赠送第一份礼物', icon: '🎁' },
          moments_10: { title: '朋友圈达人', desc: '发布10条朋友圈', icon: '📸' },
        };

        const achievements: Achievement[] = response.data.map((a: any) => {
          const meta = achievementMeta[a.achievement_id];
          return {
            achievementId: a.achievement_id,
            title: meta?.title || a.achievement_id,
            description: meta?.desc || '',
            icon: meta?.icon || '🏆',
            unlockedAt: a.unlocked_at,
          };
        });
        set({ achievements });
      }
    } catch (error) {
      console.error('获取成就失败:', error);
    }
  },

  checkin: async () => {
    const { checkinStatus, user } = get();
    if (checkinStatus?.checkedToday) return;

    set({ isLoading: true, error: null });
    try {
      const username = localStorage.getItem('username') || 'test_user';
      const response = await apiService.checkin(username);

      if (response.code === 200 && response.data) {
        const newStreak = response.data.streak ?? (checkinStatus?.streak || 0) + 1;
        const pointsAdded = response.data.points_added ?? 10;
        const pointsTotal = response.data.points_total ?? (user?.points || 0) + pointsAdded;
        const expAdded = response.data.exp_added ?? 5;

        const newCheckinStatus: CheckinStatus = {
          checkedToday: true,
          streak: newStreak,
          lastCheckin: new Date().toISOString(),
        };

        const newUser = user ? {
          ...user,
          points: pointsTotal,
          exp: user.exp + expAdded,
        } : user;

        get().setCheckinStatus(newCheckinStatus);
        if (newUser) get().setUser(newUser);
        get().setPointsInfo({
          totalPoints: pointsTotal,
          todayEarned: (get().pointsInfo?.todayEarned || 0) + pointsAdded,
          todaySpent: get().pointsInfo?.todaySpent || 0,
        });

        set({ isLoading: false });
      }
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '签到失败',
        isLoading: false,
      });
    }
  },

  claimTaskPoints: async (taskId: string) => {
    const { user, tasks } = get();
    try {
      const username = localStorage.getItem('username') || 'test_user';
      const response = await apiService.claimTaskPoints(username, taskId);

      if (response.code === 200) {
        const task = tasks.find(t => t.taskId === taskId);
        const pointsAdded = response.data?.points_added ?? task?.points ?? 10;

        set((state) => ({
          tasks: state.tasks.map((t) =>
            t.taskId === taskId ? { ...t, isClaimed: true } : t
          ),
        }));
        saveToStorage(STORAGE_KEY_TASKS, get().tasks);

        if (user) {
          const newUser = { ...user, points: user.points + pointsAdded };
          get().setUser(newUser);
          get().setPointsInfo({
            totalPoints: newUser.points,
            todayEarned: (get().pointsInfo?.todayEarned || 0) + pointsAdded,
            todaySpent: get().pointsInfo?.todaySpent || 0,
          });
        }
      }
    } catch (error) {
      console.error('领取任务奖励失败:', error);
    }
  },

  exchangePoints: async (points: number) => {
    const { user } = get();
    if (!user || user.points < points) {
      set({ error: '积分不足' });
      return;
    }

    set({ isLoading: true, error: null });
    try {
      const username = localStorage.getItem('username') || 'test_user';
      const response = await apiService.consumePoints(username, points, 'exchange_exp');

      if (response.code === 200) {
        const newUser = {
          ...user,
          points: user.points - points,
          exp: user.exp + points * 10,
        };
        get().setUser(newUser);
        get().setPointsInfo({
          totalPoints: newUser.points,
          todayEarned: get().pointsInfo?.todayEarned || 0,
          todaySpent: (get().pointsInfo?.todaySpent || 0) + points,
        });
        set({ isLoading: false });
      }
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '兑换失败',
        isLoading: false,
      });
    }
  },

  redeemCode: async (code: string) => {
    const { user, vipStatus: oldVip } = get();
    set({ isLoading: true, error: null });
    try {
      const username = localStorage.getItem('username') || 'test_user';
      const response = await apiService.redeemCode(username, code);

      if (response.code === 200 && response.data) {
        const newVipLevel = response.data.vip_level ?? oldVip?.vipLevel ?? 0;
        const newVipName = response.data.vip_name ?? oldVip?.vipName ?? '普通用户';
        const newExpireTime = response.data.expire_time ?? response.data.remaining_days
          ? new Date(Date.now() + (response.data.remaining_days || 30) * 86400000).toISOString()
          : oldVip?.expireTime ?? '';

        const newUser = user ? {
          ...user,
          vipLevel: newVipLevel,
          vipName: newVipName,
          vipExpiry: newExpireTime,
        } : user;

        const newVipStatus: VipStatus = {
          vipLevel: newVipLevel,
          vipName: newVipName,
          expireTime: newExpireTime,
        };

        if (newUser) get().setUser(newUser);
        get().setVipStatus(newVipStatus);

        set({ isLoading: false });
      } else {
        set({ error: response.message || '兑换码无效', isLoading: false });
      }
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '兑换码无效',
        isLoading: false,
      });
    }
  },

  sendGift: async (characterId: string, giftName: string, price: number, affinity: number) => {
    const { user } = get();
    if (!user || user.points < price) {
      set({ error: '积分不足' });
      return;
    }

    set({ isLoading: true, error: null });
    try {
      const username = localStorage.getItem('username') || 'test_user';
      await apiService.consumePoints(username, price, `gift_${giftName}`);

      const newUser = { ...user, points: user.points - price };
      get().setUser(newUser);
      get().setPointsInfo({
        totalPoints: newUser.points,
        todayEarned: get().pointsInfo?.todayEarned || 0,
        todaySpent: (get().pointsInfo?.todaySpent || 0) + price,
      });

      const savedCharacters = localStorage.getItem('characters');
      if (savedCharacters) {
        const characters = JSON.parse(savedCharacters);
        const updated = characters.map((c: any) =>
          c.id === characterId ? { ...c, affinity: (c.affinity || 0) + affinity } : c
        );
        localStorage.setItem('characters', JSON.stringify(updated));
      }

      set({ isLoading: false });
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '赠送礼物失败',
        isLoading: false,
      });
    }
  },

  getRechargeUrl: (callback: (url: string) => void) => {
    const username = localStorage.getItem('username') || 'test_user';
    apiService.getRechargeUrl(username).then(response => {
      callback(response.data?.url || 'https://example.com/recharge');
    });
  },

  deleteCloudChat: async () => {
    const userId = localStorage.getItem('userId') || '';
    if (!userId) {
      set({ error: '未登录，无法删除云端记录' });
      return false;
    }

    set({ isLoading: true, error: null });
    try {
      const response = await apiService.deleteCloudChat(userId);
      if (response.code === 200 || response.success) {
        set({ isLoading: false });
        return true;
      }
      throw new Error(response.message || '删除失败');
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '删除云端记录失败',
        isLoading: false,
      });
      return false;
    }
  },

  uploadChat: async () => {
    const userId = localStorage.getItem('userId') || '';
    if (!userId) {
      set({ error: '未登录，无法备份聊天记录' });
      return false;
    }

    set({ isLoading: true, error: null });
    try {
      const allMessages: Record<string, any[]> = {};
      for (let i = 0; i < localStorage.length; i++) {
        const key = localStorage.key(i);
        if (key && key.startsWith('messages_')) {
          const characterId = key.replace('messages_', '');
          try {
            allMessages[characterId] = JSON.parse(localStorage.getItem(key) || '[]');
          } catch {}
        }
      }

      const payload = Object.entries(allMessages).flatMap(([characterId, msgs]) =>
        msgs.map((msg: any) => ({
          character_id: characterId,
          role: msg.isUser ? 'user' : 'assistant',
          content: msg.content,
          type: msg.type || 'text',
          timestamp: msg.timestamp,
        }))
      );

      const response = await apiService.uploadMessages(userId, payload);
      if (response.code === 200 || response.success) {
        set({ isLoading: false });
        return true;
      }
      throw new Error(response.message || '备份失败');
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '备份聊天记录失败',
        isLoading: false,
      });
      return false;
    }
  },

  downloadChat: async () => {
    const userId = localStorage.getItem('userId') || '';
    if (!userId) {
      set({ error: '未登录，无法拉取聊天记录' });
      return false;
    }

    set({ isLoading: true, error: null });
    try {
      const response = await apiService.downloadMessages(userId);
      if (response.code === 200 || response.success) {
        const messages = response.data?.messages || response.data || [];
        if (Array.isArray(messages)) {
          const grouped: Record<string, any[]> = {};
          for (const msg of messages) {
            const cid = msg.character_id || 'default';
            if (!grouped[cid]) grouped[cid] = [];
            grouped[cid].push({
              id: `msg_${msg.timestamp || Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
              characterId: cid,
              content: msg.content,
              type: msg.type || 'text',
              isUser: msg.role === 'user',
              timestamp: msg.timestamp || Date.now(),
            });
          }

          for (const [characterId, msgs] of Object.entries(grouped)) {
            const existingRaw = localStorage.getItem(`messages_${characterId}`);
            const existing: any[] = existingRaw ? JSON.parse(existingRaw) : [];
            const existingTimestamps = new Set(existing.map((m: any) => m.timestamp));
            const newMsgs = (msgs as any[]).filter((m: any) => !existingTimestamps.has(m.timestamp));
            if (newMsgs.length > 0) {
              const merged = [...existing, ...newMsgs].sort((a: any, b: any) => a.timestamp - b.timestamp);
              localStorage.setItem(`messages_${characterId}`, JSON.stringify(merged));
            }
          }
        }

        set({ isLoading: false });
        return true;
      }
      throw new Error(response.message || '拉取失败');
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '拉取聊天记录失败',
        isLoading: false,
      });
      return false;
    }
  },

  uploadMoments: async () => {
    const userId = localStorage.getItem('userId') || '';
    if (!userId) {
      set({ error: '未登录，无法备份朋友圈' });
      return false;
    }

    set({ isLoading: true, error: null });
    try {
      const momentsData = localStorage.getItem('moments_data') || '[]';
      const response = await apiService.uploadMoments(userId, momentsData);
      if (response.code === 200 || response.success) {
        set({ isLoading: false });
        return true;
      }
      throw new Error(response.message || '备份朋友圈失败');
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '备份朋友圈失败',
        isLoading: false,
      });
      return false;
    }
  },

  downloadMoments: async () => {
    const userId = localStorage.getItem('userId') || '';
    if (!userId) {
      set({ error: '未登录，无法拉取朋友圈' });
      return false;
    }

    set({ isLoading: true, error: null });
    try {
      const response = await apiService.downloadMoments(userId);
      if (response.code === 200 || response.success) {
        const momentsData = response.data?.moments_data || response.data;
        if (momentsData) {
          const cloudMoments = typeof momentsData === 'string' ? JSON.parse(momentsData) : momentsData;
          const existingRaw = localStorage.getItem('moments_data');
          const existing: any[] = existingRaw ? JSON.parse(existingRaw) : [];
          const existingIds = new Set(existing.map((m: any) => m.id));
          const newMoments = cloudMoments.filter((m: any) => !existingIds.has(m.id));
          if (newMoments.length > 0) {
            const merged = [...existing, ...newMoments].sort((a: any, b: any) => (b.timestamp || 0) - (a.timestamp || 0));
            localStorage.setItem('moments_data', JSON.stringify(merged));
          }
        }

        set({ isLoading: false });
        return true;
      }
      throw new Error(response.message || '拉取朋友圈失败');
    } catch (error) {
      set({
        error: error instanceof Error ? error.message : '拉取朋友圈失败',
        isLoading: false,
      });
      return false;
    }
  },

  logout: () => {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('userId');
    localStorage.removeItem(STORAGE_KEY_USER);
    localStorage.removeItem(STORAGE_KEY_VIP);
    localStorage.removeItem(STORAGE_KEY_CHECKIN);
    localStorage.removeItem(STORAGE_KEY_POINTS);
    localStorage.removeItem(STORAGE_KEY_TASKS);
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
