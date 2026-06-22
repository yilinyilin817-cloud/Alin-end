import { useRef, useCallback } from 'react';
import { useInView } from '@/hooks/useInView';
import { useTilt } from '@/hooks/useTilt';
import { Download as DownloadIcon, Key, Smartphone, Shield, Zap, ArrowRight, Sparkles } from 'lucide-react';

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
    ripple.style.background = 'rgba(255, 255, 255, 0.3)';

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

function InfoCard({ icon: Icon, title, desc, color, gradient }: { icon: React.ElementType; title: string; desc: string; color: string; gradient: string }) {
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
      className="relative glass glass-light-edge glass-interactive rounded-2xl p-6 text-center group hover:-translate-y-2 transition-all duration-300"
      style={{ transition: 'transform 0.15s ease-out, background 0.5s, border-color 0.5s, box-shadow 0.5s' }}
    >
      <div
        ref={spotlightRef}
        className="absolute inset-0 rounded-2xl pointer-events-none opacity-0 transition-opacity duration-300"
        style={{ zIndex: 3 }}
      />
      <div className={`w-12 h-12 rounded-xl bg-gradient-to-br ${gradient} flex items-center justify-center mx-auto mb-4 group-hover:scale-110 transition-transform duration-300`}>
        <Icon className={`w-6 h-6 ${color}`} />
      </div>
      <p className="text-base font-semibold text-white mb-2">{title}</p>
      <p className="text-sm text-slate-500">{desc}</p>
      <div className={`absolute inset-0 rounded-2xl bg-gradient-to-br ${gradient} opacity-0 group-hover:opacity-[0.02] transition-opacity duration-500`} />
    </div>
  );
}

export default function Download() {
  const { ref, isInView } = useInView(0.15);

  return (
    <section id="download" className="relative py-24 sm:py-32 overflow-hidden">
      <div className="absolute inset-0">
        <div className="absolute top-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-pink/30 to-transparent" />
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[700px] h-[700px] bg-gradient-to-br from-neon-pink/8 via-neon-purple/5 to-neon-cyan/5 rounded-full blur-3xl" />
      </div>

      <div
        ref={ref}
        className={`relative max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 text-center transition-all duration-700 ${
          isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
        }`}
      >
        <span className="inline-flex items-center gap-2 text-xs font-semibold text-neon-pink tracking-[0.2em] uppercase mb-4">
          <span className="w-1.5 h-1.5 rounded-full bg-neon-pink animate-pulse" />
          Download
        </span>
        <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
          开启你的
          <span className="gradient-text"> AI 陪伴</span>
          之旅
        </h2>
        <p className="text-lg text-slate-500 mb-12 max-w-xl mx-auto">
          下载最新版 Alin v4.5，体验智能进化与全场景陪伴的全新方式
        </p>

        <div className="relative mb-12">
          <div className="absolute -inset-4 bg-gradient-to-r from-neon-purple/20 via-neon-pink/20 to-neon-cyan/20 rounded-3xl blur-2xl opacity-50" />
          
          <div className="relative glass glass-light-edge glass-texture rounded-3xl p-8 sm:p-12 glow-purple">
            <div className="relative mb-8">
              <div className="w-24 h-24 mx-auto rounded-3xl bg-gradient-to-br from-neon-purple via-neon-pink to-neon-cyan flex items-center justify-center relative">
                <div className="absolute inset-0 bg-gradient-to-br from-neon-purple via-neon-pink to-neon-cyan rounded-3xl blur-xl opacity-50 animate-pulse" />
                <DownloadIcon className="w-10 h-10 text-white relative z-10" />
              </div>
            </div>

            <RippleButton
              href="https://rqsd.lanzoue.com/it6KX3qfix4f"
              target="_blank"
              rel="noopener noreferrer"
              className="group relative inline-flex items-center justify-center gap-4 w-full sm:w-auto px-10 py-5 rounded-2xl text-lg font-bold text-white overflow-hidden mb-6"
              style={{
                background: 'linear-gradient(135deg, #a855f7 0%, #ec4899 50%, #06b6d4 100%)',
                boxShadow: '0 15px 50px rgba(168, 85, 247, 0.4), 0 0 0 1px rgba(255, 255, 255, 0.1) inset',
                transition: 'all 0.4s cubic-bezier(0.4, 0, 0.2, 1)',
              }}
            >
              <div className="relative z-10 flex items-center gap-4">
                <div className="relative">
                  <DownloadIcon className="w-6 h-6" />
                  <div className="absolute inset-0 bg-white/20 rounded-full blur-md opacity-0 group-hover:opacity-100 transition-opacity" />
                </div>
                下载 Alin v4.5
                <ArrowRight className="w-5 h-5 opacity-0 -translate-x-4 group-hover:opacity-100 group-hover:translate-x-0 transition-all duration-300" />
              </div>
              <div className="absolute inset-0 bg-gradient-to-r from-neon-purple via-neon-pink to-neon-cyan opacity-0 group-hover:opacity-100 blur-xl transition-opacity duration-500" />
              <div className="absolute inset-0 bg-gradient-to-r from-white/0 via-white/20 to-white/0 -translate-x-full group-hover:translate-x-full transition-transform duration-700" />
            </RippleButton>

            <div className="inline-flex items-center gap-3 glass glass-subtle rounded-full px-6 py-3">
              <Key className="w-4 h-4 text-neon-amber" />
              <span className="text-sm text-slate-400">
                下载密码: <span className="text-white font-mono font-bold text-lg">ebcb</span>
              </span>
            </div>
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 sm:gap-6">
          <InfoCard 
            icon={Smartphone} 
            title="多平台支持" 
            desc="Android / iOS / HarmonyOS" 
            color="text-neon-purple"
            gradient="from-purple-500/20 to-violet-500/20"
          />
          <InfoCard 
            icon={Shield} 
            title="安全可靠" 
            desc="AES/GCM 端对端加密" 
            color="text-neon-cyan"
            gradient="from-cyan-500/20 to-blue-500/20"
          />
          <InfoCard 
            icon={Zap} 
            title="极速体验" 
            desc="启动速度提升 40%" 
            color="text-neon-amber"
            gradient="from-amber-500/20 to-orange-500/20"
          />
        </div>

        <div className="mt-12 inline-flex items-center gap-2 text-sm text-slate-600">
          <Sparkles className="w-4 h-4 text-neon-purple" />
          <span>更新时间：2026年5月28日</span>
        </div>
      </div>
    </section>
  );
}
