import { useEffect, useRef, useCallback } from 'react';

interface Particle {
  x: number;
  y: number;
  size: number;
  opacity: number;
  vx: number;
  vy: number;
  twinklePhase: number;
  color: string;
  type: 'star' | 'meteor';
  life?: number;
  maxLife?: number;
}

const COLORS = [
  'rgba(200, 210, 255, ',  // 蓝白
  'rgba(168, 85, 247, ',   // 紫色
  'rgba(59, 130, 246, ',   // 蓝色
  'rgba(16, 185, 129, ',   // 绿色
  'rgba(251, 146, 60, ',   // 橙色
  'rgba(236, 72, 153, ',   // 粉色
];

export default function StarField() {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const animationRef = useRef<number>(0);
  const particlesRef = useRef<Particle[]>([]);

  const createParticle = useCallback((canvas: HTMLCanvasElement, type: 'star' | 'meteor' = 'star'): Particle => {
    const color = COLORS[Math.floor(Math.random() * COLORS.length)];
    
    if (type === 'meteor') {
      return {
        x: Math.random() * canvas.width,
        y: -20,
        size: Math.random() * 2 + 1,
        opacity: 1,
        vx: (Math.random() - 0.5) * 3,
        vy: Math.random() * 6 + 4,
        twinklePhase: 0,
        color,
        type: 'meteor',
        life: 120,
        maxLife: 120,
      };
    }
    
    return {
      x: Math.random() * canvas.width,
      y: Math.random() * canvas.height,
      size: Math.random() * 2 + 0.5,
      opacity: Math.random() * 0.7 + 0.3,
      vx: (Math.random() - 0.5) * 0.15,
      vy: (Math.random() - 0.5) * 0.15,
      twinklePhase: Math.random() * Math.PI * 2,
      color,
      type: 'star',
    };
  }, []);

  const drawNebula = (ctx: CanvasRenderingContext2D, width: number, height: number, time: number) => {
    const gradient = ctx.createRadialGradient(
      width * 0.3 + Math.sin(time * 0.0002) * 50,
      height * 0.4,
      0,
      width * 0.3,
      height * 0.4,
      300
    );
    gradient.addColorStop(0, 'rgba(168, 85, 247, 0.03)');
    gradient.addColorStop(0.5, 'rgba(59, 130, 246, 0.02)');
    gradient.addColorStop(1, 'rgba(0, 0, 0, 0)');
    ctx.fillStyle = gradient;
    ctx.fillRect(0, 0, width, height);

    const gradient2 = ctx.createRadialGradient(
      width * 0.7 + Math.cos(time * 0.00015) * 30,
      height * 0.6,
      0,
      width * 0.7,
      height * 0.6,
      250
    );
    gradient2.addColorStop(0, 'rgba(236, 72, 153, 0.025)');
    gradient2.addColorStop(0.5, 'rgba(168, 85, 247, 0.015)');
    gradient2.addColorStop(1, 'rgba(0, 0, 0, 0)');
    ctx.fillStyle = gradient2;
    ctx.fillRect(0, 0, width, height);
  };

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;

    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const resize = () => {
      canvas.width = window.innerWidth;
      canvas.height = window.innerHeight;
      initParticles();
    };

    const initParticles = () => {
      const count = Math.floor((canvas.width * canvas.height) / 8000);
      particlesRef.current = Array.from({ length: count }, () => 
        createParticle(canvas, 'star')
      );
    };

    const draw = (time: number) => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);

      drawNebula(ctx, canvas.width, canvas.height, time);

      particlesRef.current = particlesRef.current.filter(p => {
        if (p.type === 'meteor') {
          p.x += p.vx;
          p.y += p.vy;
          p.life = (p.life || 120) - 1;
          p.opacity = Math.min(1, (p.life || 0) / 30);
          
          if (p.life !== undefined && p.life <= 0) return false;
          if (p.y > canvas.height + 20) return false;

          const gradient = ctx.createLinearGradient(
            p.x, p.y,
            p.x - p.vx * 15, p.y - p.vy * 15
          );
          gradient.addColorStop(0, `rgba(255, 255, 255, ${p.opacity})`);
          gradient.addColorStop(1, 'rgba(168, 85, 247, 0)');
          ctx.beginPath();
          ctx.moveTo(p.x, p.y);
          ctx.lineTo(p.x - p.vx * 15, p.y - p.vy * 15);
          ctx.strokeStyle = gradient;
          ctx.lineWidth = p.size * 1.5;
          ctx.stroke();

          ctx.beginPath();
          ctx.arc(p.x, p.y, p.size * 1.5, 0, Math.PI * 2);
          ctx.fillStyle = `rgba(255, 255, 255, ${p.opacity})`;
          ctx.fill();

          return true;
        }

        p.vx += (Math.random() - 0.5) * 0.015;
        p.vy += (Math.random() - 0.5) * 0.015;

        p.x += p.vx;
        p.y += p.vy;

        p.vx *= 0.98;
        p.vy *= 0.98;

        if (p.x < -20) p.x = canvas.width + 20;
        if (p.x > canvas.width + 20) p.x = -20;
        if (p.y < -20) p.y = canvas.height + 20;
        if (p.y > canvas.height + 20) p.y = -20;

        const twinkle = Math.sin(time * 0.002 + p.twinklePhase) * 0.3 + 0.7;
        const alpha = p.opacity * twinkle;

        if (p.size > 1) {
          const glowSize = p.size * 4;
          const gradient = ctx.createRadialGradient(p.x, p.y, 0, p.x, p.y, glowSize);
          gradient.addColorStop(0, p.color + (alpha * 0.4) + ')');
          gradient.addColorStop(0.3, p.color + (alpha * 0.15) + ')');
          gradient.addColorStop(1, p.color + '0)');
          ctx.beginPath();
          ctx.arc(p.x, p.y, glowSize, 0, Math.PI * 2);
          ctx.fillStyle = gradient;
          ctx.fill();
        }

        ctx.beginPath();
        ctx.arc(p.x, p.y, p.size, 0, Math.PI * 2);
        ctx.fillStyle = p.color + alpha + ')';
        ctx.fill();

        return true;
      });

      const activeParticles = particlesRef.current.filter(p => p.type === 'star');
      const maxConnections = 5;
      
      for (let i = 0; i < activeParticles.length; i++) {
        const p1 = activeParticles[i];
        let connections = 0;
        
        for (let j = i + 1; j < activeParticles.length && connections < maxConnections; j++) {
          const p2 = activeParticles[j];
          
          const dx = p1.x - p2.x;
          const dy = p1.y - p2.y;
          const dist = Math.sqrt(dx * dx + dy * dy);

          if (dist < 120) {
            const alpha = (120 - dist) / 120 * 0.1;
            
            const gradient = ctx.createLinearGradient(p1.x, p1.y, p2.x, p2.y);
            gradient.addColorStop(0, p1.color + alpha + ')');
            gradient.addColorStop(1, p2.color + alpha + ')');
            
            ctx.beginPath();
            ctx.moveTo(p1.x, p1.y);
            ctx.lineTo(p2.x, p2.y);
            ctx.strokeStyle = gradient;
            ctx.lineWidth = 0.6;
            ctx.stroke();
            connections++;
          }
        }
      }

      if (Math.random() > 0.995 && particlesRef.current.length < 300) {
        particlesRef.current.push(createParticle(canvas, 'star'));
      }

      if (Math.random() > 0.9985) {
        particlesRef.current.push(createParticle(canvas, 'meteor'));
      }

      animationRef.current = requestAnimationFrame(draw);
    };

    resize();
    animationRef.current = requestAnimationFrame(draw);

    window.addEventListener('resize', resize);

    return () => {
      window.removeEventListener('resize', resize);
      cancelAnimationFrame(animationRef.current);
    };
  }, [createParticle]);

  return (
    <canvas
      ref={canvasRef}
      className="fixed inset-0 pointer-events-none z-0"
      aria-hidden="true"
    />
  );
}
