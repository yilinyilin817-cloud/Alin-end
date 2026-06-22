import React from 'react';
import { motion } from 'framer-motion';
import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';

interface IOSLoadingProps {
  size?: 'sm' | 'md' | 'lg' | 'xl';
  color?: 'primary' | 'secondary' | 'white' | 'gray';
  text?: string;
  fullScreen?: boolean;
  className?: string;
}

const IOSLoading: React.FC<IOSLoadingProps> = ({
  size = 'md',
  color = 'primary',
  text,
  fullScreen = false,
  className,
}) => {
  const sizeClasses = {
    sm: 'w-5 h-5',
    md: 'w-8 h-8',
    lg: 'w-12 h-12',
    xl: 'w-16 h-16',
  };
  
  const colorClasses = {
    primary: 'text-blue-500',
    secondary: 'text-gray-500',
    white: 'text-white',
    gray: 'text-gray-400',
  };
  
  const containerClasses = twMerge(
    clsx(
      'flex flex-col items-center justify-center',
      fullScreen ? 'fixed inset-0 z-50 bg-white/80 backdrop-blur-sm' : '',
      className
    )
  );
  
  const spinnerClasses = twMerge(
    clsx(
      'animate-spin rounded-full border-2 border-current border-t-transparent',
      sizeClasses[size],
      colorClasses[color]
    )
  );
  
  return (
    <div className={containerClasses}>
      <motion.div
        className={spinnerClasses}
        animate={{ rotate: 360 }}
        transition={{ duration: 1, repeat: Infinity, ease: 'linear' }}
      />
      
      {text && (
        <motion.p
          className={clsx(
            'mt-3 text-sm font-medium',
            colorClasses[color]
          )}
          initial={{ opacity: 0, y: 5 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          {text}
        </motion.p>
      )}
    </div>
  );
};

export default IOSLoading;