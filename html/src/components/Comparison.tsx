import { useInView } from '@/hooks/useInView';
import { useRef, useCallback } from 'react';
import { Check, X, Sparkles, Star } from 'lucide-react';

const rows = [
  { feature: '文字对话', v42: true, v44: true, v45: true },
  { feature: '语音交互 (ASR/TTS)', v42: true, v44: true, v45: true },
  { feature: '图片/文档理解', v42: true, v44: true, v45: true },
  { feature: '智能记忆系统', v42: false, v44: false, v45: true, isNew: true },
  { feature: '多端同步', v42: false, v44: false, v45: true, isNew: true },
  { feature: '主题商店', v42: false, v44: false, v45: true, isNew: true },
  { feature: '消息通知系统', v42: false, v44: true, v45: true },
  { feature: '情景剧本系统', v42: false, v44: true, v45: true },
  { feature: '情感深化模块', v42: false, v44: true, v45: true },
  { feature: '生活助手模块', v42: false, v44: true, v45: true },
  { feature: '聊天增强模块', v42: false, v44: true, v45: true },
  { feature: '微信互联', v42: false, v44: true, v45: true },
];

function TableRow({ row, index, tableVisible }: { row: typeof rows[0]; index: number; tableVisible: boolean }) {
  const rowRef = useRef<HTMLDivElement>(null);
  const spotlightRef = useRef<HTMLDivElement>(null);

  const handleMouseMove = useCallback((e: React.MouseEvent) => {
    if (!rowRef.current || !spotlightRef.current) return;
    const rect = rowRef.current.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    spotlightRef.current.style.background = `radial-gradient(350px circle at ${x}px ${y}px, rgba(168, 85, 247, 0.12), transparent 60%)`;
    spotlightRef.current.style.opacity = '1';
  }, []);

  const handleMouseLeave = useCallback(() => {
    if (spotlightRef.current) {
      spotlightRef.current.style.opacity = '0';
    }
  }, []);

  return (
    <div
      ref={rowRef}
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      className={`relative grid grid-cols-4 border-b border-white/[0.04] hover:bg-white/[0.03] transition-all duration-300 ${
        tableVisible ? 'animate-fade-in-up' : 'opacity-0'
      }`}
      style={{ animationDelay: `${index * 60}ms` }}
    >
      <div
        ref={spotlightRef}
        className="absolute inset-0 pointer-events-none opacity-0 transition-opacity duration-300"
      />
      <div className="px-5 py-4 sm:px-6 sm:py-4 flex items-center gap-3">
        {row.isNew && (
          <Star className="w-4 h-4 text-green-400 flex-shrink-0" />
        )}
        <span className={`text-sm ${row.isNew ? 'text-white font-semibold' : 'text-slate-400'} flex-1`}>
          {row.feature}
        </span>
      </div>
      <div className="px-5 py-4 sm:px-6 sm:py-4 flex items-center justify-center">
        {row.v42 ? (
          <div className="relative">
            <Check className="w-5 h-5 text-green-400" />
            <div className="absolute inset-0 bg-green-400/20 rounded-full blur-md" />
          </div>
        ) : (
          <div className="relative">
            <X className="w-4 h-4 text-slate-700" />
          </div>
        )}
      </div>
      <div className="px-5 py-4 sm:px-6 sm:py-4 flex items-center justify-center">
        {row.v44 ? (
          <div className="relative">
            <Check className="w-5 h-5 text-green-400" />
            <div className="absolute inset-0 bg-green-400/20 rounded-full blur-md" />
          </div>
        ) : (
          <div className="relative">
            <X className="w-4 h-4 text-slate-700" />
          </div>
        )}
      </div>
      <div className="px-5 py-4 sm:px-6 sm:py-4 flex items-center justify-center">
        {row.isNew ? (
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-gradient-to-r from-green-500/15 to-emerald-500/15 text-green-400 text-xs font-semibold border border-green-500/20">
            <Star className="w-3 h-3 fill-green-400" />
            新增
          </span>
        ) : (
          <div className="relative">
            <Check className="w-5 h-5 text-green-400" />
            <div className="absolute inset-0 bg-green-400/20 rounded-full blur-md" />
          </div>
        )}
      </div>
    </div>
  );
}

export default function Comparison() {
  const { ref, isInView } = useInView(0.1);
  const { ref: tableRef, isInView: tableVisible } = useInView(0.05);

  return (
    <section id="comparison" className="relative py-24 sm:py-32 overflow-hidden">
      <div className="absolute inset-0 bg-gradient-to-b from-void-950 via-void-900/30 to-void-950" />
      <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[700px] h-[700px] bg-neon-cyan/3 rounded-full blur-3xl" />

      <div className="relative max-w-5xl mx-auto px-4 sm:px-6 lg:px-8">
        <div
          ref={ref}
          className={`text-center mb-16 transition-all duration-700 ${
            isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <span className="inline-flex items-center gap-2 text-xs font-semibold text-neon-cyan tracking-[0.2em] uppercase mb-4">
            <span className="w-1.5 h-1.5 rounded-full bg-neon-cyan animate-pulse" />
            Version Comparison
          </span>
          <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
            v4.5 vs v4.4 vs v4.2
          </h2>
          <p className="text-lg text-slate-500 max-w-xl mx-auto">
            v4.5 新增 3 项核心功能模块，全面升级体验
          </p>
        </div>

        <div
          ref={tableRef}
          className={`glass glass-light-edge glass-texture rounded-2xl overflow-hidden shadow-xl shadow-black/20 transition-all duration-700 ${
            tableVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <div className="grid grid-cols-4 bg-gradient-to-r from-neon-purple/25 via-neon-pink/20 to-neon-cyan/25 border-b border-white/5">
            <div className="px-5 py-4 sm:px-6 sm:py-4 text-sm font-semibold text-slate-300">功能特性</div>
            <div className="px-5 py-4 sm:px-6 sm:py-4 text-sm font-semibold text-slate-400 text-center">
              <span className="relative">
                v4.2
                <span className="absolute -top-1 -right-5 w-2 h-2 rounded-full bg-slate-600" />
              </span>
            </div>
            <div className="px-5 py-4 sm:px-6 sm:py-4 text-sm font-semibold text-slate-400 text-center">
              <span className="relative">
                v4.4
                <span className="absolute -top-1 -right-5 w-2 h-2 rounded-full bg-slate-500" />
              </span>
            </div>
            <div className="px-5 py-4 sm:px-6 sm:py-4 text-sm font-semibold text-white text-center flex items-center justify-center gap-2">
              v4.5
              <Sparkles className="w-4 h-4 text-neon-amber" />
              <span className="absolute -top-1 -right-5 w-2 h-2 rounded-full bg-green-400 animate-pulse shadow-lg shadow-green-400/30" />
            </div>
          </div>

          {rows.map((row, i) => (
            <TableRow key={row.feature} row={row} index={i} tableVisible={tableVisible} />
          ))}
        </div>

        <div className="mt-8 text-center">
          <p className="text-sm text-slate-500">
            <span className="inline-flex items-center gap-1.5 text-green-400 mr-2">
              <Star className="w-4 h-4 fill-green-400" />
              新增功能
            </span>
            <span className="inline-flex items-center gap-1.5 text-green-400">
              <Check className="w-4 h-4" />
              已支持
            </span>
            <span className="inline-flex items-center gap-1.5 text-slate-600 ml-2">
              <X className="w-4 h-4" />
              未支持
            </span>
          </p>
        </div>
      </div>
    </section>
  );
}
