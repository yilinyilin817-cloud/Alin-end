import { useInView } from '@/hooks/useInView';
import { useTilt } from '@/hooks/useTilt';
import { Brain, Sparkles, Smartphone, Palette, Zap, RefreshCw, Heart, BookOpen, Star } from 'lucide-react';

const features = [
  {
    icon: Brain,
    emoji: '🧠',
    title: '智能记忆系统',
    desc: '自动记录对话关键信息',
    detail: '支持记忆衰减机制，让 AI 更懂你',
    gradient: 'from-purple-500 to-indigo-500',
    glowClass: 'glow-purple',
    spotlightColor: 'rgba(168, 85, 247, 0.15)',
    isNew: true,
  },
  {
    icon: Sparkles,
    emoji: '🎭',
    title: '角色扮演增强',
    desc: '更丰富的角色档案',
    detail: '多样化对话风格，沉浸式互动体验',
    gradient: 'from-pink-500 to-rose-500',
    glowClass: 'glow-pink',
    spotlightColor: 'rgba(236, 72, 153, 0.15)',
    isNew: true,
  },
  {
    icon: Smartphone,
    emoji: '📱',
    title: '多端同步',
    desc: '云端备份，实时同步',
    detail: '多设备无缝切换，随时随地陪伴',
    gradient: 'from-blue-500 to-cyan-500',
    glowClass: 'glow-cyan',
    spotlightColor: 'rgba(6, 182, 212, 0.15)',
    isNew: true,
  },
  {
    icon: Palette,
    emoji: '🎨',
    title: '主题商店',
    desc: '丰富的主题皮肤',
    detail: '音效主题，打造专属视觉体验',
    gradient: 'from-violet-500 to-purple-500',
    glowClass: 'glow-purple',
    spotlightColor: 'rgba(168, 85, 247, 0.15)',
    isNew: true,
  },
  {
    icon: Zap,
    emoji: '⚡',
    title: '性能优化',
    desc: '启动速度提升 40%',
    detail: '运行更流畅，体验更丝滑',
    gradient: 'from-orange-500 to-amber-500',
    glowClass: 'glow-purple',
    spotlightColor: 'rgba(168, 85, 247, 0.12)',
    isNew: true,
  },
  {
    icon: RefreshCw,
    emoji: '🔄',
    title: '智能重试',
    desc: '网络异常自动重试',
    detail: '离线消息队列，永不丢失',
    gradient: 'from-teal-500 to-emerald-500',
    glowClass: 'glow-cyan',
    spotlightColor: 'rgba(6, 182, 212, 0.12)',
    isNew: true,
  },
  {
    icon: Heart,
    emoji: '💌',
    title: '情感深化',
    desc: '纪念日、日记、信物',
    detail: '全方位记录珍贵时刻，深化情感联结',
    gradient: 'from-red-500 to-pink-500',
    glowClass: 'glow-pink',
    spotlightColor: 'rgba(236, 72, 153, 0.12)',
  },
  {
    icon: BookOpen,
    emoji: '📖',
    title: '情景剧本',
    desc: '沉浸式互动剧情',
    detail: '多幕剧本，好感度解锁专属篇章',
    gradient: 'from-green-500 to-teal-500',
    glowClass: 'glow-cyan',
    spotlightColor: 'rgba(6, 182, 212, 0.12)',
  },
];

function FeatureCard({ feature, index }: { feature: typeof features[0]; index: number }) {
  const { ref, isInView } = useInView(0.1);
  const { cardRef, spotlightRef, handleMouseMove, handleMouseLeave } = useTilt({
    maxTilt: 10,
    spotlightSize: 450,
    spotlightColor: feature.spotlightColor,
  });
  const Icon = feature.icon;

  return (
    <div
      ref={ref}
      className={`group relative transition-all duration-700 ${
        isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-10'
      }`}
      style={{ transitionDelay: `${index * 70}ms` }}
    >
      <div
        ref={cardRef}
        onMouseMove={handleMouseMove}
        onMouseLeave={handleMouseLeave}
        className={`relative glass glass-light-edge glass-texture glass-sweep rounded-2xl p-6 h-full cursor-pointer group-hover:-translate-y-3 transition-all duration-500`}
        style={{
          transition: 'transform 0.15s ease-out, background 0.5s, border-color 0.5s, box-shadow 0.5s',
        }}
      >
        <div
          ref={spotlightRef}
          className="absolute inset-0 rounded-2xl pointer-events-none opacity-0 group-hover:opacity-100 transition-opacity duration-300"
          style={{ zIndex: 3 }}
        />

        <div className="relative z-10">
          <div className="relative mb-5">
            <div className={`w-14 h-14 rounded-2xl bg-gradient-to-br ${feature.gradient} flex items-center justify-center group-hover:scale-125 transition-transform duration-500`}>
              <Icon className="w-7 h-7 text-white" />
            </div>
            <div className={`absolute -inset-2 bg-gradient-to-br ${feature.gradient} rounded-3xl blur-xl opacity-0 group-hover:opacity-30 transition-opacity duration-500`} />
            {feature.isNew && (
              <div className="absolute -top-2 -right-2 w-6 h-6 rounded-full bg-gradient-to-r from-green-400 to-emerald-500 flex items-center justify-center shadow-lg shadow-green-400/30">
                <Star className="w-3.5 h-3.5 text-white fill-white" />
              </div>
            )}
          </div>

          <div className="flex items-center gap-2 mb-2">
            <h3 className="text-lg font-semibold text-white group-hover:text-white transition-colors">
              {feature.title}
            </h3>
            {feature.isNew && (
              <span className="px-2.5 py-0.5 text-xs font-semibold bg-gradient-to-r from-green-500/20 to-emerald-500/20 text-green-400 rounded-full border border-green-500/30">
                NEW
              </span>
            )}
          </div>

          <p className="text-sm font-medium text-neon-purple mb-2">
            {feature.desc}
          </p>

          <p className="text-sm text-slate-500 leading-relaxed">
            {feature.detail}
          </p>
        </div>

        <div className={`absolute inset-0 rounded-2xl bg-gradient-to-br ${feature.gradient} opacity-0 group-hover:opacity-[0.04] transition-opacity duration-500`} />
        
        <div className="absolute bottom-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-white/10 to-transparent opacity-0 group-hover:opacity-100 transition-opacity" />
      </div>
    </div>
  );
}

export default function Features() {
  const { ref: titleRef, isInView: titleVisible } = useInView(0.2);

  return (
    <section id="features" className="relative py-24 sm:py-32 overflow-hidden">
      <div className="absolute inset-0">
        <div className="absolute top-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-purple/30 to-transparent" />
        <div className="absolute bottom-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-pink/30 to-transparent" />
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[600px] bg-neon-purple/5 rounded-full blur-3xl" />
      </div>

      <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div
          ref={titleRef}
          className={`text-center mb-16 transition-all duration-700 ${
            titleVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <span className="inline-flex items-center gap-2 text-xs font-semibold text-neon-purple tracking-[0.2em] uppercase mb-4">
            <span className="w-1.5 h-1.5 rounded-full bg-neon-purple animate-pulse" />
            Core Features
          </span>
          <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
            <span className="gradient-text">全新体验</span>
            ，更多可能
          </h2>
          <p className="text-lg text-slate-500 max-w-2xl mx-auto">
            v4.5 带来的革命性新功能，让 AI 陪伴更加智能、贴心、有温度
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-6">
          {features.map((feature, i) => (
            <FeatureCard key={feature.title} feature={feature} index={i} />
          ))}
        </div>
      </div>
    </section>
  );
}
