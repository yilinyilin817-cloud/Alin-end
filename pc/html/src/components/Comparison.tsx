import { useInView } from '@/hooks/useInView';
import { useRef, useCallback } from 'react';
import { Check, X, Sparkles } from 'lucide-react';

const rows = [
  { feature: '文字对话', v42: true, v44: true },
  { feature: '语音交互 (ASR/TTS)', v42: true, v44: true },
  { feature: '图片/文档理解', v42: true, v44: true },
  { feature: '消息通知系统', v42: false, v44: true, isNew: true },
  { feature: '情景剧本系统', v42: false, v44: true, isNew: true },
  { feature: '每日任务系统', v42: false, v44: true, isNew: true },
  { feature: '加密工具模块', v42: false, v44: true, isNew: true },
  { feature: '用户记忆系统', v42: false, v44: true, isNew: true },
  { feature: '情感深化模块', v42: false, v44: true, isNew: true },
  { feature: '生活助手模块', v42: false, v44: true, isNew: true },
  { feature: '聊天增强模块', v42: false, v44: true, isNew: true },
  { feature: '娱乐社交模块', v42: false, v44: true, isNew: true },
  { feature: '微信互联', v42: false, v44: true, isNew: true },
];

function TableRow({ row, index, tableVisible }: { row: typeof rows[0]; index: number; tableVisible: boolean }) {
  const rowRef = useRef<HTMLDivElement>(null);
  const spotlightRef = useRef<HTMLDivElement>(null);

  const handleMouseMove = useCallback((e: React.MouseEvent) => {
    if (!rowRef.current || !spotlightRef.current) return;
    const rect = rowRef.current.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    spotlightRef.current.style.background = `radial-gradient(300px circle at ${x}px ${y}px, rgba(168, 85, 247, 0.08), transparent 60%)`;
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
      className={`relative grid grid-cols-3 border-b border-white/[0.03] hover:bg-white/[0.02] transition-colors ${
        tableVisible ? 'animate-fade-in-up' : 'opacity-0'
      }`}
      style={{ animationDelay: `${index * 50}ms` }}
    >
      <div
        ref={spotlightRef}
        className="absolute inset-0 pointer-events-none opacity-0 transition-opacity duration-300"
      />
      <div className="px-6 py-3.5 flex items-center">
        <span className={`text-sm ${row.isNew ? 'text-white font-medium' : 'text-slate-400'}`}>
          {row.feature}
        </span>
      </div>
      <div className="px-6 py-3.5 flex items-center justify-center">
        {row.v42 ? (
          <Check className="w-4 h-4 text-green-400" />
        ) : (
          <X className="w-4 h-4 text-slate-700" />
        )}
      </div>
      <div className="px-6 py-3.5 flex items-center justify-center">
        {row.isNew ? (
          <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-green-500/10 text-green-400 text-xs font-medium">
            <Check className="w-3 h-3" />
            新增
          </span>
        ) : (
          <Check className="w-4 h-4 text-green-400" />
        )}
      </div>
    </div>
  );
}

export default function Comparison() {
  const { ref, isInView } = useInView(0.1);
  const { ref: tableRef, isInView: tableVisible } = useInView(0.05);

  return (
    <section id="comparison" className="relative py-24 sm:py-32">
      <div className="absolute inset-0 bg-gradient-to-b from-void-950 via-void-900/50 to-void-950" />

      <div className="relative max-w-4xl mx-auto px-4 sm:px-6 lg:px-8">
        <div
          ref={ref}
          className={`text-center mb-16 transition-all duration-700 ${
            isInView ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <span className="inline-block text-xs font-medium text-neon-cyan tracking-widest uppercase mb-4">
            版本对比
          </span>
          <h2 className="font-display font-bold text-3xl sm:text-4xl lg:text-5xl text-white mb-4">
            v4.4 vs v4.2
          </h2>
          <p className="text-slate-500">
            v4.4 新增 10 项核心功能模块，全面升级体验
          </p>
        </div>

        <div
          ref={tableRef}
          className={`glass glass-light-edge glass-texture rounded-2xl overflow-hidden transition-all duration-700 ${
            tableVisible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-8'
          }`}
        >
          <div className="grid grid-cols-3 bg-gradient-to-r from-neon-purple/20 to-neon-pink/20 border-b border-white/5">
            <div className="px-6 py-4 text-sm font-semibold text-slate-300">功能特性</div>
            <div className="px-6 py-4 text-sm font-semibold text-slate-300 text-center">v4.2</div>
            <div className="px-6 py-4 text-sm font-semibold text-white text-center flex items-center justify-center gap-1.5">
              v4.4
              <Sparkles className="w-3.5 h-3.5 text-neon-amber" />
            </div>
          </div>

          {rows.map((row, i) => (
            <TableRow key={row.feature} row={row} index={i} tableVisible={tableVisible} />
          ))}
        </div>
      </div>
    </section>
  );
}
