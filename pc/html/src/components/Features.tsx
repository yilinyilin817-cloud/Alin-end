import { useInView } from '@/hooks/useInView';
import { useTilt } from '@/hooks/useTilt';
import { Heart, BookOpen, Calendar, Lock, Bell, Gamepad2, Globe, Mic } from 'lucide-react';

const features = [
  {
    icon: Heart,
    emoji: '💌',
    title: '情感深化系统',
    desc: '纪念日管理、角色日记、爱的信物、默契问答',
    detail: '全方位深化情感联结，记录每一个珍贵时刻',
    gradient: 'from-pink-500 to-rose-500',
    glowClass: 'glow-pink',
    spotlightColor: 'rgba(236, 72, 153, 0.12)',
  },
  {
    icon: BookOpen,
    emoji: '📖',
    title: '情景剧本系统',
    desc: '多幕互动剧本，好感度解锁剧情',
    detail: '沉浸式角色扮演体验，开启专属故事篇章',
    gradient: 'from-purple-500 to-indigo-500',
    glowClass: 'glow-purple',
    spotlightColor: 'rgba(168, 85, 247, 0.12)',
  },
  {
    icon: Calendar,
    emoji: '📅',
    title: '生活助手',
    desc: '习惯追踪、情感天气、待办事项',
    detail: '成为您的贴心生活伙伴，共同成长进步',
    gradient: 'from-blue-500 to-cyan-500',
    glowClass: 'glow-cyan',
    spotlightColor: 'rgba(6, 182, 212, 0.12)',
  },
  {
    icon: Lock,
    emoji: '🔒',
    title: '安全加密',
    desc: 'AES/GCM 加密保护',
    detail: 'Android KeyStore 安全存储，端对端加密',
    gradient: 'from-emerald-500 to-green-500',
    glowClass: 'glow-cyan',
    spotlightColor: 'rgba(6, 182, 212, 0.12)',
  },
  {
    icon: Bell,
    emoji: '🔔',
    title: '智能通知',
    desc: '多类型通知、优先级管理',
    detail: '不错过任何重要时刻，智能推送消息',
    gradient: 'from-orange-500 to-amber-500',
    glowClass: 'glow-purple',
    spotlightColor: 'rgba(168, 85, 247, 0.12)',
  },
  {
    icon: Gamepad2,
    emoji: '🎮',
    title: '娱乐社交',
    desc: '小游戏、角色服装系统',
    detail: '增添互动乐趣，让陪伴更加精彩',
    gradient: 'from-red-500 to-pink-500',
    glowClass: 'glow-pink',
    spotlightColor: 'rgba(236, 72, 153, 0.12)',
  },
  {
    icon: Globe,
    emoji: '🌐',
    title: '微信互联',
    desc: '接收微信消息、智能回复',
    detail: '打破平台界限，随时随地无缝互动',
    gradient: 'from-teal-500 to-emerald-500',
    glowClass: 'glow-cyan',
    spotlightColor: 'rgba(6, 182, 212, 0.12)',
  },
  {
    icon: Mic,
    emoji: '🔊',
    title: '语音合成增强',
    desc: 'Fish Audio、悟声、SiliconFlow',
    detail: '情感注入语音，更自然的表达方式',
    gradient: 'from-violet-500 to-purple-500',
    glowClass: 'glow-purple',
    spotlightColor: 'rgba(168, 85, 247, 0.12)',
  },
];

function FeatureCard({ feature, index }: { feature: typeof features[0]; index: number }) {
  const { ref, isInView } = useInView(0.1);
  const { cardRef, spotlightRef, handleMouseMove, handleMouseLeave } = useTilt({
    maxTilt: 8,
    spotlightSize: 400,
    spotlightColor: feature.spotlightColor,
  });
  const Icon = feature.icon;

  return (
    <div
      ref={ref}
      className={`group relative transition-all duration-700 ${
        isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
      }`}
      style={{ transitionDelay: `${index * 80}ms` }}
    >
      <div
        ref={cardRef}
        onMouseMove={handleMouseMove}
        onMouseLeave={handleMouseLeave}
        className={`relative glass glass-light-edge glass-texture glass-sweep glass-interactive rounded-2xl p-6 h-full hover:-translate-y-2 hover:${feature.glowClass}`}
        style={{ transition: 'transform 0.15s ease-out, background 0.5s, border-color 0.5s, box-shadow 0.5s' }}
      >
        <div
          ref={spotlightRef}
          className="absolute inset-0 rounded-2xl pointer-events-none opacity-0 transition-opacity duration-300"
          style={{ zIndex: 3 }}
        />

        <div className={`w-12 h-12 rounded-xl bg-gradient-to-br ${feature.gradient} flex items-center justify-center mb-4 group-hover:scale-110 transition-transform duration-300`}>
          <Icon className="w-6 h-6 text-white" />
        </div>

        <h3 className="text-lg font-semibold text-white mb-2 group-hover:text-white transition-colors">
          {feature.title}
        </h3>

        <p className="text-sm text-neon-purple font-medium mb-2">
          {feature.desc}
        </p>

        <p className="text-sm text-slate-500 leading-relaxed">
          {feature.detail}
        </p>

        <div className={`absolute inset-0 rounded-2xl bg-gradient-to-br ${feature.gradient} opacity-0 group-hover:opacity-[0.03] transition-opacity duration-500`} />
      </div>
    </div>
  );
}

export default function Features() {
  const { ref: titleRef, isInView: titleVisible } = useInView(0.2);

  return (
    <section id="features" className="relative py-24 sm:py-32">
      <div className="absolute inset-0">
        <div className="absolute top-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-purple/20 to-transparent" />
        <div className="absolute bottom-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-pink/20 to-transparent" />
      </div>

      <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div
          ref={titleRef}
          className={`text-center mb-16 transition-all duration-700 ${
            titleVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <span className="inline-block text-xs font-medium text-neon-purple tracking-widest uppercase mb-4">
            核心功能
          </span>
          <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
            八大模块，全方位
            <span className="gradient-text">智能陪伴</span>
          </h2>
          <p className="text-slate-500 max-w-2xl mx-auto">
            v4.4 带来了多项革命性的新功能，让 AI 陪伴更加智能、贴心、有温度
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-5">
          {features.map((feature, i) => (
            <FeatureCard key={feature.title} feature={feature} index={i} />
          ))}
        </div>
      </div>
    </section>
  );
}
