import { useEffect, useState, useRef, useCallback } from 'react';
import { Menu, X, Sparkles, ChevronRight } from 'lucide-react';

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
  const [activeLink, setActiveLink] = useState('');
  const lastScrollY = useRef(0);
  const navRef = useRef<HTMLElement>(null);

  const updateGlass = useCallback(() => {
    const y = window.scrollY;
    const isScrolled = y > 5