import { useEffect, useState, useRef, useCallback } from 'react';
import { useInView } from '@/hooks/useInView';
import { useTilt } from '@/hooks/useTilt';
import { TrendingUp, TrendingDown, Smartphone, Apple, Shield } from 'lucide-react';

interface StatProps {
  label: string;
  value: number;
  suffix: string;
  sublabel: string;
  icon: React.ElementType;
  color: string;
  bgGradient: string;
  delay: number;
  isInView: boolean;
  isPositive: boolean;
}

function AnimatedStat({ label, value, suffix, sublabel, icon: Icon, color, bgGradient, delay, isInView, isPositive }: StatProps) {
  const [current, setCurrent] = useState(0);
  const [displayValue, setDisplayValue] = useState('0');
  const { cardRef, spotlightRef, handleMouseMove, handleMouseLeave } = useTilt({
    maxTilt: 8,
    spotlightSize: 350,
    spotlightColor: 'rgba(168, 85, 247, 0.12)',
  });

  useEffect(() => {
    if (!isInView) return;

    const timer = setTimeout(() => {
      const duration = 2000;
      const steps = 80;
      const increment = value / steps;
      let step = 0;

      const interval = setInterval(() => {
        step++;
        const newValue = Math.min(Math.round(increment * step), value);
        setCurrent(newValue);
        setDisplayValue(newValue.toString());
        
        if (step >= steps) {
          clearInterval(interval);
          setDisplayValue(value.toString());
        }
      }, duration / steps);

      return () => clearInterval(interval);
    }, delay);

    return () => clearTimeout(timer);
  }, [isInView, value, delay]);

  return (
    <div
      className={`text-center transition-all duration-700 ${
        isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
      }`}
      style={{ transitionDelay: `${delay}ms` }}
    >
      <div
        ref={cardRef}
        onMouseMove={handleMouseMove}
        onMouseLeave={handleMouseLeave}
        className="relative glass glass-light-edge glass-interactive rounded-2xl p-6 group hover:-translate-y-2 transition-all duration-500"
        style={{ transition: 'transform 0.15s ease-out, background 0.5s, border-color 0.5s, box-shadow 0.5s' }}
      >
        <div
          ref={spotlightRef}
          className="absolute inset-0 rounded-2xl pointer-events-none opacity-0 transition-opacity duration-300"
          style={{ zIndex: 3 }}
        />

        <div className={`w-12 h-12 rounded-xl bg-gradient-to-br ${bgGradient} flex items-center justify-center mx-auto mb-4 group-hover:scale-110 transition-transform duration-300`}>
          {isPositive ? (
            <TrendingUp className={`w-6 h-6 ${color}`} />
          ) : (
            <TrendingDown className={`w-6 h-6 ${color}`} />
          )}
        </div>

        <p className="text-xs text-slate-500 uppercase tracking-wider mb-2">{label}</p>
        <div className="flex items-baseline justify-center gap-1 mb-1">
          {suffix === '%' && value > 0 && !isPositive && (
            <span className={`text-2xl sm:text-3xl font-bold ${color}`}>-</span>
          )}
          {suffix === '%' && value > 0 && isPositive && (
            <span className={`text-2xl sm:text-3xl font-bold ${color}`}>+</span>
          )}
          <span className={`font-display font-black text-3xl sm:text-4xl lg:text-5xl ${color}`}>
            {displayValue}
          </span>
          <span className={`text-lg font-semibold ${color}`}>{suffix}</span>
        </div>
        <p className="text-xs text-slate-600">{sublabel}</p>

        <div className={`absolute inset-0 rounded-2xl bg-gradient-to-br ${bgGradient} opacity-0 group-hover:opacity-[0.03] transition-opacity duration-500`} />
      </div>
    </div>
  );
}

