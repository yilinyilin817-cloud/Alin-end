import React from 'react';
import { motion } from 'framer-motion';
import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';
import { Home, MessageCircle, Users, User, Settings } from 'lucide-react';

interface TabItem {
  id: string;
  label: string;
  icon: React.ReactNode;
  path: string;
}

interface IOSTabBarProps {
  activeTab: string;
  onTabChange: (tabId: string) => void;
  className?: string;
}

const defaultTabs: TabItem[] = [
  {
    id: 'home',
    label: '首页',
    icon: <Home className="w-6 h-6" />,
    path: '/',
  },
  {
    id: 'chat',
    label: '聊天',
    icon: <MessageCircle className="w-6 h-6" />,
    path: '/chat',
  },
  {
    id: 'characters',
    label: '角色',
    icon: <Users className="w-6 h-6" />,
    path: '/characters',
  },
  {
    id: 'member',
    label: '会员',
    icon: <User className="w-6 h-6" />,
    path: '/member',
  },
  {
    id: 'settings',
    label: '设置',
    icon: <Settings className="w-6 h-6" />,
    path: '/settings',
  },
];

const IOSTabBar: React.FC<IOSTabBarProps> = ({
  activeTab,
  onTabChange,
  className,
}) => {
  const containerClasses = twMerge(
    clsx(
      'fixed bottom-0 left-0 right-0 z-50 bg-white/80 backdrop-blur-lg border-t border-gray-100',
      className
    )
  );
  
  return (
    <motion.nav
      className={containerClasses}
      initial={{ y: 20, opacity: 0 }}
      animate={{ y: 0, opacity: 1 }}
      transition={{ type: 'spring', stiffness: 300, damping: 30 }}
    >
      <div className="flex items-center justify-around px-4 py-2">
        {defaultTabs.map((tab) => {
          const isActive = activeTab === tab.id;
          
          return (
            <motion.button
              key={tab.id}
              className={clsx(
                'flex flex-col items-center justify-center w-16 h-16 rounded-xl transition-colors duration-200',
                isActive
                  ? 'text-blue-500'
                  : 'text-gray-400 hover:text-gray-600'
              )}
              onClick={() => onTabChange(tab.id)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <motion.div
                animate={{
                  scale: isActive ? 1.1 : 1,
                }}
                transition={{ type: 'spring', stiffness: 400, damping: 17 }}
              >
                {tab.icon}
              </motion.div>
              
              <motion.span
                className="mt-1 text-xs font-medium"
                animate={{
                  color: isActive ? '#3B82F6' : '#9CA3AF',
                }}
                transition={{ duration: 0.2 }}
              >
                {tab.label}
              </motion.span>
              
              {isActive && (
                <motion.div
                  className="absolute bottom-0 w-8 h-0.5 bg-blue-500 rounded-full"
                  layoutId="activeTab"
                  transition={{ type: 'spring', stiffness: 400, damping: 30 }}
                />
              )}
            </motion.button>
          );
        })}
      </div>
    </motion.nav>
  );
};

export default IOSTabBar;