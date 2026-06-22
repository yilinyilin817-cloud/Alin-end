import { Sparkles, Heart } from 'lucide-react';

export default function Footer() {
  return (
    <footer className="relative border-t border-white/5 glass-subtle">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="flex flex-col sm:flex-row items-center justify-between gap-6">
          <div className="flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-neon-purple" />
            <span className="font-display font-bold text-white">Alin</span>
            <span className="text-xs text-slate-600 ml-1">AI 智能助手</span>
          </div>

          <div className="flex items-center gap-6 text-sm text-slate-600">
            <a href="#features" className="hover:text-slate-400 transition-colors">功能</a>
            <a href="#comparison" className="hover:text-slate-400 transition-colors">对比</a>
            <a href="#performance" className="hover:text-slate-400 transition-colors">性能</a>
            <a href="#download" className="hover:text-slate-400 transition-colors">下载</a>
          </div>

          <div className="flex items-center gap-1 text-xs text-slate-700">
            <span>Made with</span>
            <Heart className="w-3 h-3 text-neon-pink fill-neon-pink" />
            <span>© 2026 Alin Team</span>
          </div>
        </div>

        <div className="mt-8 pt-6 border-t border-white/5 flex flex-col sm:flex-row items-center justify-center gap-4 text-xs text-slate-600">
          <a href="https://cnmv.top" target="_blank" rel="noopener noreferrer" className="hover:text-slate-400 transition-colors">
            官网：cnmv.top
          </a>
          <span className="hidden sm:inline">|</span>
          <span>琼ICP备2026003128号-1</span>
        </div>
      </div>
    </footer>
  );
}