const stats = [
  { label: '启动速度提升', value: 40, suffix: '%', sublabel: '1.2s → 0.72s', icon: TrendingUp, color: 'text-green-400', bgGradient: 'from-green-500/20 to-emerald-500/20', isPositive: true },
  { label: '消息延迟降低', value: 38, suffix: '%', sublabel: '80ms → 50ms', icon: TrendingDown, color: 'text-green-400', bgGradient: 'from-green-500/20 to-emerald-500/20', isPositive: false },
  { label: '内存占用减少', value: 17, suffix: '%', sublabel: '120MB → 100MB', icon: TrendingDown, color: 'text-neon-cyan', bgGradient: 'from-cyan-500/20 to-blue-500/20', isPositive: false },
  { label: '电量消耗降低', value: 15, suffix: '%', sublabel: '基准 → -15%', icon: TrendingDown, color: 'text-neon-cyan', bgGradient: 'from-cyan-500/20 to-blue-500/20', isPositive: false },
  { label: '数据库加速', value: 45, suffix: '%', sublabel: '查询响应更快', icon: TrendingUp, color: 'text-neon-purple', bgGradient: 'from-purple-500/20 to-violet-500/20', isPositive: true },
];

const platforms = [
  { name: 'Android', icon: Smartphone, min: '8.0 (API 26)', rec: '12.0+', color: 'text-green-400', bgGradient: 'from-green-500/15 to-emerald-500/15' },
  { name: 'iOS', icon: Apple, min: '14.0', rec: '16.0+', color: 'text-neon-cyan', bgGradient: 'from-cyan-500/15 to-blue-500/15' },
  { name: 'HarmonyOS', icon: Shield, min: '3.0', rec: '4.0+', color: 'text-neon-amber', bgGradient: 'from-amber-500/15 to-orange-500/15' },
];

export default function Performance() {
  const { ref, isInView } = useInView(0.15);
  const { ref: platRef, isInView: platVisible } = useInView(0.15);

  return (
    <section id="performance" className="relative py-24 sm:py-32 overflow-hidden">
      <div className="absolute inset-0">
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[900px] h-[900px] bg-neon-purple/5 rounded-full blur-3xl" />
        <div className="absolute top-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-amber/20 to-transparent" />
        <div className="absolute bottom-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-amber/20 to-transparent" />
      </div>

      <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div
          ref={ref}
          className={`text-center mb-16 transition-all duration-700 ${
            isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <span className="inline-flex items-center gap-2 text-xs font-semibold text-neon-amber tracking-[0.2em] uppercase mb-4">
            <span className="w-1.5 h-1.5 rounded-full bg-neon-amber animate-pulse" />
            Performance
          </span>
          <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
            更快，更轻，更省电
          </h2>
          <p className="text-lg text-slate-500 max-w-xl mx-auto">
            v4.5 在性能方面的显著提升
          </p>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4 sm:gap-6 mb-16">
          {stats.map((stat, i) => (
            <AnimatedStat
              key={stat.label}
              {...stat}
              delay={i * 120}
              isInView={isInView}
            />
          ))}
        </div>

        <div
          ref={platRef}
          className={`transition-all duration-700 ${
            platVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <h3 className="text-center text-lg font-semibold text-white mb-8">平台兼容性</h3>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 max-w-2xl mx-auto">
            {platforms.map((p) => {
              const Icon = p.icon;
              return (
                <div
                  key={p.name}
                  className="relative glass glass-light-edge glass-interactive rounded-2xl p-6 text-center hover:-translate-y-2 transition-all duration-300"
                >
                  <div className={`w-12 h-12 rounded-xl bg-gradient-to-br ${p.bgGradient} flex items-center justify-center mx-auto mb-4`}>
                    <Icon className={`w-6 h-6 ${p.color}`} />
                  </div>
                  <p className="text-lg font-semibold text-white mb-2">{p.name}</p>
                  <p className="text-xs text-slate-500 mb-1">最低 {p.min}</p>
                  <p className="text-xs text-neon-purple font-medium">推荐 {p.rec}</p>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </section>
  );
}
