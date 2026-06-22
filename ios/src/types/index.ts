export interface User {
  id: string;
  email: string;
  nickname: string;
  avatar?: string;
  level: number;
  exp: number;
  points: number;
  vipLevel: number;
  vipName?: string;
  vipExpiry?: string;
}

export interface Character {
  id: string;
  name: string;
  personality: string;
  avatar: string;
  affinity: number;
  isActive: boolean;
  modelType: '2D_STATIC' | '2D_ANIMATED' | '3D_GLTF' | '3D_VRM';
  modelUrl?: string;
  systemPrompt: string;
  defaultModelId?: string;
  enableMultiBubble: boolean;
  contextLimit: number;
  enableLongContext: boolean;
  coreMemory: string;
  isMuted: boolean;
  quietModeStart: string;
  quietModeEnd: string;
  voiceStyle: string;
  enableVoiceReply: boolean;
  enableVoiceOnlyMode: boolean;
  showTimestamp: boolean;
  moodScore: number;
  lastMoodEmotion: string;
  currentOutfitId: string;
  expressionMap: string;
  chatBackgroundUrl?: string;
  chatBackgroundOpacity: number;
}

export interface Message {
  id: string;
  characterId: string;
  content: string;
  type: 'text' | 'image' | 'voice' | 'sticker';
  isUser: boolean;
  timestamp: number;
  isStreaming?: boolean;
  isFavorite?: boolean;
  isPinned?: boolean;
  quotedMessageId?: string;
  audioUrl?: string;
}

export interface VipStatus {
  vipLevel: number;
  vipName: string;
  expireTime: string;
}

export interface Task {
  taskId: string;
  title: string;
  points: number;
  isCompleted: boolean;
  isClaimed: boolean;
}

export interface Achievement {
  achievementId: string;
  title: string;
  description: string;
  icon: string;
  unlockedAt?: number;
}

export interface CheckinStatus {
  checkedToday: boolean;
  streak: number;
  lastCheckin?: string;
}

export interface PointsInfo {
  totalPoints: number;
  todayEarned: number;
  todaySpent: number;
}

export function createDefaultCharacter(overrides: Partial<Character> = {}): Character {
  return {
    id: `char_${Date.now()}`,
    name: '',
    personality: '',
    avatar: '',
    affinity: 0,
    isActive: false,
    modelType: '2D_STATIC',
    systemPrompt: '',
    enableMultiBubble: false,
    contextLimit: 20,
    enableLongContext: true,
    coreMemory: '',
    isMuted: false,
    quietModeStart: '23:00',
    quietModeEnd: '07:00',
    voiceStyle: '',
    enableVoiceReply: false,
    enableVoiceOnlyMode: false,
    showTimestamp: false,
    moodScore: 70,
    lastMoodEmotion: '开心',
    currentOutfitId: 'default',
    expressionMap: '',
    chatBackgroundOpacity: 1,
    ...overrides,
  };
}
