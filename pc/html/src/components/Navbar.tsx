import { useEffect, useState, useRef, useCallback } from 'react';
import { Menu, X, Sparkles } from 'lucide-react';

const navLinks = [
  { href: '#features', label: '核心功能' },
  { href: '#comparison', label: '版本对比' },
  { href: '#performance', label: '性能数据' },
  { href: '#download', label: '立即下载' },
];

export default function Navbar() {
  const [scrolled, setScrolled] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [visible, setVisible] = useState(true);
  const lastScrollY = useRef(0);
  const navRef = useRef<HTMLElement>(null);

  const updateGlass = useCallback(() => {
    const y = window.scrollY;
    const isScrolled = y > 50;
    setScrolled(isScrolled);

    if (y > 100) {
      setVisible(y < lastScrollY.current || y < 200);
    } else {
      setVisible(true);
    }
    lastScrollY.current = y;

    if (navRef.current && isScrolled) {
      const blur = Math.min(24, 12 + y / 50);
      const bgOpacity = Math.min(0.08, 0.02 + y / 2000);
      const borderOpacity = Math.min(0.12, 0.04 + y / 3000);
      const filterValue = `blur(${blur}px) saturate(${150 + y / 10}%)`;
      navRef.current.style.backdropFilter = filterValue;
      (navRef.current.style as unknown as Record<string, string>).webkitBackdropFilter = filterValue;
      navRef.current.style.background = `rgba(255, 255, 255, ${bgOpacity})`;
      navRef.current.style.borderColor = `rgba(255, 255, 255, ${borderOpacity})`;
    }
  }, []);

  useEffect(() => {
    window.addEventListener('scroll', updateGlass, { passive: true });
    return () => window.removeEventListener('scroll', updateGlass);
  }, [updateGlass]);

  return (
    <nav
      ref={navRef}
      className={`fixed top-0 left-0 right-0 z-50 transition-all duration-500 ${
        scrolled
          ? 'shadow-lg shadow-black/20'
          : 'bg-transparent'
      }`}
      style={{
        transform: visible ? 'translateY(0)' : 'translateY(-100%)',
        borderBottom: scrolled ? '1px solid rgba(255, 255, 255, 0.06)' : '1px solid transparent',
      }}
    >
      {scrolled && (
        <div
          className="absolute bottom-0 left-0 right-0 h-px"
          style={{
            background: 'linear-gradient(90deg, transparent, rgba(168, 85, 247, 0.3), rgba(236, 72, 153, 0.3), transparent)',
          }}
        />
      )}

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16 sm:h-20">
          <a href="#" className="flex items-center gap-2 group">
            <div className="relative">
              <Sparkles className="w-6 h-6 sm:w-7 sm:h-7 text-neon-purple group-hover:text-neon-pink transition-colors" />
              <div className="absolute inset-0 blur-lg bg-neon-purple/30 group-hover:bg-neon-pink/30 transition-colors" />
            </div>
            <span className="font-display font-bold text-lg sm:text-xl text-white tracking-tight">
              Alin
            </span>
          </a>

          <div className="hidden md:flex items-center gap-1">
            {navLinks.map((link) => (
              <a
                key={link.href}
                href={link.href}
                className="relative px-4 py-2 text-sm text-slate-400 hover:text-white transition-colors group"
              >
                {link.label}
                <span className="absolute bottom-0 left-1/2 -translate-x-1/2 w-0 h-0.5 bg-gradient-to-r from-neon-purple to-neon-pink group-hover:w-3/4 transition-all duration-300" />
              </a>
            ))}
          </div>

          <a
            href="https://rqsd.lanzoue.com/it6KX3qfix4f"
            target="_blank"
            rel="noopener noreferrer"
            className="hidden md:inline-flex items-center gap-2 px-5 py-2 rounded-full text-sm font-medium bg-gradient-to-r from-neon-purple to-neon-pink text-white hover:shadow-lg hover:shadow-neon-purple/25 transition-all hover:scale-105"
          >
            下载 App
          </a>

          <button
            onClick={() => setMobileOpen(!mobileOpen)}
            className="md:hidden p-2 text-slate-400 hover:text-white transition-colors"
            aria-label="Toggle menu"
          >
            {mobileOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>
        </div>
      </div>

      {mobileOpen && (
        <div className="md:hidden glass-strong border-t border-white/5">
          <div className="px-4 py-4 space-y-1">
            {navLinks.map((link) => (
              <a
                key={link.href}
                href={link.href}
                onClick={() => setMobileOpen(false)}
                className="block px-4 py-3 text-sm text-slate-400 hover:text-white hover:bg-white/5 rounded-lg transition-colors"
              >
                {link.label}
              </a>
            ))}
            <a
              href="https://rqsd.lanzoue.com/it6KX3qfix4f"
              target="_blank"
              rel="noopener noreferrer"
              className="block px-4 py-3 text-sm font-medium text-center bg-gradient-to-r from-neon-purple to-neon-pink text-white rounded-lg mt-2"
            >
              下载 App
            </a>
          </div>
        </div>
      )}
    </nav>
  );
}
