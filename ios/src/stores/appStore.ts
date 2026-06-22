import { create } from 'zustand';

interface AppState {
  themeId: number;
  bubbleStyle: number;
  enableParticles: boolean;
  parallaxEnabled: boolean;
  appMode: number;
  userAvatarPath: string | null;
  chatBackgroundPath: string | null;
  chatBackgroundOpacity: number;
  splashBackgroundPath: string | null;
  isRealtimeBackup: boolean;
  isAutoBackup: boolean;
  
  setThemeId: (id: number) => void;
  setBubbleStyle: (style: number) => void;
  setParticles: (enabled: boolean) => void;
  setParallax: (enabled: boolean) => void;
  setAppMode: (mode: number) => void;
  setUserAvatarPath: (path: string | null) => void;
  setChatBackgroundPath: (path: string | null) => void;
  setChatBackgroundOpacity: (opacity: number) => void;
  setSplashBackgroundPath: (path: string | null) => void;
  setRealtimeBackup: (enabled: boolean) => void;
  setAutoBackup: (enabled: boolean) => void;
  
  loadSettings: () => void;
  saveSettings: () => void;
}

export const useAppStore = create<AppState>((set, get) => ({
  themeId: 0,
  bubbleStyle: 0,
  enableParticles: false,
  parallaxEnabled: true,
  appMode: 0,
  userAvatarPath: null,
  chatBackgroundPath: null,
  chatBackgroundOpacity: 0.3,
  splashBackgroundPath: null,
  isRealtimeBackup: false,
  isAutoBackup: true,
  
  setThemeId: (id) => {
    set({ themeId: id });
    get().saveSettings();
  },
  
  setBubbleStyle: (style) => {
    set({ bubbleStyle: style });
    get().saveSettings();
  },
  
  setParticles: (enabled) => {
    set({ enableParticles: enabled });
    get().saveSettings();
  },
  
  setParallax: (enabled) => {
    set({ parallaxEnabled: enabled });
    get().saveSettings();
  },
  
  setAppMode: (mode) => {
    set({ appMode: mode });
    get().saveSettings();
  },
  
  setUserAvatarPath: (path) => {
    set({ userAvatarPath: path });
    get().saveSettings();
  },
  
  setChatBackgroundPath: (path) => {
    set({ chatBackgroundPath: path });
    get().saveSettings();
  },
  
  setChatBackgroundOpacity: (opacity) => {
    set({ chatBackgroundOpacity: opacity });
    get().saveSettings();
  },
  
  setSplashBackgroundPath: (path) => {
    set({ splashBackgroundPath: path });
    get().saveSettings();
  },
  
  setRealtimeBackup: (enabled) => {
    set({ isRealtimeBackup: enabled });
    get().saveSettings();
  },
  
  setAutoBackup: (enabled) => {
    set({ isAutoBackup: enabled });
    get().saveSettings();
  },
  
  loadSettings: () => {
    try {
      const settings = localStorage.getItem('appSettings');
      if (settings) {
        const parsed = JSON.parse(settings);
        set(parsed);
      }
    } catch (error) {
      console.error('加载设置失败:', error);
    }
  },
  
  saveSettings: () => {
    try {
      const state = get();
      const settings = {
        themeId: state.themeId,
        bubbleStyle: state.bubbleStyle,
        enableParticles: state.enableParticles,
        parallaxEnabled: state.parallaxEnabled,
        appMode: state.appMode,
        userAvatarPath: state.userAvatarPath,
        chatBackgroundPath: state.chatBackgroundPath,
        chatBackgroundOpacity: state.chatBackgroundOpacity,
        splashBackgroundPath: state.splashBackgroundPath,
        isRealtimeBackup: state.isRealtimeBackup,
        isAutoBackup: state.isAutoBackup,
      };
      localStorage.setItem('appSettings', JSON.stringify(settings));
    } catch (error) {
      console.error('保存设置失败:', error);
    }
  },
}));