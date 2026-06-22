import React from 'react';
import { motion } from 'framer-motion';
import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';

interface IOSCardProps {
  children: React.ReactNode;
  variant?: 'default' | 'elevated' | 'outlined' | 'filled';
  padding?: 'none' | 'sm' | 'md' | 'lg';
  rounded?: 'none' | 'sm' | 'md' | 'lg' | 'xl' | '2xl' | '3xl';
  className?: string;
  onClick?: () => void;
  hoverable?: boolean;
  pressable?: boolean;
}

const IOSCard: React.FC<IOSCardProps> = ({
  children,
  variant = 'default',
  padding = 'md',
  rounded = 'xl',
  className,
  onClick,
  hoverable = false,
  pressable = false,
}) => {
  const baseClasses = 'bg-white';
  
  const variantClasses = {
    default: 'shadow-sm',
    elevated: 'shadow-md',
    outlined: 'border border-gray-200',
    filled: 'bg-gray-50',
  };
  
  const paddingClasses = {
    none: '',
    sm: 'p-3',
    md: 'p-4',
    lg: 'p-6',
  };
  
  const roundedClasses = {
    none: 'rounded-none',
    sm: 'rounded-sm',
    md: 'rounded-md',
    lg: 'rounded-lg',
    xl: 'rounded-xl',
    '2xl': 'rounded-2xl',
    '3xl': 'rounded-3xl',
  };
  
  const interactiveClasses = clsx(
    hoverable && 'hover:shadow-md transition-shadow duration-200',
    pressable && 'cursor-pointer active:scale-[0.98] transition-transform duration-100',
    onClick && 'cursor-pointer'
  );
  
  const classes = twMerge(
    clsx(
      baseClasses,
      variantClasses[variant],
      paddingClasses[padding],
      roundedClasses[rounded],
      interactiveClasses,
      className
    )
  );
  
  return (
    <motion.div
      className={classes}
      onClick={onClick}
      whileHover={hoverable ? { scale: 1.01 } : undefined}
      whileTap={pressable ? { scale: 0.99 } : undefined}
      transition={{ type: 'spring', stiffness: 400, damping: 17 }}
    >
      {children}
    </motion.div>
  );
};

export default IOSCard;