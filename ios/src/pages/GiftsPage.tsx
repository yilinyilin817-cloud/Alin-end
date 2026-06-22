import React, { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Sparkles, CheckCircle } from 'lucide-react';
import { useUserStore } from '../stores/userStore';
import { useChatStore } from '../stores/chatStore';

interface Gift {
  id: string;
  name: string;
  description: string;
  price: number;
  emoji: string;
  affinity: number;
}

const gifts: Gift[] = [
  {
    id: 'rose',
    name: '玫瑰花束',
    description: '浪漫的红色玫瑰，传递真挚的爱意',
    price: 50,
    emoji: '🌹',
    affinity: 10,
  },
  {
    id: 'chocolate',
    name: '巧克力礼盒',
    description: '甜蜜的巧克力，融化TA的心',
    price: 80,
    emoji: '🍫',
    affinity: 15,
  },
  {
    id: 'necklace',
    name: '星空项链',
    description: '璀璨如星河，只为闪耀的你',
    price: 200,
    emoji: '📿',
    affinity: 30,
  },
  {
    id: 'plush',
    name: '毛绒玩偶',
    description: '柔软可爱的陪伴，温暖每一天',
    price: 60,
    emoji: '🧸',
    affinity: 12,
  },
  {
    id: 'musicbox',
    name: '音乐盒',
    description: '悠扬旋律，奏响爱的乐章',
    price: 120,
    emoji: '🎵',
    affinity: 20,
  },
  {
    id: 'cake',
    name: '手工蛋糕',
    description: '用心烘焙的甜蜜，每一口都是幸福',
    price: 100,
    emoji: '🎂',
    affinity: 18,
  },
  {
    id: 'fireworks',
    name: '烟花盛宴',
    description: '绚烂烟火，点亮夜空中的浪漫',
    price: 150,
    emoji: '🎆',
    affinity: 25,
  },
  {
    id: 'diamond',
    name: '永恒钻石',
    description: '钻石恒久远，一颗永流传',
    price: 500,
    emoji: '💎',
    affinity: 50,
  },
];

