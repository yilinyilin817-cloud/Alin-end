import React, { useState } from 'react';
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

const InteractionPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentCharacter, setCharacter } = useChatStore();
  
  const [currentMood, setCurrentMood] = useState('😊');
  const [dialogue, setDialogue] = useState('你好呀~今天想和我做什么呢？');
  const [showGiftModal, setShowGiftModal] = useState(false);
  const [showOutfitModal, setShowOutfitModal] = useState(false);
  const [showGameModal, setShowGameModal] = useState(false);
  const [particles, setParticles] = useState<{ x: number; y: number; emoji: string }[]>([]);
  const [isMuted, setIsMuted] = useState(false);
  
  // 猜拳游戏状态
  const [playerChoice, setPlayerChoice] = useState<string | null>(null);
  const [aiChoice, setAiChoice] = useState<string | null>(null);
  const [gameResult, setGameResult] = useState<string | null>(null);
  
  React.useEffect(() => {
    if (id) {
      setCharacter(id);
    }
  }, [id, setCharacter]);
  
  const gifts: GiftItem[] = [
    { id: '1', name: '玫瑰花', icon: '🌹', price: 10, affinity: 5 },
    { id: '2', name: '巧克力', icon: '🍫', price: 20, affinity: 10 },
    { id: '3', name: '小熊', icon: '🧸', price: 30, affinity: 15 },
    { id: '4', name: '钻戒', icon: '💍', price: 100, affinity: 50 },
    { id: '5', name: '星星', icon: '⭐', price: 50, affinity: 25 },
    { id: '6', name: '皇冠', icon: '👑', price: 200, affinity: 100 },
  ];
  
  const outfits: OutfitItem[] = [
    { id: '1', name: '日常装', icon: '👕', unlocked: true },
    { id: '2', name: '校服', icon: '🎓', unlocked: true },
    { id: '3', name: '晚礼服', icon: '👗', unlocked: false },
    { id: '4', name: '和服', icon: '👘', unlocked: false },
    { id: '5', name: '运动装', icon: '🏃', unlocked: true },
    { id: '6', name: '睡衣', icon: '😴', unlocked: true },
  ];
  
  const handleInteraction = (type: string) => {
    const interactions: Record<string, { mood: string; dialogue: string; emoji: string }> = {
      head: { mood: '🥰', dialogue: '嗯...好舒服~再摸摸嘛~', emoji: '💕' },
      poke: { mood: '😳', dialogue: '哎呀！你干嘛戳我啦~', emoji: '✨' },
      hug: { mood: '😊', dialogue: '抱抱...好温暖的感觉~', emoji: '💗' },
      body: { mood: '😖', dialogue: '呜...别乱碰啦~', emoji: '💦' },
    };
    
    const interaction = interactions[type];
    if (interaction) {
      setCurrentMood(interaction.mood);
      setDialogue(interaction.dialogue);
      
      // 添加粒子效果
      const newParticles = Array.from({ length: 5 }, () => ({
        x: Math.random() * 200 - 100,
        y: Math.random() * -100 - 50,
        emoji: interaction.emoji,
      }));
      setParticles(newParticles);
      setTimeout(() => setParticles([]), 1000);
    }
  };
  
  const handleSendGift = (gift: GiftItem) => {
    setCurrentMood('😍');
    setDialogue(`谢谢你送的${gift.name}！我好喜欢~`);
    setShowGiftModal(false);
    
    // 添加粒子效果
    const newParticles = Array.from({ length: 8 }, () => ({
      x: Math.random() * 200 - 100,
      y: Math.random() * -100 - 50,
      emoji: gift.icon,
    }));
    setParticles(newParticles);
    setTimeout(() => setParticles([]), 1000);
  };
  
  const handleSelectOutfit = (outfit: OutfitItem) => {
    if (outfit.unlocked) {
      setCurrentMood('😊');
      setDialogue(`这件${outfit.name}好看吗？`);
      setShowOutfitModal(false);
    }
  };
  
  const playRockPaperScissors = (choice: string) => {
    const choices = ['✊', '✋', '✌️'];
    const aiRandomChoice = choices[Math.floor(Math.random() * 3)];
    
    setPlayerChoice(choice);
    setAiChoice(aiRandomChoice);
    
    let result = '';
    if (choice === aiRandomChoice) {
      result = '平局！';
      setCurrentMood('😐');
      setDialogue('哎呀，平局了！再来一次？');
    } else if (
      (choice === '✊' && aiRandomChoice === '✌️') ||
      (choice === '✋' && aiRandomChoice === '✊') ||
      (choice === '✌️' && aiRandomChoice === '✋')
    ) {
      result = '你赢了！';
      setCurrentMood('😢');
      setDialogue('呜...你赢了，好厉害！');
    } else {
      result = '我赢了！';
      setCurrentMood('😄');
      setDialogue('耶！我赢了~');
    }
    setGameResult(result);
  };
  
  if (!currentCharacter) {
    return null;
  }
  
  return (
    <div className="min-h-screen bg-gradient-to-b from-pink-50 to-purple-50 pb-20">
      {/* 顶部导航栏 */}
      <motion.header
        className="sticky top-0 z-40 bg-white/80 backdrop-blur-lg border-b border-gray-100"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center justify-between px-4 py-3">
          <div className="flex items-center">
            <motion.button
              className="p-2 -ml-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100"
              onClick={() => navigate(-1)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>
            
            <h1 className="ml-3 text-lg font-semibold text-gray-900">
              互动空间
            </h1>
          </div>
          
          <motion.button
            className="p-2 rounded-full text-gray-400 hover:text-gray-600"
            onClick={() => setIsMuted(!isMuted)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            {isMuted ? <VolumeX className="w-5 h-5" /> : <Volume2 className="w-5 h-5" />}
          </motion.button>
        </div>
      </motion.header>
      
      {/* 角色展示区域 */}
      <div className="relative h-80 flex items-center justify-center">
        {/* 粒子效果 */}
        <AnimatePresence>
          {particles.map((particle, index) => (
            <motion.div
              key={index}
              className="absolute text-2xl"
              initial={{ opacity: 1, x: 0, y: 0 }}
              animate={{ 
                opacity: 0, 
                x: particle.x, 
                y: particle.y 
              }}
              exit={{ opacity: 0 }}
              transition={{ duration: 1 }}
            >
              {particle.emoji}
            </motion.div>
          ))}
        </AnimatePresence>
        
        {/* 角色模型 */}
        <motion.div
          className="relative"
          animate={{ y: [0, -10, 0] }}
          transition={{ duration: 2, repeat: Infinity, ease: "easeInOut" }}
        >
          <div className="w-40 h-40 bg-gradient-to-br from-pink-400 to-purple-500 rounded-full flex items-center justify-center shadow-lg">
            <span className="text-white text-6xl font-bold">
              {currentCharacter.name.charAt(0)}
            </span>
          </div>
          
          {/* 心情表情 */}
          <motion.div
            className="absolute -top-4 -right-4 w-12 h-12 bg-white rounded-full flex items-center justify-center shadow-md"
            animate={{ scale: [1, 1.2, 1] }}
            transition={{ duration: 0.5 }}
            key={currentMood}
          >
            <span className="text-2xl">{currentMood}</span>
          </motion.div>
        </motion.div>
        
        {/* 对话气泡 */}
        <motion.div
          className="absolute bottom-4 left-4 right-4"
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          key={dialogue}
        >
          <IOSCard variant="elevated" padding="md" rounded-2xl>
            <p className="text-gray-700 text-center">{dialogue}</p>
          </IOSCard>
        </motion.div>
      </div>
      
      {/* 互动操作按钮 */}
      <div className="p-4">
        <h3 className="text-lg font-semibold text-gray-900 mb-4">触摸互动</h3>
        
        <div className="grid grid-cols-4 gap-4 mb-6">
          {[
            { type: 'head', icon: '🤚', label: '摸头' },
            { type: 'poke', icon: '👆', label: '戳一戳' },
            { type: 'hug', icon: '🤗', label: '抱抱' },
            { type: 'body', icon: '👋', label: '拍拍' },
          ].map((action) => (
            <motion.button
              key={action.type}
              className="flex flex-col items-center p-4 bg-white rounded-xl shadow-sm"
              onClick={() => handleInteraction(action.type)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <span className="text-3xl mb-2">{action.icon}</span>
              <span className="text-sm text-gray-600">{action.label}</span>
            </motion.button>
          ))}
        </div>
        
        <h3 className="text-lg font-semibold text-gray-900 mb-4">更多互动</h3>
        
        <div className="grid grid-cols-3 gap-4">
          <motion.button
            className="flex flex-col items-center p-4 bg-gradient-to-br from-red-100 to-pink-100 rounded-xl"
            onClick={() => setShowGiftModal(true)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Gift className="w-8 h-8 text-red-500 mb-2" />
            <span className="text-sm text-gray-700">送礼物</span>
          </motion.button>
          
          <motion.button
            className="flex flex-col items-center p-4 bg-gradient-to-br from-purple-100 to-blue-100 rounded-xl"
            onClick={() => setShowOutfitModal(true)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Shirt className="w-8 h-8 text-purple-500 mb-2" />
            <span className="text-sm text-gray-700">换装</span>
          </motion.button>
          
          <motion.button
            className="flex flex-col items-center p-4 bg-gradient-to-br from-green-100 to-teal-100 rounded-xl"
            onClick={() => setShowGameModal(true)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Gamepad2 className="w-8 h-8 text-green-500 mb-2" />
            <span className="text-sm text-gray-700">小游戏</span>
          </motion.button>
        </div>
      </div>
      
      {/* 送礼物模态框 */}
      <IOSModal
        isOpen={showGiftModal}
        onClose={() => setShowGiftModal(false)}
        title="送礼物"
      >
        <div className="grid grid-cols-3 gap-4">
          {gifts.map((gift) => (
            <motion.button
              key={gift.id}
              className="flex flex-col items-center p-4 bg-gray-50 rounded-xl hover:bg-gray-100"
              onClick={() => handleSendGift(gift)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <span className="text-3xl mb-2">{gift.icon}</span>
              <span className="text-sm font-medium text-gray-900">{gift.name}</span>
              <span className="text-xs text-gray-500">{gift.price}积分</span>
              <span className="text-xs text-pink-500">+{gift.affinity}好感</span>
            </motion.button>
          ))}
        </div>
      </IOSModal>
      
      {/* 换装模态框 */}
      <IOSModal
        isOpen={showOutfitModal}
        onClose={() => setShowOutfitModal(false)}
        title="换装"
      >
        <div className="grid grid-cols-3 gap-4">
          {outfits.map((outfit) => (
            <motion.button
              key={outfit.id}
              className={`flex flex-col items-center p-4 rounded-xl ${
                outfit.unlocked 
                  ? 'bg-gray-50 hover:bg-gray-100' 
                  : 'bg-gray-100 opacity-50'
              }`}
              onClick={() => handleSelectOutfit(outfit)}
              disabled={!outfit.unlocked}
              whileHover={outfit.unlocked ? { scale: 1.05 } : undefined}
              whileTap={outfit.unlocked ? { scale: 0.95 } : undefined}
            >
              <span className="text-3xl mb-2">{outfit.icon}</span>
              <span className="text-sm font-medium text-gray-900">{outfit.name}</span>
              {!outfit.unlocked && (
                <span className="text-xs text-gray-400">未解锁</span>
              )}
            </motion.button>
          ))}
        </div>
      </IOSModal>
      
      {/* 猜拳游戏模态框 */}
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
              <p className="text-gray-600 mb-6">选择你的出拳：</p>
              <div className="flex justify-center space-x-6">
                {['✊', '✋', '✌️'].map((choice) => (
                  <motion.button
                    key={choice}
                    className="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center text-4xl hover:bg-gray-200"
                    onClick={() => playRockPaperScissors(choice)}
                    whileHover={{ scale: 1.1 }}
                    whileTap={{ scale: 0.9 }}
                  >
                    {choice}
                  </motion.button>
                ))}
              </div>
            </>
          ) : (
            <>
              <div className="flex justify-around items-center mb-6">
                <div className="text-center">
                  <p className="text-sm text-gray-500 mb-2">你</p>
                  <motion.div
                    className="w-20 h-20 bg-blue-100 rounded-full flex items-center justify-center text-4xl"
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                  >
                    {playerChoice}
                  </motion.div>
                </div>
                
                <motion.div
                  className="text-2xl font-bold text-gray-400"
                  animate={{ scale: [1, 1.2, 1] }}
                  transition={{ duration: 0.5 }}
                >
                  VS
                </motion.div>
                
                <div className="text-center">
                  <p className="text-sm text-gray-500 mb-2">{currentCharacter.name}</p>
                  <motion.div
                    className="w-20 h-20 bg-pink-100 rounded-full flex items-center justify-center text-4xl"
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                    transition={{ delay: 0.3 }}
                  >
                    {aiChoice}
                  </motion.div>
                </div>
              </div>
              
              <motion.p
                className="text-2xl font-bold text-gray-900 mb-4"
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