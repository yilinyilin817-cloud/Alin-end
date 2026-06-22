import { useEffect, useState, useRef, useCallback } from 'react';
import { useInView } from '@/hooks/useInView';
import { useTilt } from '@/hooks/useTilt';

interface StatProps {
  label: string;
  value: number;
  suffix: string;
  sublabel: string;
  color: string;
  delay: number;
  isInView: boolean;
}

function AnimatedStat({ label, value, suffix, sublabel, color, delay, isInView }: StatProps) {
  const [current, setCurrent] = useState(0);
  const { cardRef, spotlightRef, handleMouseMove, handleMouseLeave } = useTilt({
    maxTilt: 6,
    spotlightSize: 300,
    spotlightColor: 'rgba(168, 85, 247, 0.1)',
  });

  useEffect(() => {
    if (!isInView) return;

    const timer = setTimeout(() => {
      const duration = 1500;
      const steps = 60;
      const increment = value / steps;
      let step = 0;

      const interval = setInterval(() => {
        step++;
        setCurrent(Math.min(Math.round(increment * step), value));
        if (step >= steps) clearInterval(interval);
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
        className="relative glass glass-light-edge glass-interactive rounded-2xl p-6 group"
        style={{ transition: 'transform 0.15s ease-out, background 0.5s, border-color 0.5s, box-shadow 0.5s' }}
      >
        <div
          ref={spotlightRef}
          className="absolute inset-0 rounded-2xl pointer-events-none opacity-0 transition-opacity duration-300"
          style={{ zIndex: 3 }}
        />

        <p className="text-xs text-slate-500 mb-3 uppercase tracking-wider">{label}</p>
        <p className={`font-display font-bold text-3xl sm:text-4xl ${color} mb-1`}>
          {suffix === '%' || suffix === 'x' ? (
            <>{suffix === '%' && (value > 0 ? '+' : '')}{current}{suffix}</>
          ) : (
            <>{current}{suffix}</>
          )}
        </p>
        <p className="text-xs text-slate-600">{sublabel}</p>
      </div>
    </div>
  );
}

const stats = [
  { label: '启动速度提升', value: 33, suffix: '%', sublabel: '1.2s → 0.8s', color: 'text-green-400' },
  { label: '消息延迟降低', value: 38, suffix: '%', sublabel: '80ms → 50ms', color: 'text-green-400' },
  { label: '内存占用减少', value: 17, suffix: '%', sublabel: '120MB → 100MB', color: 'text-neon-cyan' },
  { label: '电量消耗降低', value: 15, suffix: '%', sublabel: '基准 → -15%', color: 'text-neon-cyan' },
  { label: '数据库操作加速', value: 40, suffix: '%', sublabel: '查询响应更快', color: 'text-green-400' },
];

const platforms = [
  { name: 'Android', min: '8.0 (API 26)', rec: '12.0+' },
  { name: 'iOS', min: '14.0', rec: '16.0+' },
  { name: 'HarmonyOS', min: '3.0', rec: '4.0+' },
];

export default function Performance() {
  const { ref, isInView } = useInView(0.15);
  const { ref: platRef, isInView: platVisible } = useInView(0.15);

  return (
    <section id="performance" className="relative py-24 sm:py-32 overflow-hidden">
      <div className="absolute inset-0">
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[800px] h-[800px] bg-neon-purple/5 rounded-full blur-3xl" />
      </div>

      <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div
          ref={ref}
          className={`text-center mb-16 transition-all duration-700 ${
            isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <span className="inline-block text-xs font-medium text-neon-amber tracking-widest uppercase mb-4">
            性能数据
          </span>
          <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
            更快，更轻，更省电
          </h2>
          <p className="text-slate-500">
            v4.4 在性能方面的显著提升
          </p>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4 mb-16">
          {stats.map((stat, i) => (
            <AnimatedStat
              key={stat.label}
              {...stat}
              delay={i * 100}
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
          <h3 className="text-center text-lg font-semibold text-white mb-6">平台兼容性</h3>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 max-w-2xl mx-auto">
            {platforms.map((p) => (
              <div key={p.name} className="glass glass-light-edge glass-interactive rounded-xl p-5 text-center">
                <p className="text-lg font-semibold text-white mb-2">{p.name}</p>
                <p className="text-xs text-slate-500">最低 {p.min}</p>
                <p className="text-xs text-neon-purple">推荐 {p.rec}</p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
