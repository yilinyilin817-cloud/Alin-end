import { useRef, useCallback } from 'react';
import { ArrowDown, Download, Shield, Zap, Heart } from 'lucide-react';

function RippleLink({ children, className, ...props }: React.AnchorHTMLAttributes<HTMLAnchorElement> & { children: React.ReactNode }) {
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

export default function Hero() {
  return (
    <section className="relative min-h-screen flex items-center justify-center overflow-hidden">
      <div className="absolute inset-0">
        <div className="absolute top-1/4 left-1/4 w-96 h-96 bg-neon-purple/10 rounded-full blur-3xl animate-float" />
        <div className="absolute bottom-1/4 right-1/4 w-80 h-80 bg-neon-pink/10 rounded-full blur-3xl animate-float-slow" />
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[600px] bg-neon-cyan/5 rounded-full blur-3xl animate-float-delay" />
      </div>

      <div className="relative z-10 max-w-5xl mx-auto px-4 sm:px-6 text-center pt-24 pb-16">
        <div className="inline-flex items-center gap-2 glass glass-subtle glass-light-edge rounded-full px-4 py-1.5 mb-8 animate-fade-in-up">
          <span className="w-2 h-2 rounded-full bg-green-400 animate-pulse" />
          <span className="text-xs sm:text-sm text-slate-400">v4.4 已发布 · 情感深化与智能陪伴新纪元</span>
        </div>

        <h1 className="font-display font-black text-5xl sm:text-6xl md:text-7xl lg:text-8xl mb-6 animate-fade-in-up animate-delay-100">
          <span className="gradient-text">Alin</span>
        </h1>

        <p className="text-xl sm:text-2xl md:text-3xl text-slate-300 font-light mb-4 animate-fade-in-up animate-delay-200">
          AI 智能助手
        </p>

        <p className="text-base sm:text-lg text-slate-500 max-w-2xl mx-auto mb-10 animate-fade-in-up animate-delay-300 text-balance">
          重新定义人与 AI 的关系。情感深化、情景剧本、生活助手、语音陪伴——
          <br className="hidden sm:block" />
          不只是工具，更是懂你的伙伴。
        </p>

        <div className="flex flex-col sm:flex-row items-center justify-center gap-4 mb-12 animate-fade-in-up animate-delay-400">
          <RippleLink
            href="https://rqsd.lanzoue.com/it6KX3qfix4f"
            target="_blank"
            rel="noopener noreferrer"
            className="group relative inline-flex items-center gap-3 px-8 py-4 rounded-full bg-gradient-to-r from-neon-purple via-neon-pink to-neon-cyan text-white font-semibold text-lg shadow-lg shadow-neon-purple/25 hover:shadow-neon-purple/40 transition-all hover:scale-105"
          >
            <Download className="w-5 h-5" />
            立即下载 v4.4
            <span className="absolute -bottom-8 left-1/2 -translate-x-1/2 text-xs text-slate-500 whitespace-nowrap">
              密码: ebcb
            </span>
          </RippleLink>
          <a
            href="#features"
            className="inline-flex items-center gap-2 px-6 py-3.5 rounded-full glass glass-subtle glass-light-edge text-slate-300 hover:text-white transition-all text-sm sm:text-base"
          >
            探索功能
            <ArrowDown className="w-4 h-4 animate-bounce" />
          </a>
        </div>

        <div className="flex flex-wrap justify-center gap-6 sm:gap-10 animate-fade-in-up animate-delay-500">
          <div className="flex items-center gap-2 text-slate-500">
            <Heart className="w-4 h-4 text-neon-pink" />
            <span className="text-sm">情感深化</span>
          </div>
          <div className="flex items-center gap-2 text-slate-500">
            <Shield className="w-4 h-4 text-neon-cyan" />
            <span className="text-sm">端对端加密</span>
          </div>
          <div className="flex items-center gap-2 text-slate-500">
            <Zap className="w-4 h-4 text-neon-amber" />
            <span className="text-sm">极速响应</span>
          </div>
        </div>
      </div>

      <div className="absolute bottom-8 left-1/2 -translate-x-1/2 animate-bounce">
        <ArrowDown className="w-5 h-5 text-slate-600" />
      </div>
    </section>
  );
}
