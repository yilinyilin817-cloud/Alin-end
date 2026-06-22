import React from 'react';
import { motion } from 'framer-motion';
import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';
import { ChevronLeft, Menu } from 'lucide-react';

interface IOSNavbarProps {
  title?: string;
  subtitle?: string;
  showBackButton?: boolean;
  showMenuButton?: boolean;
  onBack?: () => void;
  onMenu?: () => void;
  rightContent?: React.ReactNode;
  transparent?: boolean;
  className?: string;
}

const IOSNavbar: React.FC<IOSNavbarProps> = ({
  title,
  subtitle,
  showBackButton = false,
  showMenuButton = false,
  onBack,
  onMenu,
  rightContent,
  transparent = false,
  className,
}) => {
  const containerClasses = twMerge(
    clsx(
      'sticky top-0 z-40 flex items-center justify-between px-4 py-3',
      transparent
        ? 'bg-transparent'
        : 'bg-white/80 backdrop-blur-lg border-b border-gray-100',
      className
    )
  );
  
  return (
    <motion.header
      className={containerClasses}
      initial={{ y: -20, opacity: 0 }}
      animate={{ y: 0, opacity: 1 }}
      transition={{ type: 'spring', stiffness: 300, damping: 30 }}
    >
      <div className="flex items-center">
        {showBackButton && (
          <motion.button
            className="p-2 -ml-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100 transition-colors duration-200"
            onClick={onBack}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <ChevronLeft className="w-6 h-6" />
          </motion.button>
        )}
        
        {showMenuButton && (
          <motion.button
            className="p-2 -ml-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100 transition-colors duration-200"
            onClick={onMenu}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Menu className="w-6 h-6" />
          </motion.button>
        )}
        
        <div className="ml-3">
          {title && (
            <h1 className="text-lg font-semibold text-gray-900">
              {title}
            </h1>
          )}
          {subtitle && (
            <p className="text-sm text-gray-500">
              {subtitle}
            </p>
          )}
        </div>
      </div>
      
      {rightContent && (
        <div className="flex items-center">
          {rightContent}
        </div>
      )}
    </motion.header>
  );
};

export default IOSNavbar;