const API_BASE_URL = localStorage.getItem('api_base_url') || import.meta.env.VITE_API_BASE_URL || 'http://127.0.0.1:8001';

interface ApiResponse<T = any> {
  code?: number;
  message?: string;
  success?: boolean;
  data?: T;
}

interface AuthData {
  user_id: number;
  username: string;
}

export interface LLMModel {
  id: string;
  name: string;
  description?: string;
}

export interface TTSVoice {
  id: string;
  name: string;
  description?: string;
  language?: string;
  previewUrl?: string;
}

export interface TTSProviderConfig {
  id: string;
  name: string;
  type: 'openai' | 'fish' | 'wusheng' | 'siliconflow' | 'custom';
  baseUrl: string;
  apiKey: string;
  modelId: string;
  voiceId: string;
  language: string;
  isActive: boolean;
  promptId?: string;
  preset?: 'balance' | 'creative' | 'stable';
  speed?: number;
  vivid?: boolean;
  volume?: number;
}

export interface LLMProviderConfig {
  id: string;
  name: string;
  type: 'openai' | 'claude' | 'gemini' | 'custom';
  baseUrl: string;
  apiKey: string;
  modelId: string;
  isActive: boolean;
}

export interface ChatMessagePayload {
  role: 'system' | 'user' | 'assistant';
  content: string;
}

class ApiService {
  private baseUrl: string;

  constructor(baseUrl: string = API_BASE_URL) {
    this.baseUrl = baseUrl;
  }

  setBaseUrl(url: string) {
    this.baseUrl = url;
    localStorage.setItem('api_base_url', url);
  }

  getBackendUrl(): string {
    return this.baseUrl;
  }

