import React, { useEffect } from 'react';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Trophy, Lock } from 'lucide-react';
import { useUserStore } from '../stores/userStore';

interface AchievementItem {
  id: string;
  title: string;
  description: string;
  emoji: string;
  unlockedAt?: number;
}

const defaultAchievements: AchievementItem[] = [
  {
    id: 'first_chat',
    title: '初次对话',
    description: '与角色完成第一次聊天',
    emoji: '💬',
    unlockedAt: Date.now() - 86400000 * 7,
  },
  {
    id: 'checkin_7',
    title: '连续签到7天',
    description: '连续7天完成每日签到',
    emoji: '📅',
  },
  {
    id: 'affinity_100',
    title: '好感度达标',
    description: '与任意角色好感度达到100',
    emoji: '💖',
    unlockedAt: Date.now() - 86400000 * 3,
  },
  {
    id: 'chat_100',
    title: '聊天100条',
    description: '累计发送100条聊天消息',
    emoji: '🗣️',
  },
  {
    id: 'gift_first',
    title: '初次赠礼',
    description: '首次向角色赠送礼物',
    emoji: '🎁',
    unlockedAt: Date.now() - 86400000 * 2,
  },
  {
    id: 'vip_member',
    title: '尊贵会员',
    description: '开通VIP会员',
    emoji: '👑',
  },
  {
    id: 'char_3',
    title: '角色收藏家',
    description: '创建3个及以上角色',
    emoji: '🎭',
  },
  {
    id: 'chat_500',
    title: '话痨达人',
    description: '累计发送500条聊天消息',
    emoji: '🔥',
  },
  {
    id: 'affinity_500',
    title: '灵魂伴侣',
    description: '与任意角色好感度达到500',
    emoji: '💕',
  },
  {
    id: 'checkin_30',
    title: '坚持一个月',
    description: '连续签到30天',
    emoji: '🏆',
  },
];

const AchievementsPage: React.FC = () => {
  const navigate = useNavigate();
  const { achievements, fetchAchievements, isLoading } = useUserStore();

  useEffect(() => {
    fetchAchievements();
  }, [fetchAchievements]);

  const mergedAchievements = defaultAchievements.map((da) => {
    const serverAch = achievements.find((a) => a.achievementId === da.id);
    return {
      ...da,
      unlockedAt: serverAch?.unlockedAt || da.unlockedAt,
    };
  });

  const unlockedCount = mergedAchievements.filter((a) => a.unlockedAt).length;
  const totalCount = mergedAchievements.length;
  const progressPercent = totalCount > 0 ? (unlockedCount / totalCount) * 100 : 0;

  const formatDate = (timestamp: number) => {
    const d = new Date(timestamp);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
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
            成就系统
          </h1>
        </div>
      </motion.header>

      <div style={{ padding: 16 }}>
        <motion.div
          style={{
            background: 'linear-gradient(135deg, var(--color-primary) 0%, var(--color-tertiary) 100%)',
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
                <Trophy style={{ width: 20, height: 20, marginRight: 8 }} />
                <span style={{ fontSize: 16, fontWeight: 600 }}>成就进度</span>
              </div>
              <p style={{ fontSize: 32, fontWeight: 700 }}>
                {unlockedCount}
                <span style={{ fontSize: 16, fontWeight: 400, opacity: 0.8 }}>
                  {' '}/ {totalCount}
                </span>
              </p>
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
              🏅
            </div>
          </div>
          <div
            style={{
              width: '100%',
              height: 8,
              background: 'rgba(255,255,255,0.2)',
              borderRadius: 'var(--radius-full)',
              marginTop: 16,
              overflow: 'hidden',
            }}
          >
            <motion.div
              style={{
                height: '100%',
                background: 'rgba(255,255,255,0.9)',
                borderRadius: 'var(--radius-full)',
              }}
              initial={{ width: 0 }}
              animate={{ width: `${progressPercent}%` }}
              transition={{ duration: 0.8, ease: 'easeOut', delay: 0.3 }}
            />
          </div>
          <p style={{ fontSize: 13, opacity: 0.8, marginTop: 8 }}>
            已解锁 {progressPercent.toFixed(0)}% 的成就
          </p>
        </motion.div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {mergedAchievements.map((achievement, index) => {
            const isUnlocked = !!achievement.unlockedAt;
            return (
              <motion.div
                key={achievement.id}
                style={{
                  background: isUnlocked
                    ? 'rgba(255,255,255,0.8)'
                    : 'rgba(255,255,255,0.4)',
                  backdropFilter: 'blur(20px)',
                  WebkitBackdropFilter: 'blur(20px)',
                  border: `1px solid ${isUnlocked ? 'rgba(255,255,255,0.3)' : 'rgba(0,0,0,0.05)'}`,
                  borderRadius: 'var(--radius-lg)',
                  padding: 16,
                  boxShadow: isUnlocked ? 'var(--shadow-md)' : 'none',
                  opacity: isUnlocked ? 1 : 0.6,
                  display: 'flex',
                  alignItems: 'center',
                  gap: 16,
                }}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: isUnlocked ? 1 : 0.6, x: 0 }}
                transition={{ delay: 0.1 + index * 0.05 }}
                whileHover={isUnlocked ? { x: 4, boxShadow: 'var(--shadow-lg)' } : {}}
              >
                <div
                  style={{
                    width: 52,
                    height: 52,
                    borderRadius: 'var(--radius-md)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    fontSize: 28,
                    background: isUnlocked
                      ? 'var(--color-primary-light)'
                      : 'var(--color-surface-light)',
                    flexShrink: 0,
                    filter: isUnlocked ? 'none' : 'grayscale(1)',
                  }}
                >
                  {achievement.emoji}
                </div>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <h3
                      style={{
                        fontSize: 15,
                        fontWeight: 600,
                        color: isUnlocked
                          ? 'var(--color-text-primary)'
                          : 'var(--color-text-tertiary)',
                      }}
                    >
                      {achievement.title}
                    </h3>
                    {isUnlocked ? (
                      <motion.span
                        initial={{ scale: 0 }}
                        animate={{ scale: 1 }}
                        style={{
                          fontSize: 11,
                          padding: '2px 8px',
                          borderRadius: 'var(--radius-full)',
                          background: 'var(--color-primary-light)',
                          color: 'var(--color-primary)',
                          fontWeight: 500,
                        }}
                      >
                        已解锁
                      </motion.span>
                    ) : (
                      <span
                        style={{
                          display: 'inline-flex',
                          alignItems: 'center',
                          gap: 2,
                          fontSize: 11,
                          padding: '2px 8px',
                          borderRadius: 'var(--radius-full)',
                          background: 'var(--color-surface-light)',
                          color: 'var(--color-text-tertiary)',
                          fontWeight: 500,
                        }}
                      >
                        <Lock style={{ width: 10, height: 10 }} />
                        未解锁
                      </span>
                    )}
                  </div>
                  <p
                    style={{
                      fontSize: 13,
                      color: 'var(--color-text-secondary)',
                      marginTop: 4,
                      lineHeight: 1.4,
                    }}
                  >
                    {achievement.description}
                  </p>
                  {isUnlocked && achievement.unlockedAt && (
                    <p
                      style={{
                        fontSize: 11,
                        color: 'var(--color-text-tertiary)',
                        marginTop: 4,
                      }}
                    >
                      解锁时间: {formatDate(achievement.unlockedAt)}
                    </p>
                  )}
                </div>
              </motion.div>
            );
          })}
        </div>
      </div>
    </div>
  );
};

export default AchievementsPage;
