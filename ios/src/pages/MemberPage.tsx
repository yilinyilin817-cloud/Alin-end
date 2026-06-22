import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  Crown,
  Star,
  Gift,
  CheckCircle,
  Calendar,
  TrendingUp,
  Loader2,
} from 'lucide-react';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import IOSLoading from '../components/ui/IOSLoading';
import { useUserStore } from '../stores/userStore';
import { getThemeById, applyTheme } from '../styles/theme';

const VIP_LEVEL_NAMES: Record<number, string> = {
  0: '普通用户',
  1: '银卡VIP',
  2: '金卡VIP',
  3: '钻石VIP',
  4: '黑金VIP',
  5: '白金VIP',
};

const VIP_LEVEL_COLORS: Record<number, { from: string; to: string }> = {
  0: { from: '#6B7280', to: '#9CA3AF' },
  1: { from: '#94A3B8', to: '#CBD5E1' },
  2: { from: '#F59E0B', to: '#D97706' },
  3: { from: '#8B5CF6', to: '#6D28D9' },
  4: { from: '#1F2937', to: '#374151' },
  5: { from: '#EC4899', to: '#F43F5E' },
};

const MemberPage: React.FC = () => {
  const navigate = useNavigate();
  const {
    user,
    vipStatus,
    tasks,
    achievements,
    checkinStatus,
    isLoading,
    error,
    fetchUserProfile,
    fetchDailyTasks,
    fetchAchievements,
    checkin,
    claimTaskPoints,
    exchangePoints,
    redeemCode,
    setError,
  } = useUserStore();

  const [showRedeemModal, setShowRedeemModal] = useState(false);
  const [redeemCodeValue, setRedeemCodeValue] = useState('');
  const [showExchangeModal, setShowExchangeModal] = useState(false);
  const [exchangePointsValue, setExchangePointsValue] = useState(10);
  const [checkinAnimating, setCheckinAnimating] = useState(false);
  const [redeemSuccess, setRedeemSuccess] = useState<string | null>(null);

  useEffect(() => {
    const themeId = parseInt(localStorage.getItem('themeId') || '0');
    applyTheme(getThemeById(themeId));

    fetchUserProfile();
    fetchDailyTasks();
    fetchAchievements();
  }, [fetchUserProfile, fetchDailyTasks, fetchAchievements]);

  useEffect(() => {
    if (error) {
      const timer = setTimeout(() => setError(null), 3000);
      return () => clearTimeout(timer);
    }
  }, [error, setError]);

  const handleCheckin = async () => {
    if (checkinStatus?.checkedToday || checkinAnimating) return;
    setCheckinAnimating(true);
    await checkin();
    setTimeout(() => setCheckinAnimating(false), 1500);
  };

  const handleRedeem = async () => {
    if (!redeemCodeValue.trim()) return;
    await redeemCode(redeemCodeValue.trim());
    const currentUser = useUserStore.getState().user;
    const currentError = useUserStore.getState().error;
    if (!currentError && currentUser?.vipLevel && currentUser.vipLevel > 0) {
      setRedeemSuccess(VIP_LEVEL_NAMES[currentUser.vipLevel] || 'VIP');
      setTimeout(() => setRedeemSuccess(null), 3000);
    }
    setShowRedeemModal(false);
    setRedeemCodeValue('');
  };

  const handleExchange = async () => {
    if (!user || user.points < exchangePointsValue) return;
    await exchangePoints(exchangePointsValue);
    setShowExchangeModal(false);
  };

  const vipLevel = vipStatus?.vipLevel || 0;
  const isVip = vipLevel > 0;
  const vipColors = VIP_LEVEL_COLORS[vipLevel] || VIP_LEVEL_COLORS[0];
  const vipName = isVip ? (VIP_LEVEL_NAMES[vipLevel] || vipStatus?.vipName || 'VIP') : '普通用户';

  const formatExpireTime = (time: string | undefined) => {
    if (!time) return '永久';
    try {
      return new Date(time).toLocaleDateString('zh-CN');
    } catch {
      return time;
    }
  };

  if (isLoading && !user) {
    return <IOSLoading fullScreen text="加载会员信息..." />;
  }

  return (
    <div className="min-h-screen pb-20" style={{ background: 'var(--color-background)' }}>
      <motion.header
        className="sticky top-0 z-40 glass-effect"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center px-4 py-3">
          <motion.button
            className="p-2 -ml-2 rounded-full"
            style={{ color: 'var(--color-text-primary)' }}
            onClick={() => navigate(-1)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ArrowLeft className="w-6 h-6" />
          </motion.button>
          <h1 className="ml-3 text-lg font-semibold" style={{ color: 'var(--color-text-primary)' }}>
            会员中心
          </h1>
        </div>
      </motion.header>

      <div className="p-4 space-y-5">
        <AnimatePresence>
          {error && (
            <motion.div
              className="p-3 rounded-xl text-sm"
              style={{
                background: 'var(--color-error-light, #FEF2F2)',
                color: 'var(--color-error, #EF4444)',
                border: '1px solid var(--color-error, #EF4444)',
              }}
              initial={{ opacity: 0, y: -10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -10 }}
            >
              {error}
            </motion.div>
          )}
          {redeemSuccess && (
            <motion.div
              className="p-3 rounded-xl text-sm font-medium text-center"
              style={{
                background: 'var(--color-success-light, #F0FDF4)',
                color: 'var(--color-success, #22C55E)',
                border: '1px solid var(--color-success, #22C55E)',
              }}
              initial={{ opacity: 0, scale: 0.9 }}
              animate={{ opacity: 1, scale: 1 }}
              exit={{ opacity: 0, scale: 0.9 }}
            >
              🎉 兑换成功！已升级为 {redeemSuccess}
            </motion.div>
          )}
        </AnimatePresence>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <div
            className="rounded-2xl p-5 shadow-lg relative overflow-hidden"
            style={{
              background: `linear-gradient(135deg, ${vipColors.from} 0%, ${vipColors.to} 100%)`,
            }}
          >
            <div
              className="absolute top-0 right-0 w-32 h-32 rounded-full opacity-20"
              style={{ background: 'white', transform: 'translate(30%, -30%)' }}
            />
            <div
              className="absolute bottom-0 left-0 w-24 h-24 rounded-full opacity-10"
              style={{ background: 'white', transform: 'translate(-30%, 30%)' }}
            />

            <div className="relative z-10 flex items-center justify-between">
              <div>
                <div className="flex items-center mb-2">
                  <Crown className="w-6 h-6 text-white mr-2" />
                  <h2 className="text-xl font-bold text-white">{vipName}</h2>
                </div>
                <p className="text-sm" style={{ color: 'rgba(255,255,255,0.8)' }}>
                  {isVip
                    ? `有效期至: ${formatExpireTime(vipStatus?.expireTime)}`
                    : '开通VIP享受专属特权'}
                </p>
                <p className="text-sm mt-1" style={{ color: 'rgba(255,255,255,0.7)' }}>
                  Lv.{user?.level || 1} · {user?.exp || 0} 经验
                </p>
              </div>
              <div
                className="w-16 h-16 rounded-full flex items-center justify-center"
                style={{ background: 'rgba(255,255,255,0.2)' }}
              >
                <Star className="w-8 h-8 text-white" />
              </div>
            </div>

            <div className="mt-4 relative z-10">
              <div className="flex items-center justify-between mb-1">
                <span className="text-xs text-white/70">经验值</span>
                <span className="text-xs text-white/70">
                  {user?.exp || 0}/{500 * (user?.level || 1)}
                </span>
              </div>
              <div
                className="w-full h-2 rounded-full overflow-hidden"
                style={{ background: 'rgba(255,255,255,0.2)' }}
              >
                <motion.div
                  className="h-full rounded-full"
                  style={{ background: 'white' }}
                  initial={{ width: 0 }}
                  animate={{
                    width: `${Math.min(100, ((user?.exp || 0) / (500 * (user?.level || 1))) * 100)}%`,
                  }}
                  transition={{ duration: 1, delay: 0.3 }}
                />
              </div>
            </div>

            {!isVip && (
              <motion.button
                className="mt-4 w-full py-3 rounded-xl font-semibold relative z-10"
                style={{ background: 'white', color: vipColors.from }}
                onClick={() => setShowRedeemModal(true)}
                whileHover={{ scale: 1.02 }}
                whileTap={{ scale: 0.98 }}
              >
                兑换激活码开通VIP
              </motion.button>
            )}
          </div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          <div className="grid grid-cols-3 gap-3">
            <div className="glass-effect rounded-2xl p-4 text-center shadow-sm">
              <TrendingUp className="w-6 h-6 mx-auto mb-2" style={{ color: 'var(--color-primary)' }} />
              <p className="text-xl font-bold" style={{ color: 'var(--color-text-primary)' }}>
                {user?.points ?? 0}
              </p>
              <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>积分</p>
            </div>
            <div className="glass-effect rounded-2xl p-4 text-center shadow-sm">
              <Calendar className="w-6 h-6 mx-auto mb-2" style={{ color: 'var(--color-success, #22C55E)' }} />
              <p className="text-xl font-bold" style={{ color: 'var(--color-text-primary)' }}>
                {checkinStatus?.streak ?? 0}
              </p>
              <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>连续签到</p>
            </div>
            <div className="glass-effect rounded-2xl p-4 text-center shadow-sm">
              <Star className="w-6 h-6 mx-auto mb-2" style={{ color: 'var(--color-warning, #F59E0B)' }} />
              <p className="text-xl font-bold" style={{ color: 'var(--color-text-primary)' }}>
                Lv.{user?.level ?? 1}
              </p>
              <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>等级</p>
            </div>
          </div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <motion.button
            className="w-full py-4 rounded-2xl font-semibold text-white shadow-lg relative overflow-hidden"
            style={{
              background: checkinStatus?.checkedToday
                ? 'var(--color-surface-light, #F3F4F6)'
                : `linear-gradient(135deg, var(--color-primary), var(--color-secondary))`,
              color: checkinStatus?.checkedToday ? 'var(--color-text-tertiary)' : 'white',
            }}
            onClick={handleCheckin}
            disabled={checkinStatus?.checkedToday || isLoading}
            whileHover={!checkinStatus?.checkedToday ? { scale: 1.02 } : {}}
            whileTap={!checkinStatus?.checkedToday ? { scale: 0.98 } : {}}
          >
            <div className="flex items-center justify-center space-x-2">
              {isLoading ? (
                <Loader2 className="w-5 h-5 animate-spin" />
              ) : checkinStatus?.checkedToday ? (
                <CheckCircle className="w-5 h-5" />
              ) : (
                <Calendar className="w-5 h-5" />
              )}
              <span>
                {checkinStatus?.checkedToday
                  ? `今日已签到 (连续${checkinStatus.streak}天)`
                  : '立即签到 +10积分'}
              </span>
            </div>
            <AnimatePresence>
              {checkinAnimating && (
                <motion.div
                  className="absolute inset-0 flex items-center justify-center"
                  style={{ background: 'rgba(255,255,255,0.3)' }}
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  exit={{ opacity: 0 }}
                >
                  <motion.span
                    className="text-2xl font-bold"
                    initial={{ y: 0, opacity: 1 }}
                    animate={{ y: -40, opacity: 0 }}
                    transition={{ duration: 1 }}
                  >
                    +10
                  </motion.span>
                </motion.div>
              )}
            </AnimatePresence>
          </motion.button>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.4 }}
        >
          <h2 className="text-lg font-semibold mb-3" style={{ color: 'var(--color-text-primary)' }}>
            每日任务
          </h2>
          <div className="space-y-3">
            {tasks.map((task, index) => (
              <motion.div
                key={task.taskId}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: 0.05 * index }}
              >
                <div className="glass-effect rounded-xl p-4 shadow-sm">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center">
                      <div
                        className="w-10 h-10 rounded-full flex items-center justify-center"
                        style={{
                          background: task.isCompleted
                            ? 'var(--color-success-light, #F0FDF4)'
                            : 'var(--color-surface-light, #F3F4F6)',
                        }}
                      >
                        {task.isCompleted ? (
                          <CheckCircle className="w-5 h-5" style={{ color: 'var(--color-success, #22C55E)' }} />
                        ) : (
                          <div
                            className="w-3 h-3 rounded-full"
                            style={{ background: 'var(--color-text-tertiary)' }}
                          />
                        )}
                      </div>
                      <div className="ml-3">
                        <h3 className="font-medium" style={{ color: 'var(--color-text-primary)' }}>
                          {task.title}
                        </h3>
                        <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>
                          +{task.points} 积分
                        </p>
                      </div>
                    </div>
                    {task.isCompleted && !task.isClaimed && (
                      <motion.button
                        className="px-4 py-2 rounded-lg text-sm font-medium text-white"
                        style={{ background: 'var(--color-primary)' }}
                        onClick={() => claimTaskPoints(task.taskId)}
                        whileHover={{ scale: 1.05 }}
                        whileTap={{ scale: 0.95 }}
                      >
                        领取
                      </motion.button>
                    )}
                    {task.isClaimed && (
                      <span className="text-sm font-medium" style={{ color: 'var(--color-success, #22C55E)' }}>
                        已领取
                      </span>
                    )}
                    {!task.isCompleted && (
                      <span className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>
                        未完成
                      </span>
                    )}
                  </div>
                </div>
              </motion.div>
            ))}
            {tasks.length === 0 && (
              <div className="glass-effect rounded-xl p-6 text-center shadow-sm">
                <p style={{ color: 'var(--color-text-tertiary)' }}>暂无任务</p>
              </div>
            )}
          </div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.5 }}
        >
          <h2 className="text-lg font-semibold mb-3" style={{ color: 'var(--color-text-primary)' }}>
            成就墙
          </h2>
          <div className="glass-effect rounded-2xl p-4 shadow-sm">
            <div className="grid grid-cols-4 gap-4">
              {achievements.map((achievement, index) => (
                <motion.div
                  key={achievement.achievementId}
                  className="text-center"
                  initial={{ opacity: 0, scale: 0.8 }}
                  animate={{ opacity: 1, scale: 1 }}
                  transition={{ delay: 0.05 * index }}
                  title={achievement.description}
                >
                  <div
                    className="w-12 h-12 rounded-full flex items-center justify-center mx-auto mb-2 text-2xl"
                    style={{
                      background: `linear-gradient(135deg, var(--color-primary-light), var(--color-secondary-light))`,
                    }}
                  >
                    {achievement.icon}
                  </div>
                  <p
                    className="text-xs font-medium truncate"
                    style={{ color: 'var(--color-text-primary)' }}
                  >
                    {achievement.title}
                  </p>
                </motion.div>
              ))}
              {achievements.length === 0 && (
                <div className="col-span-4 text-center py-4">
                  <p style={{ color: 'var(--color-text-tertiary)' }}>暂无成就</p>
                </div>
              )}
            </div>
          </div>
        </motion.div>

        <motion.div
          className="grid grid-cols-2 gap-3"
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.6 }}
        >
          <IOSButton
            variant="outline"
            size="lg"
            onClick={() => setShowRedeemModal(true)}
            icon={<Gift className="w-5 h-5" />}
          >
            兑换码
          </IOSButton>
          <IOSButton
            variant="outline"
            size="lg"
            onClick={() => setShowExchangeModal(true)}
            icon={<TrendingUp className="w-5 h-5" />}
          >
            积分兑换
          </IOSButton>
        </motion.div>
      </div>

      <IOSModal
        isOpen={showRedeemModal}
        onClose={() => setShowRedeemModal(false)}
        title="使用兑换码"
      >
        <div className="space-y-4">
          <p className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>
            输入VIP激活码，开通或续费会员
          </p>
          <IOSInput
            type="text"
            placeholder="请输入兑换码"
            value={redeemCodeValue}
            onChange={(e) => setRedeemCodeValue(e.target.value)}
            fullWidth
            size="lg"
          />
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowRedeemModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleRedeem}
              loading={isLoading}
              disabled={!redeemCodeValue.trim()}
            >
              兑换
            </IOSButton>
          </div>
        </div>
      </IOSModal>

      <IOSModal
        isOpen={showExchangeModal}
        onClose={() => setShowExchangeModal(false)}
        title="积分兑换经验"
      >
        <div className="space-y-4">
          <p className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>
            兑换比例: 1 积分 = 10 经验值
          </p>
          <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>
            当前积分: {user?.points ?? 0}
          </p>
          <div className="flex items-center justify-center space-x-4">
            <motion.button
              className="w-10 h-10 rounded-full flex items-center justify-center"
              style={{ background: 'var(--color-surface-light, #F3F4F6)' }}
              onClick={() => setExchangePointsValue(Math.max(10, exchangePointsValue - 10))}
              whileHover={{ scale: 1.1 }}
              whileTap={{ scale: 0.9 }}
            >
              -
            </motion.button>
            <div className="text-center">
              <p className="text-2xl font-bold" style={{ color: 'var(--color-text-primary)' }}>
                {exchangePointsValue}
              </p>
              <p className="text-sm" style={{ color: 'var(--color-text-tertiary)' }}>积分</p>
            </div>
            <motion.button
              className="w-10 h-10 rounded-full flex items-center justify-center"
              style={{ background: 'var(--color-surface-light, #F3F4F6)' }}
              onClick={() =>
                setExchangePointsValue(
                  Math.min(user?.points || 0, exchangePointsValue + 10)
                )
              }
              whileHover={{ scale: 1.1 }}
              whileTap={{ scale: 0.9 }}
            >
              +
            </motion.button>
          </div>
          <p className="text-center font-medium" style={{ color: 'var(--color-primary)' }}>
            = {exchangePointsValue * 10} 经验值
          </p>
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowExchangeModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleExchange}
              loading={isLoading}
              disabled={!user || user.points < exchangePointsValue}
            >
              确认兑换
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default MemberPage;