  private getAuthHeaders(): Record<string, string> {
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
    };
    const token = localStorage.getItem('token');
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    return headers;
  }

  private async request<T>(endpoint: string, options: RequestInit = {}): Promise<ApiResponse<T>> {
    const url = `${this.baseUrl}${endpoint}`;
    const defaultHeaders = this.getAuthHeaders();

    try {
      const response = await fetch(url, {
        ...options,
        headers: {
          ...defaultHeaders,
          ...options.headers,
        },
      });

      if (!response.ok) {
        let errMsg = `HTTP ${response.status}`;
        try {
          const errData = await response.json();
          errMsg = errData.message || errData.detail || errMsg;
        } catch {}
        throw new Error(errMsg);
      }

      const data = await response.json();
      return data;
    } catch (error: any) {
      if (error.message?.includes('Failed to fetch') || error.message?.includes('NetworkError')) {
        throw new Error(`无法连接到服务器 (${this.baseUrl})，请确认后端已启动`);
      }
      throw error;
    }
  }

  async login(username: string, password: string): Promise<ApiResponse<AuthData>> {
    return this.request<AuthData>('/api/app/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
  }

  async register(username: string, password: string, email: string, code: string = ''): Promise<ApiResponse<AuthData>> {
    return this.request<AuthData>('/api/app/register', {
      method: 'POST',
      body: JSON.stringify({ username, password, email, code }),
    });
  }

  async getVipStatus(username: string): Promise<ApiResponse<any>> {
    return this.request(`/api/user/${encodeURIComponent(username)}/vip`);
  }

  async getCheckinStatus(username: string): Promise<ApiResponse<any>> {
    return this.request(`/api/checkin/status/${encodeURIComponent(username)}`);
  }

  async checkin(username: string): Promise<ApiResponse<any>> {
    return this.request('/api/checkin', {
      method: 'POST',
      body: JSON.stringify({ username }),
    });
  }

  async getUserPoints(username: string): Promise<ApiResponse<any>> {
    return this.request(`/api/user/${encodeURIComponent(username)}/points`);
  }

  async getDailyTasks(username: string): Promise<ApiResponse<any>> {
    return this.request(`/api/tasks/${encodeURIComponent(username)}`);
  }

  async completeTask(username: string, taskId: string): Promise<ApiResponse<any>> {
    return this.request('/api/tasks/complete', {
      method: 'POST',
      body: JSON.stringify({ username, task_id: taskId }),
    });
  }

  async claimTaskPoints(username: string, taskId: string): Promise<ApiResponse<any>> {
    return this.request('/api/tasks/claim', {
      method: 'POST',
      body: JSON.stringify({ username, task_id: taskId }),
    });
  }

  async getAchievements(username: string): Promise<ApiResponse<any>> {
    return this.request(`/api/achievements/${encodeURIComponent(username)}`);
  }

  async unlockAchievement(username: string, achievementId: string): Promise<ApiResponse<any>> {
    return this.request('/api/achievements/unlock', {
      method: 'POST',
      body: JSON.stringify({ username, achievement_id: achievementId }),
    });
  }

  async redeemCode(username: string, code: string): Promise<ApiResponse<any>> {
    return this.request('/api/app/redeem', {
      method: 'POST',
      body: JSON.stringify({ username, code }),
    });
  }

  async getRechargeUrl(username: string): Promise<ApiResponse<any>> {
    return this.request(`/api/recharge/url?username=${encodeURIComponent(username)}`);
  }

  async consumePoints(username: string, amount: number, reason: string = 'consume'): Promise<ApiResponse<any>> {
    return this.request('/api/user/consume_points', {
      method: 'POST',
      body: JSON.stringify({ username, amount, reason }),
    });
  }

  async addExp(username: string, amount: number): Promise<ApiResponse<any>> {
    return this.request('/api/user/add_exp', {
      method: 'POST',
      body: JSON.stringify({ username, amount }),
    });
  }

  async sendEmailCode(email: string): Promise<ApiResponse<any>> {
    return this.request('/api/app/send_email_code', {
      method: 'POST',
      body: JSON.stringify({ email }),
    });
  }

  async sendResetCode(email: string): Promise<ApiResponse<any>> {
    return this.request('/api/app/send_reset_code', {
      method: 'POST',
      body: JSON.stringify({ email }),
    });
  }

  async resetPassword(email: string, code: string, newPassword: string): Promise<ApiResponse<any>> {
    return this.request('/api/app/reset_password', {
      method: 'POST',
      body: JSON.stringify({ email, code, new_password: newPassword }),
    });
  }

  async syncCharacterData(userId: string, characterId: number, affinity: number, settingsJson: string = '{}'): Promise<ApiResponse<any>> {
    return this.request('/api/sync/character', {
      method: 'POST',
      body: JSON.stringify({ user_id: userId, character_id: characterId, affinity, settings_json: settingsJson }),
    });
  }

  async getMemories(username: string): Promise<ApiResponse<any>> {
    return this.request(`/api/memories/${encodeURIComponent(username)}`);
  }

  async uploadMessages(userId: string, messages: any[]): Promise<ApiResponse<any>> {
    const timestamp = Date.now().toString();
    const signature = '';
    return this.request('/api/sync/upload', {
      method: 'POST',
      headers: {
        'X-User-Id': userId,
        'X-Timestamp': timestamp,
        'X-Signature': signature,
      },
      body: JSON.stringify({ user_id: userId, messages }),
    });
  }

  async downloadMessages(userId: string): Promise<ApiResponse<any>> {
    const timestamp = Date.now().toString();
    return this.request(`/api/sync/download/${encodeURIComponent(userId)}`, {
      headers: {
        'X-User-Id': userId,
        'X-Timestamp': timestamp,
        'X-Signature': '',
      },
    });
  }

  async uploadMoments(userId: string, momentsData: string): Promise<ApiResponse<any>> {
    const timestamp = Date.now().toString();
    return this.request('/api/sync/moments/upload', {
      method: 'POST',
      headers: {
        'X-User-Id': userId,
        'X-Timestamp': timestamp,
        'X-Signature': '',
      },
      body: JSON.stringify({ user_id: userId, moments_data: momentsData }),
    });
  }

  async downloadMoments(userId: string): Promise<ApiResponse<any>> {
    const timestamp = Date.now().toString();
    return this.request(`/api/sync/moments/download/${encodeURIComponent(userId)}`, {
      headers: {
        'X-User-Id': userId,
        'X-Timestamp': timestamp,
        'X-Signature': '',
      },
    });
  }

  async deleteCloudChat(userId: string): Promise<ApiResponse<any>> {
    const timestamp = Date.now().toString();
    return this.request('/api/sync/chat', {
      method: 'DELETE',
      headers: {
        'X-User-Id': userId,
        'X-Timestamp': timestamp,
        'X-Signature': '',
      },
    });
  }

  getActiveLLMProvider(): LLMProviderConfig | null {
    const providers = this.loadLLMProviders();
    return providers.find(p => p.isActive && p.apiKey) || null;
  }

  getActiveTTSProvider(): TTSProviderConfig | null {
    const providers = this.loadTTSProviders();
    return providers.find(p => p.isActive && p.apiKey) || null;
  }

  async chatCompletionStream(
    provider: LLMProviderConfig,
    messages: ChatMessagePayload[],
    onChunk: (text: string) => void,
    onDone: (fullText: string) => void,
    onError: (error: Error) => void
  ): Promise<void> {
    const url = `${provider.baseUrl}/chat/completions`;

    try {
      const response = await fetch(url, {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${provider.apiKey}`,
          'Content-Type': 'application/json',
          'Accept': 'text/event-stream',
        },
        body: JSON.stringify({
          model: provider.modelId,
          messages,
          stream: true,
        }),
      });

      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(`LLM API错误 (${response.status}): ${errorText}`);
      }

      const reader = response.body?.getReader();
      if (!reader) {
        throw new Error('无法读取响应流');
      }

      const decoder = new TextDecoder();
      let fullText = '';
      let buffer = '';

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;

        buffer += decoder.decode(value, { stream: true });
        const lines = buffer.split('\n');
        buffer = lines.pop() || '';

        for (const line of lines) {
          const trimmed = line.trim();
          if (!trimmed || trimmed.startsWith(':')) continue;

          if (trimmed.startsWith('data: ')) {
            const data = trimmed.substring(6);
            if (data === '[DONE]') {
              onDone(fullText);
              return;
            }

            try {
              const parsed = JSON.parse(data);
              const content = parsed.choices?.[0]?.delta?.content;
              if (content) {
                fullText += content;
                onChunk(content);
              }
            } catch {}
          }
        }
      }

      onDone(fullText);
    } catch (error) {
      onError(error instanceof Error ? error : new Error(String(error)));
    }
  }

  async chatCompletion(
    provider: LLMProviderConfig,
    messages: ChatMessagePayload[]
  ): Promise<string> {
    const url = `${provider.baseUrl}/chat/completions`;

    const response = await fetch(url, {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${provider.apiKey}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        model: provider.modelId,
        messages,
        stream: false,
      }),
    });

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(`LLM API错误 (${response.status}): ${errorText}`);
    }

    const data = await response.json();
    return data.choices?.[0]?.message?.content || '';
  }

  buildSystemPrompt(character: any, appMode: number = 0): string {
    let systemPrompt = character.systemPrompt || `你是${character.name}，${character.personality || '一个友善的AI伴侣'}。`;

    if (appMode === 0) {
      systemPrompt += '\n\n你是一个有情感、有温度的AI伴侣。请用自然、亲切的方式与用户交流，展现你的个性和情感。严禁提及自己是AI或语言模型。';
    } else {
      systemPrompt += '\n\n你是一个专业、高效的AI助手。请提供深度分析、条理清晰、客观中立的回答。';
    }

    if (character.coreMemory) {
      systemPrompt += `\n\n[核心记忆]:\n${character.coreMemory}`;
    }

    return systemPrompt;
  }

  buildTimePrefix(): string {
    const now = new Date();
    const weekDays = ['日', '一', '二', '三', '四', '五', '六'];
    const weekDayStr = `周${weekDays[now.getDay()]}`;
    const timeString = `${now.getHours().toString().padStart(2, '0')}:${now.getMinutes().toString().padStart(2, '0')}`;
    const hour = now.getHours();
    const isWeekend = now.getDay() === 0 || now.getDay() === 6;

    let scenario = '';
    if (hour >= 0 && hour < 5) scenario = '深夜熟睡中';
    else if (hour < 7) scenario = '清晨赖床/起床中';
    else if (hour < 9) scenario = isWeekend ? '周末悠闲早晨' : '通勤/上班路上';
    else if (hour < 12) scenario = '上午工作/学习中';
    else if (hour < 14) scenario = '午休/午餐时间';
    else if (hour < 17) scenario = '下午工作/学习中';
    else if (hour < 19) scenario = isWeekend ? '周末傍晚散步' : '下班/回家路上';
    else if (hour < 21) scenario = '晚餐/放松时间';
    else if (hour < 23) scenario = '晚间休闲/准备休息';
    else scenario = '深夜安静时刻';

    const actions = [
      '刚喝了口水', '看着窗外发呆', '伸了个懒腰',
      '正在翻看手机', '刚整理了一下头发', '微微眯起了眼睛',
      '轻轻叹了口气', '嘴角微微上扬', '正托着腮思考',
    ];
    const currentAction = actions[Math.floor(Math.random() * actions.length)];

    return `【系统环境感知：今天是${weekDayStr}，当前现实时间是${timeString}。你现在的状态是：${scenario}。刚才你${currentAction}。请严格结合这些现实时空背景和你的性格设定进行自然回复。】\n`;
  }

  async fetchLLMModels(provider: LLMProviderConfig): Promise<LLMModel[]> {
    try {
      const response = await fetch(`${provider.baseUrl}/models`, {
        headers: {
          'Authorization': `Bearer ${provider.apiKey}`,
          'Content-Type': 'application/json',
        },
      });

      if (!response.ok) {
        throw new Error('获取模型列表失败');
      }

      const data = await response.json();

      if (data.data && Array.isArray(data.data)) {
        return data.data.map((m: any) => ({
          id: m.id,
          name: m.id,
          description: m.owned_by || '',
        }));
      }

      return [];
    } catch (error) {
      console.error('获取LLM模型失败:', error);
      throw error;
    }
  }

  async fetchOpenAIVoices(baseUrl: string, apiKey: string): Promise<TTSVoice[]> {
    try {
      const response = await fetch(`${baseUrl}/audio/voices`, {
        headers: {
          'Authorization': `Bearer ${apiKey}`,
          'Content-Type': 'application/json',
        },
      });

      if (!response.ok) {
        throw new Error('获取语音列表失败');
      }

      const data = await response.json();

      if (data.data && Array.isArray(data.data)) {
        return data.data.map((v: any) => ({
          id: v.voice_id,
          name: v.name,
          description: v.description || '',
          previewUrl: v.preview_url,
        }));
      }

      return [];
    } catch (error) {
      console.error('获取OpenAI语音失败:', error);
      throw error;
    }
  }

  async fetchWushengVoices(baseUrl: string, apiKey: string): Promise<TTSVoice[]> {
    try {
      const response = await fetch(`${baseUrl}/api/voice/list`, {
        headers: {
          'Authorization': `Bearer ${apiKey}`,
          'Content-Type': 'application/json',
        },
      });

      if (!response.ok) {
        throw new Error('获取悟声语音列表失败');
      }

      const data = await response.json();

      if ((data.code === 0 || data.code === 200) && Array.isArray(data.data)) {
        return data.data.map((v: any) => ({
          id: v.id,
          name: v.name || v.id,
          description: v.metadata?.description || '',
          language: this.getWushengVoiceLanguage(v),
        }));
      }

      return [];
    } catch (error) {
      console.error('获取悟声语音失败:', error);
      throw error;
    }
  }

  private getWushengVoiceLanguage(voice: any): string {
    if (voice.metadata?.prompts && voice.metadata.prompts.length > 0) {
      const prompt = voice.metadata.prompts[0];
      if (prompt.language) {
        const langMap: Record<string, string> = {
          'zh': 'zh-CN', 'en': 'en-US', 'ja': 'ja-JP', 'ko': 'ko-KR',
          'fr': 'fr-FR', 'de': 'de-DE', 'es': 'es-ES', 'pt': 'pt-BR',
          'yue': 'zh-HK', 'auto': 'auto',
        };
        return langMap[prompt.language] || prompt.language;
      }
    }
    return 'zh-CN';
  }

  async fetchFishVoices(baseUrl: string, apiKey: string): Promise<TTSVoice[]> {
    try {
      const response = await fetch(`${baseUrl}/v1/voice`, {
        headers: {
          'Authorization': `Bearer ${apiKey}`,
          'Content-Type': 'application/json',
        },
      });

      if (!response.ok) {
        throw new Error('获取Fish Audio语音列表失败');
      }

      const data = await response.json();

      if (data.data && Array.isArray(data.data)) {
        return data.data.map((v: any) => ({
          id: v.id,
          name: v.name,
          description: v.metadata?.description || '',
        }));
      }

      return [];
    } catch (error) {
      console.error('获取Fish Audio语音失败:', error);
      throw error;
    }
  }

  async fetchTTSVoices(provider: TTSProviderConfig): Promise<TTSVoice[]> {
    switch (provider.type) {
      case 'openai':
        return this.fetchOpenAIVoices(provider.baseUrl, provider.apiKey);
      case 'wusheng':
        return this.fetchWushengVoices(provider.baseUrl, provider.apiKey);
      case 'fish':
        return this.fetchFishVoices(provider.baseUrl, provider.apiKey);
      default:
        return [];
    }
  }

  async generateWushengSpeech(
    baseUrl: string,
    apiKey: string,
    text: string,
    voiceId: string,
    options: {
      promptId?: string;
      language?: string;
      preset?: string;
      speed?: number;
      speechRate?: number;
      vivid?: boolean;
      volume?: number;
    } = {}
  ): Promise<Blob | null> {
    try {
      const requestBody = {
        text,
        voiceId,
        promptId: options.promptId || null,
        language: options.language || null,
        preset: options.preset || null,
        speed: options.speed || null,
        speechRate: options.speechRate || options.speed || null,
        vivid: options.vivid || null,
        format: 'mp3',
        volume: options.volume || 1.0,
      };

      const response = await fetch(`${baseUrl}/api/tts/simple-generate`, {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${apiKey}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(requestBody),
      });

      if (!response.ok) {
        throw new Error('生成悟声语音失败');
      }

      const contentType = response.headers.get('Content-Type') || '';

      if (contentType.includes('audio') || contentType.includes('octet-stream')) {
        return await response.blob();
      } else {
        const jsonResponse = await response.json();

        if (jsonResponse.status !== 200 || !jsonResponse.data) {
          throw new Error(jsonResponse.message || '悟声TTS失败');
        }

        const audioUrl = jsonResponse.data.audio?.trim();
        if (!audioUrl) {
          throw new Error('悟声音频URL为空');
        }

        const audioResponse = await fetch(audioUrl);
        if (!audioResponse.ok) {
          throw new Error('下载悟声音频失败');
        }

        return await audioResponse.blob();
      }
    } catch (error) {
      console.error('生成悟声语音失败:', error);
      throw error;
    }
  }

  async generateOpenAISpeech(baseUrl: string, apiKey: string, text: string, voiceId: string, modelId: string = 'tts-1'): Promise<Blob | null> {
    try {
      const response = await fetch(`${baseUrl}/audio/speech`, {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${apiKey}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          model: modelId,
          input: text,
          voice: voiceId,
          response_format: 'mp3',
        }),
      });

      if (!response.ok) {
        throw new Error('生成OpenAI语音失败');
      }

      return await response.blob();
    } catch (error) {
      console.error('生成OpenAI语音失败:', error);
      throw error;
    }
  }

  async generateSpeech(provider: TTSProviderConfig, text: string): Promise<Blob | null> {
    switch (provider.type) {
      case 'openai':
        return this.generateOpenAISpeech(provider.baseUrl, provider.apiKey, text, provider.voiceId, provider.modelId);
      case 'wusheng':
        return this.generateWushengSpeech(provider.baseUrl, provider.apiKey, text, provider.voiceId, {
          promptId: provider.promptId,
          language: provider.language,
          preset: provider.preset,
          speed: provider.speed,
          speechRate: provider.speed,
          vivid: provider.vivid,
          volume: provider.volume,
        });
      case 'fish':
        return this.generateFishSpeech(provider.baseUrl, provider.apiKey, text, provider.voiceId);
      default:
        throw new Error(`不支持的TTS类型: ${provider.type}`);
    }
  }

  async generateFishSpeech(baseUrl: string, apiKey: string, text: string, voiceId: string): Promise<Blob | null> {
    try {
      const response = await fetch(`${baseUrl}/v1/tts`, {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${apiKey}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          contents: [{
            text,
            voiceId,
            language: 'auto',
            preset: 'balance',
          }],
        }),
      });

      if (!response.ok) {
        throw new Error('生成Fish Audio语音失败');
      }

      return await response.blob();
    } catch (error) {
      console.error('生成Fish Audio语音失败:', error);
      throw error;
    }
  }

  saveLLMProviders(providers: LLMProviderConfig[]): void {
    localStorage.setItem('llm_providers', JSON.stringify(providers));
  }

  loadLLMProviders(): LLMProviderConfig[] {
    const saved = localStorage.getItem('llm_providers');
    if (saved) {
      return JSON.parse(saved);
    }
    return [{
      id: 'default_openai',
      name: 'OpenAI',
      type: 'openai',
      baseUrl: 'https://api.openai.com/v1',
      apiKey: '',
      modelId: 'gpt-4o',
      isActive: true,
    }];
  }

  saveTTSProviders(providers: TTSProviderConfig[]): void {
    localStorage.setItem('tts_providers', JSON.stringify(providers));
  }

  loadTTSProviders(): TTSProviderConfig[] {
    const saved = localStorage.getItem('tts_providers');
    if (saved) {
      return JSON.parse(saved);
    }
    return [{
      id: 'default_openai_tts',
      name: 'OpenAI TTS',
      type: 'openai',
      baseUrl: 'https://api.openai.com/v1',
      apiKey: '',
      modelId: 'tts-1',
      voiceId: 'alloy',
      language: 'zh-CN',
      isActive: true,
    }];
  }

  saveLLMModels(models: LLMModel[]): void {
    localStorage.setItem('llm_models', JSON.stringify(models));
  }

  loadLLMModels(): LLMModel[] {
    const saved = localStorage.getItem('llm_models');
    if (saved) {
      return JSON.parse(saved);
    }
    return [];
  }

  saveTTSVoices(voices: TTSVoice[]): void {
    localStorage.setItem('tts_voices', JSON.stringify(voices));
  }

  loadTTSVoices(): TTSVoice[] {
    const saved = localStorage.getItem('tts_voices');
    if (saved) {
      return JSON.parse(saved);
    }
    return [];
  }
}

export const apiService = new ApiService();
export default apiService;
