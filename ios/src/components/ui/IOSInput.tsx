import React, { useState } from 'react';
import { motion } from 'framer-motion';
import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';

interface IOSInputProps {
  type?: 'text' | 'email' | 'password' | 'number' | 'tel' | 'url' | 'search' | 'date';
  placeholder?: string;
  value?: string;
  onChange?: (e: React.ChangeEvent<HTMLInputElement>) => void;
  onFocus?: () => void;
  onBlur?: () => void;
  onKeyPress?: (e: React.KeyboardEvent<HTMLInputElement>) => void;
  disabled?: boolean;
  error?: string;
  label?: string;
  helperText?: string;
  icon?: React.ReactNode;
  rightIcon?: React.ReactNode;
  className?: string;
  inputClassName?: string;
  fullWidth?: boolean;
  size?: 'sm' | 'md' | 'lg';
}

const IOSInput: React.FC<IOSInputProps> = ({
  type = 'text',
  placeholder,
  value,
  onChange,
  onFocus,
  onBlur,
  onKeyPress,
  disabled = false,
  error,
  label,
  helperText,
  icon,
  rightIcon,
  className,
  inputClassName,
  fullWidth = false,
  size = 'md',
}) => {
  const [isFocused, setIsFocused] = useState(false);
  
  const baseClasses = 'relative rounded-xl bg-white border transition-all duration-200';
  
  const stateClasses = clsx(
    isFocused ? 'border-blue-500 ring-2 ring-blue-500/20' : 'border-gray-300',
    error ? 'border-red-500 ring-2 ring-red-500/20' : '',
    disabled ? 'bg-gray-50 opacity-50 cursor-not-allowed' : ''
  );
  
  const sizeClasses = {
    sm: 'px-3 py-2 text-sm',
    md: 'px-4 py-3 text-base',
    lg: 'px-5 py-4 text-lg',
  };
  
  const containerClasses = twMerge(
    clsx(
      baseClasses,
      stateClasses,
      sizeClasses[size],
      fullWidth ? 'w-full' : '',
      className
    )
  );
  
  const inputClasses = twMerge(
    clsx(
      'w-full bg-transparent outline-none text-gray-900 placeholder-gray-400',
      icon ? 'pl-10' : '',
      rightIcon ? 'pr-10' : '',
      inputClassName
    )
  );
  
  return (
    <div className={fullWidth ? 'w-full' : ''}>
      {label && (
        <label className="block text-sm font-medium text-gray-700 mb-1">
          {label}
        </label>
      )}
      
      <motion.div
        className={containerClasses}
        animate={{
          scale: isFocused ? 1.01 : 1,
        }}
        transition={{ type: 'spring', stiffness: 400, damping: 17 }}
      >
        {icon && (
          <div className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400">
            {icon}
          </div>
        )}
        
        <input
          type={type}
          placeholder={placeholder}
          value={value}
          onChange={onChange}
          onFocus={() => {
            setIsFocused(true);
            onFocus?.();
          }}
          onBlur={() => {
            setIsFocused(false);
            onBlur?.();
          }}
          onKeyPress={onKeyPress}
          disabled={disabled}
          className={inputClasses}
        />
        
        {rightIcon && (
          <div className="absolute right-3 top-1/2 transform -translate-y-1/2 text-gray-400">
            {rightIcon}
          </div>
        )}
      </motion.div>
      
      {(error || helperText) && (
        <motion.p
          className={clsx(
            'mt-1 text-sm',
            error ? 'text-red-500' : 'text-gray-500'
          )}
          initial={{ opacity: 0, y: -5 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.2 }}
        >
          {error || helperText}
        </motion.p>
      )}
    </div>
  );
};

export default IOSInput;