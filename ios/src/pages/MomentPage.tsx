import React, { useState, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { 
  ArrowLeft, Heart, MessageCircle, Share2, MoreVertical,
  Image, Send, Sparkles, Plus, Camera
} from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import { useChatStore } from '../stores/chatStore';
import { useUserStore } from '../stores/userStore';

interface Moment {
  id: string;
  userId: string;
  userName: string;
  userAvatar: string;
  content: string;
  images?: string[];
  likes: string[];
  comments: Comment[];
  createdAt: string;
  isAI?: boolean;
}

interface Comment {
  id: string;
  userId: string;
  userName: string;
  content: string;
  createdAt: string;
  replyTo?: string;
}

const MOMENTS_STORAGE_KEY = 'moments_data';

const getDefaultMoments = (characterName?: string, nickname?: string): Moment[] => [
  {
    id: '1',
    userId: 'ai',
    userName: characterName || 'AI伴侣',
    userAvatar: characterName?.charAt(0) || 'A',
    content: '今天天气真好，阳光明媚的~ 你们今天过得怎么样呢？',
    likes: ['user1'],
    comments: [
      { id: 'c1', userId: 'user1', userName: '用户', content: '今天也很开心！', createdAt: '10分钟前' }
    ],
    createdAt: '2小时前',
    isAI: true,
  },
  {
    id: '2',
    userId: 'user',
    userName: nickname || '用户',
    userAvatar: nickname?.charAt(0) || 'U',
    content: '和AI伴侣聊了一下午，感觉好治愈~',
    likes: [],
    comments: [],
    createdAt: '5小时前',
  },
  {
    id: '3',
    userId: 'ai',
    userName: characterName || 'AI伴侣',
    userAvatar: characterName?.charAt(0) || 'A',
    content: '今天学了一首新诗，分享给大家：\n\n"春水初生，春林初盛，春风十里，不如你。"\n\n——冯唐《三十六大》',
    likes: ['user1', 'user2'],
    comments: [
      { id: 'c2', userId: 'user1', userName: '用户', content: '好美的诗~', createdAt: '1小时前' },
      { id: 'c3', userId: 'ai', userName: characterName || 'AI', content: '谢谢喜欢！', createdAt: '30分钟前', replyTo: '用户' },
    ],
    createdAt: '昨天',
    isAI: true,
  },
];

const loadMoments = (characterName?: string, nickname?: string): Moment[] => {
  try {
    const stored = localStorage.getItem(MOMENTS_STORAGE_KEY);
    if (stored) {
      const parsed = JSON.parse(stored);
      if (Array.isArray(parsed) && parsed.length > 0) {
        return parsed;
      }
    }
  } catch {
    // ignore parse errors
  }
  return getDefaultMoments(characterName, nickname);
};

const saveMoments = (moments: Moment[]) => {
  try {
    localStorage.setItem(MOMENTS_STORAGE_KEY, JSON.stringify(moments));
  } catch {
    // ignore storage errors
  }
};

const MomentPage: React.FC = () => {
  const navigate = useNavigate();
  const { currentCharacter } = useChatStore();
  const { user } = useUserStore();
  
  const [moments, setMoments] = useState<Moment[]>(() => 
    loadMoments(currentCharacter?.name, user?.nickname)
  );
  
  useEffect(() => {
    saveMoments(moments);
  }, [moments]);
  
  const [showPostModal, setShowPostModal] = useState(false);
  const [newPostContent, setNewPostContent] = useState('');
  const [showCommentModal, setShowCommentModal] = useState(false);
  const [currentMomentId, setCurrentMomentId] = useState<string | null>(null);
  const [newComment, setNewComment] = useState('');
  
  const handleLike = (momentId: string) => {
    setMoments(prev => prev.map(moment => {
      if (moment.id === momentId) {
        const isLiked = moment.likes.includes('user');
        return {
          ...moment,
          likes: isLiked 
            ? moment.likes.filter(id => id !== 'user')
            : [...moment.likes, 'user']
        };
      }
      return moment;
    }));
  };
  
  const handleComment = () => {
    if (currentMomentId) {
      setShowCommentModal(true);
    }
  };
  
  const handleSubmitComment = () => {
    if (!newComment.trim() || !currentMomentId) return;
    
    const comment: Comment = {
      id: `c${Date.now()}`,
      userId: 'user',
      userName: user?.nickname || '用户',
      content: newComment.trim(),
      createdAt: '刚刚',
    };
    
    setMoments(prev => prev.map(moment => {
      if (moment.id === currentMomentId) {
        return {
          ...moment,
          comments: [...moment.comments, comment]
        };
      }
      return moment;
    }));
    
    setNewComment('');
    setShowCommentModal(false);
  };
  
  const handlePost = () => {
    if (!newPostContent.trim()) return;
    
    const newMoment: Moment = {
      id: `m${Date.now()}`,
      userId: 'user',
      userName: user?.nickname || '用户',
      userAvatar: user?.nickname.charAt(0) || 'U',
      content: newPostContent.trim(),
      likes: [],
      comments: [],
      createdAt: '刚刚',
    };
    
    setMoments(prev => [newMoment, ...prev]);
    setNewPostContent('');
    setShowPostModal(false);
  };
  
  const handleGenerateAIMoment = () => {
    const aiContents = [
      '今天读了一本很有趣的书，想和大家分享一些感悟...',
      '刚刚看到窗外的夕阳好美，忍不住想记录下来~',
      '突然想到一个问题：如果可以穿越时空，你最想去哪个时代？',
      '今天尝试做了一道新菜，虽然有点失败，但过程很有趣！',
      '分享一个今天的小心情：世界那么大，能遇见你们真好~',
    ];
    
    const randomContent = aiContents[Math.floor(Math.random() * aiContents.length)];
    
    const aiMoment: Moment = {
      id: `m${Date.now()}`,
      userId: 'ai',
      userName: currentCharacter?.name || 'AI伴侣',
      userAvatar: currentCharacter?.name.charAt(0) || 'A',
      content: randomContent,
      likes: [],
      comments: [],
      createdAt: '刚刚',
      isAI: true,
    };
    
    setMoments(prev => [aiMoment, ...prev]);
  };
  
  return (
    <div className="min-h-screen pb-20" style={{ backgroundColor: 'var(--color-background)' }}>
      {/* 顶部导航栏 */}
      <motion.header
        className="sticky top-0 z-40 backdrop-blur-lg"
        style={{ 
          backgroundColor: 'color-mix(in srgb, var(--color-surface) 80%, transparent)',
          borderBottom: '1px solid var(--color-surface-light)'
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
              朋友圈
            </h1>
          </div>
          
          <div className="flex items-center space-x-2">
            <motion.button
              className="p-2 rounded-full hover:bg-black/5"
              style={{ color: 'var(--color-primary)' }}
              onClick={handleGenerateAIMoment}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
              title="AI生成动态"
            >
              <Sparkles className="w-5 h-5" />
            </motion.button>
            
            <motion.button
              className="p-2 rounded-full hover:bg-black/5"
              style={{ color: 'var(--color-secondary)' }}
              onClick={() => setShowPostModal(true)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <Plus className="w-5 h-5" />
            </motion.button>
          </div>
        </div>
      </motion.header>
      
      {/* 头部背景 */}
      <motion.div
        className="relative h-48"
        style={{ background: `linear-gradient(to bottom right, var(--color-secondary), var(--color-primary))` }}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
      >
        <div className="absolute bottom-4 left-4 flex items-end">
          <div className="w-20 h-20 rounded-full flex items-center justify-center shadow-lg" style={{ backgroundColor: 'var(--color-surface)' }}>
            <span className="text-3xl font-bold" style={{ color: 'var(--color-primary)' }}>
              {user?.nickname.charAt(0) || 'U'}
            </span>
          </div>
          <div className="ml-3 mb-2">
            <h2 className="text-xl font-bold" style={{ color: 'var(--color-text-inverse)' }}>{user?.nickname || '用户'}</h2>
            <p className="text-sm" style={{ color: 'var(--color-primary-light)' }}>Lv.{user?.level || 1}</p>
          </div>
        </div>
      </motion.div>
      
      {/* 动态列表 */}
      <div className="p-4 space-y-4">
        {moments.map((moment, index) => (
          <motion.div
            key={moment.id}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: index * 0.1 }}
          >
            <IOSCard variant="elevated" padding="lg" rounded="xl">
              <div className="flex items-start mb-3">
                <div className="w-12 h-12 rounded-full flex items-center justify-center" style={{ 
                  background: moment.isAI 
                    ? 'linear-gradient(to bottom right, var(--color-tertiary), var(--color-primary))' 
                    : 'linear-gradient(to bottom right, var(--color-secondary), var(--color-primary))'
                }}>
                  <span className="text-lg font-bold" style={{ color: 'var(--color-text-inverse)' }}>
                    {moment.userAvatar}
                  </span>
                </div>
                
                <div className="ml-3 flex-1">
                  <h3 className="font-semibold" style={{ color: 'var(--color-text-primary)' }}>{moment.userName}</h3>
                  <p className="text-xs" style={{ color: 'var(--color-text-tertiary)' }}>{moment.createdAt}</p>
                </div>
                
                <motion.button
                  className="p-1 rounded-full"
                  style={{ color: 'var(--color-text-tertiary)' }}
                  whileHover={{ scale: 1.1 }}
                  whileTap={{ scale: 0.9 }}
                >
                  <MoreVertical className="w-5 h-5" />
                </motion.button>
              </div>
              
              <p className="whitespace-pre-wrap mb-4" style={{ color: 'var(--color-text-secondary)' }}>{moment.content}</p>
              
              {moment.images && moment.images.length > 0 && (
                <div className="grid grid-cols-3 gap-2 mb-4">
                  {moment.images.map((img, imgIndex) => (
                    <div key={imgIndex} className="aspect-square rounded-lg" style={{ backgroundColor: 'var(--color-surface-light)' }} />
                  ))}
                </div>
              )}
              
              {/* 点赞和评论 */}
              <div className="flex items-center justify-between pt-3" style={{ borderTop: '1px solid var(--color-surface-light)' }}>
                <div className="flex items-center space-x-4">
                  <motion.button
                    className="flex items-center space-x-1"
                    style={{ color: moment.likes.includes('user') ? 'var(--color-error)' : 'var(--color-text-tertiary)' }}
                    onClick={() => handleLike(moment.id)}
                    whileHover={{ scale: 1.1 }}
                    whileTap={{ scale: 0.9 }}
                  >
                    <Heart className="w-5 h-5" fill={moment.likes.includes('user') ? 'currentColor' : 'none'} />
                    <span className="text-sm">{moment.likes.length}</span>
                  </motion.button>
                  
                  <motion.button
                    className="flex items-center space-x-1"
                    style={{ color: 'var(--color-text-tertiary)' }}
                    onClick={() => {
                      setCurrentMomentId(moment.id);
                      setShowCommentModal(true);
                    }}
                    whileHover={{ scale: 1.1 }}
                    whileTap={{ scale: 0.9 }}
                  >
                    <MessageCircle className="w-5 h-5" />
                    <span className="text-sm">{moment.comments.length}</span>
                  </motion.button>
                  
                  <motion.button
                    className="flex items-center space-x-1"
                    style={{ color: 'var(--color-text-tertiary)' }}
                    whileHover={{ scale: 1.1 }}
                    whileTap={{ scale: 0.9 }}
                  >
                    <Share2 className="w-5 h-5" />
                  </motion.button>
                </div>
              </div>
              
              {/* 评论列表 */}
              {moment.comments.length > 0 && (
                <div className="mt-3 pt-3 space-y-2" style={{ borderTop: '1px solid var(--color-surface-light)' }}>
                  {moment.comments.map((comment) => (
                    <div key={comment.id} className="flex items-start">
                      <span className="font-medium text-sm" style={{ color: 'var(--color-primary)' }}>
                        {comment.userName}
                      </span>
                      {comment.replyTo && (
                        <span className="text-sm mx-1" style={{ color: 'var(--color-text-tertiary)' }}>
                          回复 {comment.replyTo}
                        </span>
                      )}
                      <span className="text-sm" style={{ color: 'var(--color-text-secondary)' }}>
                        ：{comment.content}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </IOSCard>
          </motion.div>
        ))}
      </div>
      
      {/* 发布动态模态框 */}
      <IOSModal
        isOpen={showPostModal}
        onClose={() => setShowPostModal(false)}
        title="发布动态"
      >
        <div className="space-y-4">
          <textarea
            className="w-full h-32 p-3 rounded-xl resize-none focus:outline-none focus:ring-2"
            style={{ 
              border: '1px solid var(--color-surface-light)',
              backgroundColor: 'var(--color-surface)',
              color: 'var(--color-text-primary)',
              '--tw-ring-color': 'var(--color-primary)'
            } as React.CSSProperties}
            placeholder="分享你的想法..."
            value={newPostContent}
            onChange={(e) => setNewPostContent(e.target.value)}
          />
          
          <div className="flex items-center space-x-2">
            <motion.button
              className="p-2 rounded-full hover:bg-black/5"
              style={{ color: 'var(--color-text-tertiary)' }}
              whileHover={{ scale: 1.1 }}
              whileTap={{ scale: 0.9 }}
            >
              <Camera className="w-5 h-5" />
            </motion.button>
            <motion.button
              className="p-2 rounded-full hover:bg-black/5"
              style={{ color: 'var(--color-text-tertiary)' }}
              whileHover={{ scale: 1.1 }}
              whileTap={{ scale: 0.9 }}
            >
              <Image className="w-5 h-5" />
            </motion.button>
          </div>
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowPostModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handlePost}
              icon={<Send className="w-5 h-5" />}
            >
              发布
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      {/* 评论模态框 */}
      <IOSModal
        isOpen={showCommentModal}
        onClose={() => setShowCommentModal(false)}
        title="评论"
      >
        <div className="space-y-4">
          <IOSInput
            type="text"
            placeholder="写下你的评论..."
            value={newComment}
            onChange={(e) => setNewComment(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowCommentModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleSubmitComment}
              icon={<Send className="w-5 h-5" />}
            >
              发送
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default MomentPage;
