import { useRef, useCallback, useEffect } from 'react';

interface TiltOptions {
  maxTilt?: number;
  spotlightSize?: number;
  spotlightColor?: string;
  scale?: number;
}

export function useTilt(options: TiltOptions = {}) {
  const {
    maxTilt = 8,
    spotlightSize = 400,
    spotlightColor = 'rgba(168, 85, 247, 0.1)',
    scale = 1.02,
  } = options;

  const cardRef = useRef<HTMLDivElement>(null);
  const spotlightRef = useRef<HTMLDivElement>(null);
  const frameRef = useRef<number>(0);

  const handleMouseMove = useCallback(
    (e: React.MouseEvent<HTMLDivElement>) => {
      if (frameRef.current) cancelAnimationFrame(frameRef.current);

      frameRef.current = requestAnimationFrame(() => {
        const el = cardRef.current;
        if (!el) return;

        const rect = el.getBoundingClientRect();
        const x = (e.clientX - rect.left) / rect.width;
        const y = (e.clientY - rect.top) / rect.height;

        const tiltX = (x - 0.5) * maxTilt;
        const tiltY = (y - 0.5) * -maxTilt;

        el.style.transform = `perspective(1000px) rotateY(${tiltX}deg) rotateX(${tiltY}deg) scale(${scale})`;

        if (spotlightRef.current) {
          const spotX = e.clientX - rect.left;
          const spotY = e.clientY - rect.top;
          spotlightRef.current.style.background = `radial-gradient(${spotlightSize}px circle at ${spotX}px ${spotY}px, ${spotlightColor}, transparent 60%)`;
          spotlightRef.current.style.opacity = '1';
        }
      });
    },
    [maxTilt, spotlightSize, spotlightColor, scale]
  );

  const handleMouseLeave = useCallback(() => {
    if (frameRef.current) cancelAnimationFrame(frameRef.current);

    const el = cardRef.current;
    if (el) {
      el.style.transform = 'perspective(1000px) rotateY(0) rotateX(0) scale(1)';
    }

    if (spotlightRef.current) {
      spotlightRef.current.style.opacity = '0';
    }
  }, []);

  useEffect(() => {
    return () => {
      if (frameRef.current) cancelAnimationFrame(frameRef.current);
    };
  }, []);

  return {
    cardRef,
    spotlightRef,
    handleMouseMove,
    handleMouseLeave,
  };
}
