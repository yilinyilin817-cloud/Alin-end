import { useRef, useCallback } from 'react';
import { ArrowDown, Download, Shield, Zap, Heart, Sparkles, Bot } from 'lucide-react';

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
        <div className="absolute top-[15%] left-[10%] w-[500px] h-[500px] bg-neon-purple/8 rounded-full blur-3xl animate-float" />
        <div className="absolute bottom-[20%] right-[15%] w-[400px] h-[400px] bg-neon-pink/8 rounded-full blur-3xl animate-float-slow" />
        <div className="absolute top-[60%] left-[60%] w-[350px] h-[350px] bg-neon-cyan/5 rounded-full blur-3xl animate-float-delay" />
        <div className="absolute top-[30%] right-[30%] w-[250px] h-[250px] bg-neon-amber/5 rounded-full blur-3xl animate-float-delay" />
        <div className="absolute top-[40%] left-[40%] w-[200px] h-[200px] bg-neon-green/5 rounded-full blur-3xl animate-float" />
      </div>

      <div className="relative z-10 max-w-6xl mx-auto px-4 sm:px-6 text-center pt-24 pb-16">
        <div className="inline-flex items-center gap-2.5 glass glass-subtle glass-light-edge rounded-full px-5 py-2.5 mb-10 animate-fade-in-up">
          <span className="w-2.5 h-2.5 rounded-full bg-gradient-to-r from-green-400 to-emerald-400 animate-pulse shadow-lg shadow-green-400/30" />
          <span className="text-sm text-slate-300 font-medium">v4.5 全新发布</span>
          <Sparkles className="w-4 h-4 text-neon-amber" />
          <span className="text-xs text-slate-500">智能进化新纪元</span>
        </div>

        <div className="relative mb-8">
          <h1 className="font-display font-black text-6xl sm:text-7xl md:text-8xl lg:text-9xl animate-fade-in-up animate-delay-100">
            <span className="relative inline-block">
              <span className="gradient-text">Alin</span>
              <span className="absolute -top-4 -right-8 text-3xl sm:text-4xl md:text-5xl text-neon-purple/60 animate-bounce">
                ✨
              </span>
            </span>
          </h1>
          <div className="absolute -bottom-4 left-1/2 -translate-x-1/2 w-3/4 h-2 bg-gradient-to-r from-neon-purple/20 via-neon-pink/30 to-neon-cyan/20 blur-xl" />
        </div>

        <p className="text-2xl sm:text-3xl md:text-4xl lg:text-5xl text-slate-200 font-light mb-6 animate-fade-in-up animate-delay-200">
          AI 智能助手
        </p>

        <p className="text-base sm:text-lg md:text-xl text-slate-400 max-w-2xl mx-auto mb-12 animate-fade-in-up animate-delay-300 text-balance leading-relaxed">
          智能长期记忆、多端同步、主题商店 ——
          <br className="hidden sm:block" />
          不只是工具，更是懂你的伙伴。
        </p>

        <div className="flex flex-col sm:flex-row items-center justify-center gap-4 mb-16 animate-fade-in-up animate-delay-400">
          <RippleLink
            href="https://rqsd.lanzoue.com/it6KX3qfix4f"
            target="_blank"
            rel="noopener noreferrer"
            className="group relative inline-flex items-center gap-4 px-9 py-4.5 rounded-full text-lg font-semibold text-white overflow-hidden"
            style={{
              background: 'linear-gradient(135deg, #a855f7 0%, #ec4899 50%, #06b6d4 100%)',
              boxShadow: '0 10px 40px rgba(168, 85, 247, 0.4), 0 0 0 1px rgba(255, 255, 255, 0.1) inset',
              transition: 'all 0.4s cubic-bezier(0.4, 0, 0.2, 1)',
            }}
          >
            <div className="relative z-10 flex items-center gap-4">
              <div className="relative">
                <Download className="w-6 h-6" />
                <div className="absolute inset-0 bg-white/20 rounded-full blur-md opacity-0 group-hover:opacity-100 transition-opacity" />
              </div>
              立即下载 v4.5
            </div>
            <div className="absolute inset-0 bg-gradient-to-r from-neon-purple via-neon-pink to-neon-cyan opacity-0 group-hover:opacity-100 blur-xl transition-opacity duration-500" />
            <div className="absolute inset-0 bg-gradient-to-r from-white/0 via-white/10 to-white/0 -translate-x-full group-hover:translate-x-full transition-transform duration-700" />
            <div className="absolute -bottom-8 left-1/2 -translate-x-1/2 text-xs text-white/70 whitespace-nowrap">
              提取密码: ebcb
            </div>
          </RippleLink>
          
          <a
            href="#features"
            className="group inline-flex items-center gap-2 px-7 py-4 rounded-full glass glass-subtle glass-light-edge text-slate-300 hover:text-white transition-all text-sm sm:text-base"
          >
            探索功能
            <ArrowDown className="w-5 h-5 animate-bounce group-hover:text-neon-purple transition-colors" />
          </a>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-6 sm:gap-10 animate-fade-in-up animate-delay-500">
          <div className="group flex flex-col items-center gap-3 p-4 rounded-2xl glass-subtle hover:glass transition-all duration-300 hover:-translate-y-1">
            <div className="relative">
              <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-neon-pink/20 to-neon-purple/20 flex items-center justify-center group-hover:from-neon-pink/30 group-hover:to-neon-purple/30 transition-all">
                <Heart className="w-6 h-6 text-neon-pink" />
              </div>
              <div className="absolute inset-0 bg-neon-pink/20 rounded-xl blur-xl opacity-0 group-hover:opacity-100 transition-opacity" />
            </div>
            <span className="text-sm text-slate-400 group-hover:text-white transition-colors">情感深化</span>
          </div>
          
          <div className="group flex flex-col items-center gap-3 p-4 rounded-2xl glass-subtle hover:glass transition-all duration-300 hover:-translate-y-1">
            <div className="relative">
              <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-neon-cyan/20 to-blue-500/20 flex items-center justify-center group-hover:from-neon-cyan/30 group-hover:to-blue-500/30 transition-all">
                <Shield className="w-6 h-6 text-neon-cyan" />
              </div>
              <div className="absolute inset-0 bg-neon-cyan/20 rounded-xl blur-xl opacity-0 group-hover:opacity-100 transition-opacity" />
            </div>
            <span className="text-sm text-slate-400 group-hover:text-white transition-colors">端对端加密</span>
          </div>
          
          <div className="group flex flex-col items-center gap-3 p-4 rounded-2xl glass-subtle hover:glass transition-all duration-300 hover:-translate-y-1">
            <div className="relative">
              <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-neon-amber/20 to-orange-500/20 flex items-center justify-center group-hover:from-neon-amber/30 group-hover:to-orange-500/30 transition-all">
                <Zap className="w-6 h-6 text-neon-amber" />
              </div>
              <div className="absolute inset-0 bg-neon-amber/20 rounded-xl blur-xl opacity-0 group-hover:opacity-100 transition-opacity" />
            </div>
            <span className="text-sm text-slate-400 group-hover:text-white transition-colors">极速响应</span>
          </div>
          
          <div className="group flex flex-col items-center gap-3 p-4 rounded-2xl glass-subtle hover:glass transition-all duration-300 hover:-translate-y-1">
            <div className="relative">
              <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-neon-purple/20 to-violet-500/20 flex items-center justify-center group-hover:from-neon-purple/30 group-hover:to-violet-500/30 transition-all">
                <Bot className="w-6 h-6 text-neon-purple" />
              </div>
              <div className="absolute inset-0 bg-neon-purple/20 rounded-xl blur-xl opacity-0 group-hover:opacity-100 transition-opacity" />
            </div>
            <span className="text-sm text-slate-400 group-hover:text-white transition-colors">智能记忆</span>
          </div>
        </div>
      </div>

      <div className="absolute bottom-8 left-1/2 -translate-x-1/2 animate-bounce">
        <div className="relative">
          <ArrowDown className="w-6 h-6 text-slate-600" />
          <div className="absolute inset-0 text-neon-purple blur-lg opacity-50">
            <ArrowDown className="w-6 h-6" />
          </div>
        </div>
      </div>
    </section>
  );
}
