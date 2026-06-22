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
}

export interface Message {
  id: string;
  characterId: string;
  content: string;
  type: 'text' | 'image' | 'voice' | 'sticker';
  isUser: boolean;
  timestamp: number;
  isStreaming?: boolean;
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