const API_BASE_URL = localStorage.getItem('api_base_url') || 'http://localhost:8080';

const USE_MOCK = localStorage.getItem('use_mock') !== 'false';

interface ApiResponse<T = any> {
  code: number;
  message: string;
  data?: T;
}

interface AuthData {
  user_id: number;
  username: string;
}

const mockData = {
  login: (username: string): ApiResponse<AuthData> => ({
    code: 200,
    message: 'success',
    data: { user_id: 1, username }
  }),
  register: (username: string): ApiResponse<AuthData> => ({
    code: 200,
    message: 'success',
    data: { user_id: 1, username }
  }),
  vipStatus: {
    code: 200,
    message: 'success',
    data: { vip_level: 0, vip_name: '普通用户', expire_time: null }
  },
  checkinStatus: {
    code: 200,
    message: 'success',
    data: { checked_today: false, streak: 0 }
  },
  checkin: {
    code: 200,
    message: 'success',
    data: { success: true, streak: 1, points_added: 10, points_total: 10 }
  },
  userPoints: {
    code: 200,
    message: 'success',
    data: { total_points: 100, level: 1, exp: 0 }
  },
  dailyTasks: {
    code: 200,
    message: 'success',
    data: [
      { task_id: '1', title: '说早安', points: 10, is_completed: false, is_claimed: false },
      { task_id: '2', title: '分享今日心情', points: 15, is_completed: true, is_claimed: false },
      { task_id: '3', title: '给TA一个拥抱', points: 20, is_completed: true, is_claimed: true },
    ]
  },
  achievements: {
    code: 200,
    message: 'success',
    data: [
      { achievement_id: 'first_chat', unlocked_at: '2024-01-01' },
      { achievement_id: 'streak_7', unlocked_at: '2024-01-07' },
    ]
  },
  redeemCode: {
    code: 200,
    message: 'success',
    data: { success: true, vip_name: '银卡VIP', vip_level: 1, remaining_days: 30 }
  },
  rechargeUrl: {
    code: 200,
    message: 'success',
    data: { url: 'https://example.com/recharge' }
  }
};

class ApiService {
  private baseUrl: string;
  private useMock: boolean;

  constructor(baseUrl: string = API_BASE_URL, useMock: boolean = USE_MOCK) {
    this.baseUrl = baseUrl;
    this.useMock = useMock;
  }

  setBaseUrl(url: string) {
    this.baseUrl = url;
    localStorage.setItem('api_base_url', url);
  }

  setUseMock(useMock: boolean) {
    this.useMock = useMock;
    localStorage.setItem('use_mock', String(useMock));
  }

  private async request<T>(endpoint: string, options: RequestInit = {}): Promise<ApiResponse<T>> {
    if (this.useMock) {
      await new Promise(resolve => setTimeout(resolve, 500));
      return mockData.login('test_user') as ApiResponse<T>;
    }

    const url = `${this.baseUrl}${endpoint}`;
    
    const defaultHeaders: Record<string, string> = {
      'Content-Type': 'application/json',
    };

    try {
      const response = await fetch(url, {
        ...options,
        headers: {
          ...defaultHeaders,
          ...options.headers,
        },
      });

      const data = await response.json();
      return data;
    } catch (error) {
      console.error('API request failed:', error);
      throw new Error('网络请求失败，请检查网络连接或API配置');
    }
  }

  async login(username: string, password: string): Promise<ApiResponse<AuthData>> {
    if (this.useMock) {
      await new Promise(resolve => setTimeout(resolve, 800));
      return mockData.login(username);
    }
    return this.request<AuthData>('/api/app/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
  }

  async register(username: string, password: string, email: string): Promise<ApiResponse<AuthData>> {
    if (this.useMock) {
      await new Promise(resolve => setTimeout(resolve, 800));
      return mockData.register(username);
    }
    return this.request<AuthData>('/api/app/register', {
      method: 'POST',
      body: JSON.stringify({ username, password, email }),
    });
  }

  async getVipStatus(username: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.vipStatus;
    }
    return this.request(`/api/user/${username}/vip`);
  }

  async getCheckinStatus(username: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.checkinStatus;
    }
    return this.request(`/api/checkin/status/${username}`);
  }

  async checkin(username: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.checkin;
    }
    return this.request('/api/checkin', {
      method: 'POST',
      body: JSON.stringify({ username }),
    });
  }

  async getUserPoints(username: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.userPoints;
    }
    return this.request(`/api/user/${username}/points`);
  }

  async getDailyTasks(username: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.dailyTasks;
    }
    return this.request(`/api/tasks/${username}`);
  }

  async completeTask(username: string, taskId: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return { code: 200, message: 'success', data: { success: true } };
    }
    return this.request('/api/tasks/complete', {
      method: 'POST',
      body: JSON.stringify({ username, task_id: taskId }),
    });
  }

  async claimTaskPoints(username: string, taskId: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return { code: 200, message: 'success', data: { success: true, points_added: 10 } };
    }
    return this.request('/api/tasks/claim', {
      method: 'POST',
      body: JSON.stringify({ username, task_id: taskId }),
    });
  }

  async getAchievements(username: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.achievements;
    }
    return this.request(`/api/achievements/${username}`);
  }

  async redeemCode(username: string, code: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.redeemCode;
    }
    return this.request('/api/app/redeem', {
      method: 'POST',
      body: JSON.stringify({ username, code }),
    });
  }

  async getRechargeUrl(username: string): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return mockData.rechargeUrl;
    }
    return this.request(`/api/recharge/url?username=${username}`);
  }

  async consumePoints(username: string, amount: number, reason: string = 'consume'): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return { code: 200, message: 'success', data: { success: true } };
    }
    return this.request('/api/user/consume_points', {
      method: 'POST',
      body: JSON.stringify({ username, amount, reason }),
    });
  }

  async addExp(username: string, amount: number): Promise<ApiResponse<any>> {
    if (this.useMock) {
      return { code: 200, message: 'success', data: { success: true } };
    }
    return this.request('/api/user/add_exp', {
      method: 'POST',
      body: JSON.stringify({ username, amount }),
    });
  }
}

export const apiService = new ApiService();
export default apiService;