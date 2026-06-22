import React from 'react';
import { motion } from 'framer-motion';
import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';

interface IOSSwitchProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  disabled?: boolean;
  size?: 'sm' | 'md' | 'lg';
  label?: string;
  className?: string;
}

const IOSSwitch: React.FC<IOSSwitchProps> = ({
  checked,
  onChange,
  disabled = false,
  size = 'md',
  label,
  className,
}) => {
  const sizeClasses = {
    sm: 'w-10 h-6',
    md: 'w-12 h-7',
    lg: 'w-14 h-8',
  };
  
  const thumbSizeClasses = {
    sm: 'w-5 h-5',
    md: 'w-6 h-6',
    lg: 'w-7 h-7',
  };
  
  const thumbTranslateClasses = {
    sm: 'translate-x-4',
    md: 'translate-x-5',
    lg: 'translate-x-6',
  };
  
  const trackClasses = twMerge(
    clsx(
      'relative inline-flex items-center rounded-full transition-colors duration-200 ease-in-out',
      sizeClasses[size],
      checked ? 'bg-blue-500' : 'bg-gray-300',
      disabled ? 'opacity-50 cursor-not-allowed' : 'cursor-pointer',
      className
    )
  );
  
  const thumbClasses = twMerge(
    clsx(
      'inline-block rounded-full bg-white shadow-lg transform transition-transform duration-200 ease-in-out',
      thumbSizeClasses[size],
      checked ? thumbTranslateClasses[size] : 'translate-x-0.5'
    )
  );
  
  return (
    <div className="flex items-center">
      <motion.button
        type="button"
        role="switch"
        aria-checked={checked}
        disabled={disabled}
        className={trackClasses}
        onClick={() => !disabled && onChange(!checked)}
        whileTap={{ scale: disabled ? 1 : 0.95 }}
      >
        <motion.span
          className={thumbClasses}
          layout
          transition={{ type: 'spring', stiffness: 500, damping: 30 }}
        />
      </motion.button>
      
      {label && (
        <span className={clsx(
          'ml-3 text-sm font-medium',
          disabled ? 'text-gray-400' : 'text-gray-700'
        )}>
          {label}
        </span>
      )}
    </div>
  );
};

export default IOSSwitch;