const GiftsPage: React.FC = () => {
  const navigate = useNavigate();
  const { user, sendGift, isLoading } = useUserStore();
  const { currentCharacter } = useChatStore();
  const [sendingGiftId, setSendingGiftId] = useState<string | null>(null);
  const [sentGiftId, setSentGiftId] = useState<string | null>(null);

  const handleSendGift = async (gift: Gift) => {
    if (!user || user.points < gift.price) return;
    if (!currentCharacter) return;

    setSendingGiftId(gift.id);
    try {
      await sendGift(currentCharacter.id, gift.name, gift.price, gift.affinity);
      setSentGiftId(gift.id);
      setTimeout(() => setSentGiftId(null), 2000);
    } catch {
    } finally {
      setSendingGiftId(null);
    }
  };

  const canSend = (gift: Gift) => {
    return user && user.points >= gift.price && currentCharacter;
  };

  return (
    <div style={{ minHeight: '100vh', background: 'var(--color-background)', paddingBottom: 32 }}>
      <motion.header
        style={{
          position: 'sticky',
          top: 0,
          zIndex: 40,
          background: 'rgba(255,255,255,0.8)',
          backdropFilter: 'blur(20px)',
          WebkitBackdropFilter: 'blur(20px)',
          borderBottom: '1px solid rgba(0,0,0,0.05)',
        }}
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div style={{ display: 'flex', alignItems: 'center', padding: '12px 16px' }}>
          <motion.button
            style={{
              padding: 8,
              marginLeft: -8,
              borderRadius: '50%',
              border: 'none',
              background: 'transparent',
              color: 'var(--color-text-secondary)',
              cursor: 'pointer',
            }}
            onClick={() => navigate(-1)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ArrowLeft style={{ width: 24, height: 24 }} />
          </motion.button>
          <h1
            style={{
              marginLeft: 12,
              fontSize: 18,
              fontWeight: 600,
              color: 'var(--color-text-primary)',
            }}
          >
            礼物商城
          </h1>
        </div>
      </motion.header>

      <div style={{ padding: 16 }}>
        <motion.div
          style={{
            background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%)',
            borderRadius: 'var(--radius-xl)',
            padding: 24,
            marginBottom: 24,
            color: 'white',
          }}
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
            <div>
              <div style={{ display: 'flex', alignItems: 'center', marginBottom: 8 }}>
                <Sparkles style={{ width: 20, height: 20, marginRight: 8 }} />
                <span style={{ fontSize: 16, fontWeight: 600 }}>我的积分</span>
              </div>
              <p style={{ fontSize: 32, fontWeight: 700 }}>{user?.points || 0}</p>
            </div>
            <div
              style={{
                width: 56,
                height: 56,
                background: 'rgba(255,255,255,0.2)',
                borderRadius: '50%',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 28,
              }}
            >
              🎁
            </div>
          </div>
          {currentCharacter && (
            <p style={{ fontSize: 14, opacity: 0.85, marginTop: 8 }}>
              赠送给: {currentCharacter.name}
            </p>
          )}
          {!currentCharacter && (
            <p style={{ fontSize: 14, opacity: 0.7, marginTop: 8 }}>
              请先选择一个角色再赠送礼物
            </p>
          )}
        </motion.div>

        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(2, 1fr)',
            gap: 12,
          }}
        >
          {gifts.map((gift, index) => (
            <motion.div
              key={gift.id}
              style={{
                background: 'rgba(255,255,255,0.8)',
                backdropFilter: 'blur(20px)',
                WebkitBackdropFilter: 'blur(20px)',
                border: '1px solid rgba(255,255,255,0.3)',
                borderRadius: 'var(--radius-lg)',
                padding: 16,
                boxShadow: 'var(--shadow-md)',
              }}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.1 + index * 0.05 }}
              whileHover={{ y: -4, boxShadow: 'var(--shadow-lg)' }}
            >
              <div
                style={{
                  width: 48,
                  height: 48,
                  background: 'var(--color-primary-light)',
                  borderRadius: 'var(--radius-md)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  fontSize: 28,
                  marginBottom: 12,
                }}
              >
                {gift.emoji}
              </div>
              <h3
                style={{
                  fontSize: 15,
                  fontWeight: 600,
                  color: 'var(--color-text-primary)',
                  marginBottom: 4,
                }}
              >
                {gift.name}
              </h3>
              <p
                style={{
                  fontSize: 12,
                  color: 'var(--color-text-tertiary)',
                  marginBottom: 8,
                  lineHeight: 1.4,
                }}
              >
                {gift.description}
              </p>
              <div
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                }}
              >
                <span
                  style={{
                    fontSize: 16,
                    fontWeight: 700,
                    color: 'var(--color-primary)',
                  }}
                >
                  {gift.price}
                  <span style={{ fontSize: 12, fontWeight: 400 }}> 积分</span>
                </span>
                <span
                  style={{
                    fontSize: 11,
                    color: 'var(--color-text-tertiary)',
                  }}
                >
                  好感+{gift.affinity}
                </span>
              </div>
              <motion.button
                style={{
                  width: '100%',
                  marginTop: 12,
                  padding: '8px 0',
                  border: 'none',
                  borderRadius: 'var(--radius-md)',
                  background: canSend(gift) ? 'var(--color-primary)' : 'var(--color-surface-light)',
                  color: canSend(gift) ? 'white' : 'var(--color-text-tertiary)',
                  fontSize: 14,
                  fontWeight: 600,
                  cursor: canSend(gift) ? 'pointer' : 'not-allowed',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: 4,
                }}
                onClick={() => handleSendGift(gift)}
                disabled={!canSend(gift) || isLoading}
                whileHover={canSend(gift) ? { scale: 1.03 } : {}}
                whileTap={canSend(gift) ? { scale: 0.97 } : {}}
              >
                <AnimatePresence mode="wait">
                  {sentGiftId === gift.id ? (
                    <motion.span
                      key="sent"
                      initial={{ opacity: 0, scale: 0.5 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0 }}
                      style={{ display: 'flex', alignItems: 'center', gap: 4 }}
                    >
                      <CheckCircle style={{ width: 16, height: 16 }} />
                      已赠送
                    </motion.span>
                  ) : sendingGiftId === gift.id ? (
                    <motion.span
                      key="sending"
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                      exit={{ opacity: 0 }}
                    >
                      赠送中...
                    </motion.span>
                  ) : (
                    <motion.span
                      key="send"
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                      exit={{ opacity: 0 }}
                    >
                      赠送
                    </motion.span>
                  )}
                </AnimatePresence>
              </motion.button>
            </motion.div>
          ))}
        </div>
      </div>
    </div>
  );
};

export default GiftsPage;
