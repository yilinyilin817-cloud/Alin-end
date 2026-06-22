import { useRef, useCallback } from 'react';
import { useInView } from '@/hooks/useInView';
import { useTilt } from '@/hooks/useTilt';
import { Download as DownloadIcon, Key, Smartphone, Shield, Zap } from 'lucide-react';

function RippleButton({ children, className, ...props }: React.AnchorHTMLAttributes<HTMLAnchorElement> & { children: React.ReactNode }) {
  const btnRef = useRef<HTMLAnchorElement>(null);

  const handleClick = useCallback((e: React.MouseEvent<HTMLAnchorElement>) => {
    const btn = btnRef.current;
    if (!btn) return;

    const rect = btn.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    const size = Math.max(rect.width, rect.height) * 2;

    const ripple = document.createElement('span');
    ripple.className = 'ripple-effect';
    ripple.style.width = ripple.style.height = `${size}px`;
    ripple.style.left = `${x - size / 2}px`;
    ripple.style.top = `${y - size / 2}px`;

    btn.appendChild(ripple);
    setTimeout(() => ripple.remove(), 600);

    if (props.onClick) props.onClick(e);
  }, [props.onClick]);

  return (
    <a ref={btnRef} {...props} onClick={handleClick} className={`${className} btn-ripple`}>
      {children}
    </a>
  );
}

function InfoCard({ icon: Icon, title, desc, color }: { icon: React.ElementType; title: string; desc: string; color: string }) {
  const { cardRef, spotlightRef, handleMouseMove, handleMouseLeave } = useTilt({
    maxTilt: 6,
    spotlightSize: 300,
    spotlightColor: 'rgba(168, 85, 247, 0.1)',
  });

  return (
    <div
      ref={cardRef}
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      className="relative glass glass-light-edge glass-interactive rounded-xl p-5 text-center"
      style={{ transition: 'transform 0.15s ease-out, background 0.5s, border-color 0.5s, box-shadow 0.5s' }}
    >
      <div
        ref={spotlightRef}
        className="absolute inset-0 rounded-xl pointer-events-none opacity-0 transition-opacity duration-300"
        style={{ zIndex: 3 }}
      />
      <Icon className={`w-6 h-6 ${color} mx-auto mb-3`} />
      <p className="text-sm font-medium text-white mb-1">{title}</p>
      <p className="text-xs text-slate-500">{desc}</p>
    </div>
  );
}

export default function Download() {
  const { ref, isInView } = useInView(0.15);

  return (
    <section id="download" className="relative py-24 sm:py-32 overflow-hidden">
      <div className="absolute inset-0">
        <div className="absolute top-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-pink/20 to-transparent" />
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[600px] bg-neon-pink/5 rounded-full blur-3xl" />
      </div>

      <div
        ref={ref}
        className={`relative max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 text-center transition-all duration-700 ${
          isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
        }`}
      >
        <span className="inline-block text-xs font-medium text-neon-pink tracking-widest uppercase mb-4">
          立即体验
        </span>
        <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
          开启你的
          <span className="gradient-text"> AI 陪伴</span>
          之旅
        </h2>
        <p className="text-slate-500 mb-10 max-w-xl mx-auto">
          下载最新版 Alin，体验情感深化与智能陪伴的全新方式
        </p>

        <div className="flex flex-col items-center gap-6 mb-12">
          <RippleButton
            href="https://rqsd.lanzoue.com/it6KX3qfix4f"
            target="_blank"
            rel="noopener noreferrer"
            className="group relative inline-flex items-center gap-3 px-10 py-5 rounded-2xl bg-gradient-to-r from-neon-purple via-neon-pink to-neon-cyan text-white font-bold text-lg shadow-2xl shadow-neon-purple/30 hover:shadow-neon-purple/50 transition-all hover:scale-105"
          >
            <DownloadIcon className="w-6 h-6" />
            下载 Alin v4.4
            <div className="absolute inset-0 rounded-2xl bg-gradient-to-r from-neon-purple via-neon-pink to-neon-cyan opacity-0 group-hover:opacity-100 blur-xl transition-opacity duration-500 -z-10" />
          </RippleButton>

          <div className="inline-flex items-center gap-2 glass glass-subtle rounded-full px-4 py-2">
            <Key className="w-3.5 h-3.5 text-neon-amber" />
            <span className="text-sm text-slate-400">
              下载密码: <span className="text-white font-mono font-semibold">ebcb</span>
            </span>
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <InfoCard icon={Smartphone} title="多平台支持" desc="Android / iOS / HarmonyOS" color="text-neon-purple" />
          <InfoCard icon={Shield} title="安全可靠" desc="AES/GCM 端对端加密" color="text-neon-cyan" />
          <InfoCard icon={Zap} title="极速体验" desc="0.8s 启动 · 50ms 响应" color="text-neon-amber" />
        </div>
      </div>
    </section>
  );
}
