import { Sparkles, Heart, Github, Twitter, MessageCircle } from 'lucide-react';

const footerLinks = [
  { label: '核心功能', href: '#features' },
  { label: '版本对比', href: '#comparison' },
  { label: '性能数据', href: '#performance' },
  { label: '立即下载', href: '#download' },
];

const socialLinks = [
  { icon: Github, href: '#', label: 'GitHub' },
  { icon: Twitter, href: '#', label: 'Twitter' },
  { icon: MessageCircle, href: '#', label: 'Discord' },
];

export default function Footer() {
  return (
    <footer className="relative border-t border-white/5 glass-subtle">
      <div className="absolute inset-0">
        <div className="absolute top-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-neon-purple/20 to-transparent" />
      </div>

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-8 mb-12">
          <div>
            <div className="flex items-center gap-3 mb-4">
              <div className="relative">
                <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-neon-purple via-neon-pink to-neon-cyan flex items-center justify-center">
                  <Sparkles className="w-5 h-5 text-white" />
                </div>
                <div className="absolute -inset-2 bg-gradient-to-br from-neon-purple via-neon-pink to-neon-cyan rounded-2xl blur-xl opacity-20" />
              </div>
              <div>
                <span className="font-display font-black text-xl text-white">Alin</span>
                <p className="text-xs text-slate-600">AI 智能助手</p>
              </div>
            </div>
            <p className="text-sm text-slate-500 leading-relaxed">
              智能长期记忆、多端同步、主题商店 ——
              不只是工具，更是懂你的伙伴。
            </p>
          </div>

          <div>
            <h4 className="text-sm font-semibold text-white mb-4">快速链接</h4>
            <ul className="space-y-2">
              {footerLinks.map((link) => (
                <li key={link.href}>
                  <a
                    href={link.href}
                    className="text-sm text-slate-500 hover:text-white transition-colors inline-flex items-center gap-2 group"
                  >
                    <span className="w-1 h-1 rounded-full bg-neon-purple opacity-0 group-hover:opacity-100 transition-opacity" />
                    {link.label}
                  </a>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <h4 className="text-sm font-semibold text-white mb-4">联系我们</h4>
            <p className="text-sm text-slate-500 mb-4">
              有任何问题或建议？欢迎联系我们！
            </p>
            <div className="flex items-center gap-3">
              {socialLinks.map((social) => {
                const Icon = social.icon;
                return (
                  <a
                    key={social.label}
                    href={social.href}
                    aria-label={social.label}
                    className="w-10 h-10 rounded-xl glass glass-subtle flex items-center justify-center text-slate-500 hover:text-white hover:glass transition-all duration-300 group"
                  >
                    <Icon className="w-5 h-5 group-hover:scale-110 transition-transform" />
                  </a>
                );
              })}
            </div>
          </div>
        </div>

        <div className="pt-8 border-t border-white/5">
          <div className="flex flex-col md:flex-row items-center justify-between gap-4">
            <div className="flex items-center gap-2 text-xs text-slate-600">
              <span>Made with</span>
              <Heart className="w-3 h-3 text-neon-pink fill-neon-pink animate-pulse" />
              <span>by Alin Team</span>
              <span className="mx-2">|</span>
              <span>© 2026</span>
            </div>
            
            <div className="flex items-center gap-4 text-xs text-slate-600">
              <a href="https://cnmv.top" target="_blank" rel="noopener noreferrer" className="hover:text-slate-400 transition-colors">
                官网：cnmv.top
              </a>
              <span className="hidden md:inline">|</span>
              <span>琼ICP备2026003128号-1</span>
            </div>
          </div>
        </div>

        <div className="mt-8 text-center">
          <p className="text-xs text-slate-700">
            Alin 是一款智能 AI 助手，致力于为用户提供贴心、智能的陪伴体验
          </p>
        </div>
      </div>
    </footer>
  );
}
