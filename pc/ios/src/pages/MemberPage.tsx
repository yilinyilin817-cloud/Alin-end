import React, { useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  ArrowLeft, 
  Crown, 
  Star, 
  Gift, 
  CheckCircle, 
  Calendar,
  TrendingUp,
  Award
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import IOSLoading from '../components/ui/IOSLoading';
import { useUserStore } from '../stores/userStore';

const MemberPage: React.FC = () => {
  const navigate = useNavigate();
  const { 
    user, 
    vipStatus, 
    tasks, 
    achievements, 
    checkinStatus, 
    pointsInfo,
    isLoading,
    error,
    fetchUserProfile,
    fetchDailyTasks,
    fetchAchievements,
    checkin,
    claimTaskPoints,
    exchangePoints,
    redeemCode,
  } = useUserStore();
  
  const [showRedeemModal, setShowRedeemModal] = useState(false);
  const [redeemCodeValue, setRedeemCodeValue] = useState('');
  const [showExchangeModal, setShowExchangeModal] = useState(false);
  const [exchangePointsValue, setExchangePointsValue] = useState(10);
  
  useEffect(() => {
    fetchUserProfile();
    fetchDailyTasks();
    fetchAchievements();
  }, [fetchUserProfile, fetchDailyTasks, fetchAchievements]);
  
  const handleRedeem = async () => {
    if (!redeemCodeValue.trim()) return;
    
    await redeemCode(redeemCodeValue.trim());
    setShowRedeemModal(false);
    setRedeemCodeValue('');
  };
  
  const handleExchange = async () => {
    await exchangePoints(exchangePointsValue);
    setShowExchangeModal(false);
  };
  
  const isVip = (vipStatus?.vipLevel || 0) > 0;
  
  if (isLoading && !user) {
    return <IOSLoading fullScreen text="加载会员信息..." />;
  }
  
  return (
    <div className="min-h-screen bg-gray-50 pb-20">
      {/* 顶部导航栏 */}
      <motion.header
        className="sticky top-0 z-40 bg-white/80 backdrop-blur-lg border-b border-gray-100"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center px-4 py-3">
          <motion.button
            className="p-2 -ml-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100"
            onClick={() => navigate(-1)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ArrowLeft className="w-6 h-6" />
          </motion.button>
          
          <h1 className="ml-3 text-lg font-semibold text-gray-900">
            会员中心
          </h1>
        </div>
      </motion.header>
      
      <div className="p-4 space-y-6">
        {error && (
          <motion.div
            className="p-3 bg-red-50 border border-red-200 rounded-xl text-red-600 text-sm"
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
          >
            {error}
          </motion.div>
        )}
        
        {/* VIP卡片 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <IOSCard
            variant="elevated"
            padding="lg"
            rounded="2xl"
            className="bg-gradient-to-br from-yellow-400 to-orange-500"
          >
            <div className="flex items-center justify-between">
              <div>
                <div className="flex items-center mb-2">
                  <Crown className="w-6 h-6 text-white mr-2" />
                  <h2 className="text-xl font-bold text-white">
                    {isVip ? vipStatus?.vipName || 'VIP会员' : '普通用户'}
                  </h2>
                </div>
                <p className="text-yellow-100 text-sm">
                  {isVip 
                    ? `有效期至: ${vipStatus?.expireTime || '永久'}`
                    : '开通VIP享受专属特权'
                  }
                </p>
                <p className="text-yellow-100 text-sm mt-1">
                  Lv.{user?.level || 0} · {user?.points || 0} 积分
                </p>
              </div>
              
              <div className="w-16 h-16 bg-white/20 rounded-full flex items-center justify-center">
                <Star className="w-8 h-8 text-white" />
              </div>
            </div>
            
            {!isVip && (
              <motion.button
                className="mt-4 w-full py-3 bg-white text-orange-500 rounded-xl font-semibold"
                whileHover={{ scale: 1.02 }}
                whileTap={{ scale: 0.98 }}
              >
                立即开通VIP
              </motion.button>
            )}
          </IOSCard>
        </motion.div>
        
        {/* 积分信息 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          <div className="grid grid-cols-2 gap-4">
            <IOSCard variant="elevated" padding="md" rounded="xl">
              <div className="text-center">
                <TrendingUp className="w-8 h-8 text-blue-500 mx-auto mb-2" />
                <p className="text-2xl font-bold text-gray-900">
                  {user?.points || 0}
                </p>
                <p className="text-sm text-gray-500">当前积分</p>
              </div>
            </IOSCard>
            
            <IOSCard variant="elevated" padding="md" rounded="xl">
              <div className="text-center">
                <Calendar className="w-8 h-8 text-green-500 mx-auto mb-2" />
                <p className="text-2xl font-bold text-gray-900">
                  {checkinStatus?.streak || 0}
                </p>
                <p className="text-sm text-gray-500">连续签到</p>
              </div>
            </IOSCard>
          </div>
        </motion.div>
        
        {/* 签到按钮 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <IOSButton
            variant={checkinStatus?.checkedToday ? 'secondary' : 'primary'}
            size="lg"
            fullWidth
            onClick={checkin}
            disabled={checkinStatus?.checkedToday || isLoading}
            icon={<CheckCircle className="w-5 h-5" />}
          >
            {checkinStatus?.checkedToday ? '今日已签到' : '立即签到'}
          </IOSButton>
        </motion.div>
        
        {/* 每日任务 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.4 }}
        >
          <h2 className="text-lg font-semibold text-gray-900 mb-4">
            每日任务
          </h2>
          
          <div className="space-y-3">
            {tasks.map((task, index) => (
              <motion.div
                key={task.taskId}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: 0.1 * index }}
              >
                <IOSCard variant="default" padding="md" rounded="xl">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center">
                      <div className={`w-10 h-10 rounded-full flex items-center justify-center ${
                        task.isCompleted ? 'bg-green-100' : 'bg-gray-100'
                      }`}>
                        {task.isCompleted ? (
                          <CheckCircle className="w-5 h-5 text-green-500" />
                        ) : (
                          <div className="w-3 h-3 bg-gray-400 rounded-full" />
                        )}
                      </div>
                      
                      <div className="ml-3">
                        <h3 className="font-medium text-gray-900">
                          {task.title}
                        </h3>
                        <p className="text-sm text-gray-500">
                          +{task.points} 积分
                        </p>
                      </div>
                    </div>
                    
                    {task.isCompleted && !task.isClaimed && (
                      <motion.button
                        className="px-4 py-2 bg-blue-500 text-white rounded-lg text-sm font-medium"
                        onClick={() => claimTaskPoints(task.taskId)}
                        whileHover={{ scale: 1.05 }}
                        whileTap={{ scale: 0.95 }}
                      >
                        领取
                      </motion.button>
                    )}
                    
                    {task.isClaimed && (
                      <span className="text-sm text-green-500 font-medium">
                        已领取
                      </span>
                    )}
                  </div>
                </IOSCard>
              </motion.div>
            ))}
            
            {tasks.length === 0 && (
              <IOSCard variant="filled" padding="lg" rounded="xl">
                <div className="text-center py-4">
                  <p className="text-gray-500">暂无任务</p>
                </div>
              </IOSCard>
            )}
          </div>
        </motion.div>
        
        {/* 成就墙 */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.5 }}
        >
          <h2 className="text-lg font-semibold text-gray-900 mb-4">
            成就墙
          </h2>
          
          <IOSCard variant="elevated" padding="lg" rounded="2xl">
            <div className="grid grid-cols-4 gap-4">
              {achievements.map((achievement, index) => (
                <motion.div
                  key={achievement.achievementId}
                  className="text-center"
                  initial={{ opacity: 0, scale: 0.8 }}
                  animate={{ opacity: 1, scale: 1 }}
                  transition={{ delay: 0.1 * index }}
                >
                  <div className="w-12 h-12 bg-gradient-to-br from-yellow-400 to-orange-500 rounded-full flex items-center justify-center mx-auto mb-2">
                    <Award className="w-6 h-6 text-white" />
                  </div>
                  <p className="text-xs font-medium text-gray-900 truncate">
                    {achievement.title}
                  </p>
                </motion.div>
              ))}
              
              {achievements.length === 0 && (
                <div className="col-span-4 text-center py-4">
                  <p className="text-gray-500">暂无成就</p>
                </div>
              )}
            </div>
          </IOSCard>
        </motion.div>
        
        {/* 操作按钮 */}
        <motion.div
          className="grid grid-cols-2 gap-4"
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
      
      {/* 兑换码模态框 */}
      <IOSModal
        isOpen={showRedeemModal}
        onClose={() => setShowRedeemModal(false)}
        title="使用兑换码"
      >
        <div className="space-y-4">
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
            >
              兑换
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      {/* 积分兑换模态框 */}
      <IOSModal
        isOpen={showExchangeModal}
        onClose={() => setShowExchangeModal(false)}
        title="积分兑换经验"
      >
        <div className="space-y-4">
          <p className="text-gray-600">
            兑换比例: 1 积分 = 10 经验
          </p>
          
          <div className="flex items-center justify-center space-x-4">
            <motion.button
              className="w-10 h-10 bg-gray-100 rounded-full flex items-center justify-center"
              onClick={() => setExchangePointsValue(Math.max(10, exchangePointsValue - 10))}
              whileHover={{ scale: 1.1 }}
              whileTap={{ scale: 0.9 }}
            >
              -
            </motion.button>
            
            <div className="text-center">
              <p className="text-2xl font-bold text-gray-900">
                {exchangePointsValue}
              </p>
              <p className="text-sm text-gray-500">积分</p>
            </div>
            
            <motion.button
              className="w-10 h-10 bg-gray-100 rounded-full flex items-center justify-center"
              onClick={() => setExchangePointsValue(exchangePointsValue + 10)}
              whileHover={{ scale: 1.1 }}
              whileTap={{ scale: 0.9 }}
            >
              +
            </motion.button>
          </div>
          
          <p className="text-center text-blue-500 font-medium">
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