import React, { useState, useEffect, useCallback } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft, Heart, Gift, Shirt, Gamepad2, Hand,
  Sparkles, Volume2, VolumeX
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import { useChatStore } from '../stores/chatStore';
import { useAppStore } from '../stores/appStore';
import { getThemeById, applyTheme } from '../styles/theme';

interface GiftItem {
  id: string;
  name: string;
  icon: string;
  price: number;
  affinity: number;
}

interface OutfitItem {
  id: string;
  name: string;
  icon: string;
  unlocked: boolean;
}

interface GiftRecord {
  giftId: string;
  giftName: string;
  giftIcon: string;
  count: number;
  totalAffinity: number;
}

interface InteractionData {
  currentMood: string;
  dialogue: string;
  giftRecords: GiftRecord[];
}

interface OutfitData {
  currentOutfitId: string;
  outfits: OutfitItem[];
}

interface RpsScores {
  wins: number;
  losses: number;
  draws: number;
}

const DEFAULT_INTERACTION_DATA: InteractionData = {
  currentMood: '😊',
  dialogue: '你好呀~今天想和我做什么呢？',
  giftRecords: [],
};

const DEFAULT_OUTFIT_DATA: OutfitData = {
  currentOutfitId: '1',
  outfits: [
    { id: '1', name: '日常装', icon: '👕', unlocked: true },
    { id: '2', name: '校服', icon: '🎓', unlocked: true },
    { id: '3', name: '晚礼服', icon: '👗', unlocked: false },
    { id: '4', name: '和服', icon: '👘', unlocked: false },
    { id: '5', name: '运动装', icon: '🏃', unlocked: true },
    { id: '6', name: '睡衣', icon: '😴', unlocked: true },
  ],
};

const DEFAULT_RPS_SCORES: RpsScores = {
  wins: 0,
  losses: 0,
  draws: 0,
};

const GIFTS: GiftItem[] = [
  { id: '1', name: '玫瑰花', icon: '🌹', price: 10, affinity: 5 },
  { id: '2', name: '巧克力', icon: '🍫', price: 20, affinity: 10 },
  { id: '3', name: '小熊', icon: '🧸', price: 30, affinity: 15 },
  { id: '4', name: '钻戒', icon: '💍', price: 100, affinity: 50 },
  { id: '5', name: '星星', icon: '⭐', price: 50, affinity: 25 },
  { id: '6', name: '皇冠', icon: '👑', price: 200, affinity: 100 },
];

function loadFromStorage<T>(key: string, defaultValue: T): T {
  try {
    const stored = localStorage.getItem(key);
    if (stored) {
      return JSON.parse(stored) as T;
    }
  } catch (e) {
    // ignore
  }
  return defaultValue;
}

function saveToStorage<T>(key: string, value: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch (e) {
    // ignore
  }
}

const InteractionPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentCharacter, setCharacter } = useChatStore();
  const { themeId } = useAppStore();

  const [interactionData, setInteractionData] = useState<InteractionData>(() =>
    loadFromStorage('interaction_data', DEFAULT_INTERACTION_DATA)
  );
  const [outfitData, setOutfitData] = useState<OutfitData>(() =>
    loadFromStorage('outfit_data', DEFAULT_OUTFIT_DATA)
  );
  const [rpsScores, setRpsScores] = useState<RpsScores>(() =>
    loadFromStorage('rps_scores', DEFAULT_RPS_SCORES)
  );

  const [showGiftModal, setShowGiftModal] = useState(false);
  const [showOutfitModal, setShowOutfitModal] = useState(false);
  const [showGameModal, setShowGameModal] = useState(false);
  const [particles, setParticles] = useState<{ x: number; y: number; emoji: string }[]>([]);
  const [isMuted, setIsMuted] = useState(false);

  const [playerChoice, setPlayerChoice] = useState<string | null>(null);
  const [aiChoice, setAiChoice] = useState<string | null>(null);
  const [gameResult, setGameResult] = useState<string | null>(null);

  useEffect(() => {
    const theme = getThemeById(themeId);
    applyTheme(theme);
  }, [themeId]);

  useEffect(() => {
    if (id) {
      setCharacter(id);
    }
  }, [id, setCharacter]);

  useEffect(() => {
    saveToStorage('interaction_data', interactionData);
  }, [interactionData]);

  useEffect(() => {
    saveToStorage('outfit_data', outfitData);
  }, [outfitData]);

  useEffect(() => {
    saveToStorage('rps_scores', rpsScores);
  }, [rpsScores]);

  const updateInteraction = useCallback((mood: string, dialogue: string) => {
    setInteractionData(prev => ({ ...prev, currentMood: mood, dialogue }));
  }, []);

  const handleInteraction = useCallback((type: string) => {
    const interactions: Record<string, { mood: string; dialogue: string; emoji: string }> = {
      head: { mood: '🥰', dialogue: '嗯...好舒服~再摸摸嘛~', emoji: '💕' },
      poke: { mood: '😳', dialogue: '哎呀！你干嘛戳我啦~', emoji: '✨' },
      hug: { mood: '😊', dialogue: '抱抱...好温暖的感觉~', emoji: '💗' },
      body: { mood: '😖', dialogue: '呜...别乱碰啦~', emoji: '💦' },
    };

    const interaction = interactions[type];
    if (interaction) {
      updateInteraction(interaction.mood, interaction.dialogue);

      const newParticles = Array.from({ length: 5 }, () => ({
        x: Math.random() * 200 - 100,
        y: Math.random() * -100 - 50,
        emoji: interaction.emoji,
      }));
      setParticles(newParticles);
      setTimeout(() => setParticles([]), 1000);
    }
  }, [updateInteraction]);

  const handleSendGift = useCallback((gift: GiftItem) => {
    setInteractionData(prev => {
      const existing = prev.giftRecords.find(r => r.giftId === gift.id);
      let newRecords: GiftRecord[];
      if (existing) {
        newRecords = prev.giftRecords.map(r =>
          r.giftId === gift.id
            ? { ...r, count: r.count + 1, totalAffinity: r.totalAffinity + gift.affinity }
            : r
        );
      } else {
        newRecords = [
          ...prev.giftRecords,
          { giftId: gift.id, giftName: gift.name, giftIcon: gift.icon, count: 1, totalAffinity: gift.affinity },
        ];
      }
      return {
        currentMood: '😍',
        dialogue: `谢谢你送的${gift.name}！我好喜欢~`,
        giftRecords: newRecords,
      };
    });
    setShowGiftModal(false);

    const newParticles = Array.from({ length: 8 }, () => ({
      x: Math.random() * 200 - 100,
      y: Math.random() * -100 - 50,
      emoji: gift.icon,
    }));
    setParticles(newParticles);
    setTimeout(() => setParticles([]), 1000);
  }, []);

  const handleSelectOutfit = useCallback((outfit: OutfitItem) => {
    if (outfit.unlocked) {
      setOutfitData(prev => ({ ...prev, currentOutfitId: outfit.id }));
      updateInteraction('😊', `这件${outfit.name}好看吗？`);
      setShowOutfitModal(false);
    }
  }, [updateInteraction]);

  const playRockPaperScissors = useCallback((choice: string) => {
    const choices = ['✊', '✋', '✌️'];
    const aiRandomChoice = choices[Math.floor(Math.random() * 3)];

    setPlayerChoice(choice);
    setAiChoice(aiRandomChoice);

    let result = '';
    if (choice === aiRandomChoice) {
      result = '平局！';
      setRpsScores(prev => ({ ...prev, draws: prev.draws + 1 }));
      updateInteraction('😐', '哎呀，平局了！再来一次？');
    } else if (
      (choice === '✊' && aiRandomChoice === '✌️') ||
      (choice === '✋' && aiRandomChoice === '✊') ||
      (choice === '✌️' && aiRandomChoice === '✋')
    ) {
      result = '你赢了！';
      setRpsScores(prev => ({ ...prev, wins: prev.wins + 1 }));
      updateInteraction('😢', '呜...你赢了，好厉害！');
    } else {
      result = '我赢了！';
      setRpsScores(prev => ({ ...prev, losses: prev.losses + 1 }));
      updateInteraction('😄', '耶！我赢了~');
    }
    setGameResult(result);
  }, [updateInteraction]);

  if (!currentCharacter) {
    return null;
  }

  const currentOutfit = outfitData.outfits.find(o => o.id === outfitData.currentOutfitId);

  return (
    <div className="min-h-screen pb-20" style={{ backgroundColor: 'var(--color-background)' }}>
      <motion.header
        className="sticky top-0 z-40 backdrop-blur-lg"
        style={{
          backgroundColor: 'color-mix(in srgb, var(--color-surface) 80%, transparent)',
          borderBottom: '1px solid var(--color-surface-light)',
        }}
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center justify-between px-4 py-3">
          <div className="flex items-center">
            <motion.button
              className="p-2 -ml-2 rounded-full hover:bg-black/5"
              style={{ color: 'var(--color-text-secondary)' }}
              onClick={() => navigate(-1)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>

            <h1 className="ml-3 text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
              互动空间
            </h1>
          </div>

          <motion.button
            className="p-2 rounded-full"
            style={{ color: 'var(--color-text-tertiary)' }}
            onClick={() => setIsMuted(!isMuted)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            {isMuted ? <VolumeX className="w-5 h-5" /> : <Volume2 className="w-5 h-5" />}
          </motion.button>
        </div>
      </motion.header>

      <div className="relative h-80 flex items-center justify-center">
        <AnimatePresence>
          {particles.map((particle, index) => (
            <motion.div
              key={index}
              className="absolute text-2xl"
              initial={{ opacity: 1, x: 0, y: 0 }}
              animate={{
                opacity: 0,
                x: particle.x,
                y: particle.y,
              }}
              exit={{ opacity: 0 }}
              transition={{ duration: 1 }}
            >
              {particle.emoji}
            </motion.div>
          ))}
        </AnimatePresence>

        <motion.div
          className="relative"
          animate={{ y: [0, -10, 0] }}
          transition={{ duration: 2, repeat: Infinity, ease: "easeInOut" }}
        >
          <div
            className="w-40 h-40 rounded-full flex items-center justify-center shadow-lg"
            style={{
              background: `linear-gradient(135deg, var(--color-primary), var(--color-tertiary))`,
            }}
          >
            <span className="text-6xl font-bold" style={{ color: 'var(--color-text-inverse)' }}>
              {currentCharacter.name.charAt(0)}
            </span>
          </div>

          <motion.div
            className="absolute -top-4 -right-4 w-12 h-12 rounded-full flex items-center justify-center shadow-md"
            style={{ backgroundColor: 'var(--color-surface)' }}
            animate={{ scale: [1, 1.2, 1] }}
            transition={{ duration: 0.5 }}
            key={interactionData.currentMood}
          >
            <span className="text-2xl">{interactionData.currentMood}</span>
          </motion.div>

          {currentOutfit && (
            <motion.div
              className="absolute -bottom-2 -right-2 w-10 h-10 rounded-full flex items-center justify-center shadow-md"
              style={{ backgroundColor: 'var(--color-primary-light)' }}
              initial={{ scale: 0 }}
              animate={{ scale: 1 }}
            >
              <span className="text-lg">{currentOutfit.icon}</span>
            </motion.div>
          )}
        </motion.div>

        <motion.div
          className="absolute bottom-4 left-4 right-4"
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          key={interactionData.dialogue}
        >
          <IOSCard variant="elevated" padding="md" rounded="2xl">
            <p className="text-center" style={{ color: 'var(--color-text-secondary)' }}>
              {interactionData.dialogue}
            </p>
          </IOSCard>
        </motion.div>
      </div>

      <div className="p-4">
        <h3 className="text-lg font-semibold mb-4" style={{ color: 'var(--color-text-primary)' }}>
          触摸互动
        </h3>

        <div className="grid grid-cols-4 gap-4 mb-6">
          {[
            { type: 'head', icon: '🤚', label: '摸头' },
            { type: 'poke', icon: '👆', label: '戳一戳' },
            { type: 'hug', icon: '🤗', label: '抱抱' },
            { type: 'body', icon: '👋', label: '拍拍' },
          ].map((action) => (
            <motion.button
              key={action.type}
              className="flex flex-col items-center p-4 rounded-xl shadow-sm"
              style={{ backgroundColor: 'var(--color-surface)' }}
              onClick={() => handleInteraction(action.type)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <span className="text-3xl mb-2">{action.icon}</span>
              <span className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>
                {action.label}
              </span>
            </motion.button>
          ))}
        </div>

        <h3 className="text-lg font-semibold mb-4" style={{ color: 'var(--color-text-primary)' }}>
          更多互动
        </h3>

        <div className="grid grid-cols-3 gap-4">
          <motion.button
            className="flex flex-col items-center p-4 rounded-xl"
            style={{ backgroundColor: 'var(--color-primary-light)' }}
            onClick={() => setShowGiftModal(true)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Gift className="w-8 h-8 mb-2" style={{ color: 'var(--color-primary)' }} />
            <span className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>送礼物</span>
          </motion.button>

          <motion.button
            className="flex flex-col items-center p-4 rounded-xl"
            style={{ backgroundColor: 'var(--color-secondary-light)' }}
            onClick={() => setShowOutfitModal(true)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Shirt className="w-8 h-8 mb-2" style={{ color: 'var(--color-secondary)' }} />
            <span className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>换装</span>
          </motion.button>

          <motion.button
            className="flex flex-col items-center p-4 rounded-xl"
            style={{ backgroundColor: 'var(--color-tertiary-light)' }}
            onClick={() => setShowGameModal(true)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Gamepad2 className="w-8 h-8 mb-2" style={{ color: 'var(--color-tertiary)' }} />
            <span className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>小游戏</span>
          </motion.button>
        </div>

        {interactionData.giftRecords.length > 0 && (
          <div className="mt-6">
            <h3 className="text-lg font-semibold mb-3" style={{ color: 'var(--color-text-primary)' }}>
              礼物记录
            </h3>
            <IOSCard variant="elevated" padding="md" rounded="xl">
              <div className="flex flex-wrap gap-3">
                {interactionData.giftRecords.map((record) => (
                  <div
                    key={record.giftId}
                    className="flex items-center gap-2 px-3 py-1.5 rounded-full"
                    style={{ backgroundColor: 'var(--color-primary-light)' }}
                  >
                    <span>{record.giftIcon}</span>
                    <span className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>
                      x{record.count}
                    </span>
                    <span className="text-xs" style={{ color: 'var(--color-primary)' }}>
                      +{record.totalAffinity}
                    </span>
                  </div>
                ))}
              </div>
            </IOSCard>
          </div>
        )}

        {(rpsScores.wins > 0 || rpsScores.losses > 0 || rpsScores.draws > 0) && (
          <div className="mt-4">
            <h3 className="text-lg font-semibold mb-3" style={{ color: 'var(--color-text-primary)' }}>
              猜拳战绩
            </h3>
            <IOSCard variant="elevated" padding="md" rounded="xl">
              <div className="flex justify-around">
                <div className="text-center">
                  <p className="text-2xl font-bold" style={{ color: 'var(--color-success)' }}>
                    {rpsScores.wins}
                  </p>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>胜</p>
                </div>
                <div className="text-center">
                  <p className="text-2xl font-bold" style={{ color: 'var(--color-warning)' }}>
                    {rpsScores.draws}
                  </p>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>平</p>
                </div>
                <div className="text-center">
                  <p className="text-2xl font-bold" style={{ color: 'var(--color-error)' }}>
                    {rpsScores.losses}
                  </p>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>负</p>
                </div>
              </div>
            </IOSCard>
          </div>
        )}
      </div>

      <IOSModal
        isOpen={showGiftModal}
        onClose={() => setShowGiftModal(false)}
        title="送礼物"
      >
        <div className="grid grid-cols-3 gap-4">
          {GIFTS.map((gift) => {
            const record = interactionData.giftRecords.find(r => r.giftId === gift.id);
            return (
              <motion.button
                key={gift.id}
                className="flex flex-col items-center p-4 rounded-xl hover:opacity-80"
                style={{ backgroundColor: 'var(--color-surface-light)' }}
                onClick={() => handleSendGift(gift)}
                whileHover={{ scale: 1.05 }}
                whileTap={{ scale: 0.95 }}
              >
                <span className="text-3xl mb-2">{gift.icon}</span>
                <span className="text-sm font-medium" style={{ color: 'var(--color-text-primary)' }}>
                  {gift.name}
                </span>
                <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>
                  {gift.price}积分
                </span>
                <span className="text-xs" style={{ color: 'var(--color-primary)' }}>
                  +{gift.affinity}好感
                </span>
                {record && record.count > 0 && (
                  <span
                    className="text-xs mt-1 px-2 py-0.5 rounded-full"
                    style={{ backgroundColor: 'var(--color-primary-light)', color: 'var(--color-primary)' }}
                  >
                    已送x{record.count}
                  </span>
                )}
              </motion.button>
            );
          })}
        </div>
      </IOSModal>

      <IOSModal
        isOpen={showOutfitModal}
        onClose={() => setShowOutfitModal(false)}
        title="换装"
      >
        <div className="grid grid-cols-3 gap-4">
          {outfitData.outfits.map((outfit) => (
            <motion.button
              key={outfit.id}
              className="flex flex-col items-center p-4 rounded-xl"
              style={{
                backgroundColor: outfit.unlocked ? 'var(--color-surface-light)' : 'var(--color-surface-light)',
                opacity: outfit.unlocked ? 1 : 0.5,
                outline: outfit.id === outfitData.currentOutfitId ? '2px solid var(--color-primary)' : 'none',
                outlineOffset: '-2px',
              }}
              onClick={() => handleSelectOutfit(outfit)}
              disabled={!outfit.unlocked}
              whileHover={outfit.unlocked ? { scale: 1.05 } : undefined}
              whileTap={outfit.unlocked ? { scale: 0.95 } : undefined}
            >
              <span className="text-3xl mb-2">{outfit.icon}</span>
              <span className="text-sm font-medium" style={{ color: 'var(--color-text-primary)' }}>
                {outfit.name}
              </span>
              {!outfit.unlocked && (
                <span className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>未解锁</span>
              )}
              {outfit.id === outfitData.currentOutfitId && outfit.unlocked && (
                <span className="text-xs mt-1" style={{ color: 'var(--color-primary)' }}>穿着中</span>
              )}
            </motion.button>
          ))}
        </div>
      </IOSModal>

      <IOSModal
        isOpen={showGameModal}
        onClose={() => {
          setShowGameModal(false);
          setPlayerChoice(null);
          setAiChoice(null);
          setGameResult(null);
        }}
        title="猜拳游戏"
      >
        <div className="text-center">
          {!playerChoice ? (
            <>
              <p className="mb-6" style={{ color: 'var(--color-text-secondary)' }}>选择你的出拳：</p>
              <div className="flex justify-center space-x-6">
                {['✊', '✋', '✌️'].map((choice) => (
                  <motion.button
                    key={choice}
                    className="w-20 h-20 rounded-full flex items-center justify-center text-4xl"
                    style={{ backgroundColor: 'var(--color-surface-light)' }}
                    onClick={() => playRockPaperScissors(choice)}
                    whileHover={{ scale: 1.1 }}
                    whileTap={{ scale: 0.9 }}
                  >
                    {choice}
                  </motion.button>
                ))}
              </div>
              {(rpsScores.wins > 0 || rpsScores.losses > 0 || rpsScores.draws > 0) && (
                <div className="mt-6 flex justify-center gap-6">
                  <span className="text-sm" style={{ color: 'var(--color-success)' }}>
                    胜 {rpsScores.wins}
                  </span>
                  <span className="text-sm" style={{ color: 'var(--color-warning)' }}>
                    平 {rpsScores.draws}
                  </span>
                  <span className="text-sm" style={{ color: 'var(--color-error)' }}>
                    负 {rpsScores.losses}
                  </span>
                </div>
              )}
            </>
          ) : (
            <>
              <div className="flex justify-around items-center mb-6">
                <div className="text-center">
                  <p className="text-sm mb-2" style={{ color: 'var(--color-text-tertiary)' }}>你</p>
                  <motion.div
                    className="w-20 h-20 rounded-full flex items-center justify-center text-4xl"
                    style={{ backgroundColor: 'var(--color-secondary-light)' }}
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                  >
                    {playerChoice}
                  </motion.div>
                </div>

                <motion.div
                  className="text-2xl font-bold"
                  style={{ color: 'var(--color-text-tertiary)' }}
                  animate={{ scale: [1, 1.2, 1] }}
                  transition={{ duration: 0.5 }}
                >
                  VS
                </motion.div>

                <div className="text-center">
                  <p className="text-sm mb-2" style={{ color: 'var(--color-text-tertiary)' }}>
                    {currentCharacter.name}
                  </p>
                  <motion.div
                    className="w-20 h-20 rounded-full flex items-center justify-center text-4xl"
                    style={{ backgroundColor: 'var(--color-primary-light)' }}
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                    transition={{ delay: 0.3 }}
                  >
                    {aiChoice}
                  </motion.div>
                </div>
              </div>

              <motion.p
                className="text-2xl font-bold mb-4"
                style={{ color: 'var(--color-text-primary)' }}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
              >
                {gameResult}
              </motion.p>

              <IOSButton
                variant="primary"
                onClick={() => {
                  setPlayerChoice(null);
                  setAiChoice(null);
                  setGameResult(null);
                }}
              >
                再来一次
              </IOSButton>
            </>
          )}
        </div>
      </IOSModal>
    </div>
  );
};

export default InteractionPage;
