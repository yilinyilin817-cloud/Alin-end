import StarField from '@/components/StarField';
import Navbar from '@/components/Navbar';
import Hero from '@/components/Hero';
import Features from '@/components/Features';
import Comparison from '@/components/Comparison';
import Performance from '@/components/Performance';
import Download from '@/components/Download';
import Footer from '@/components/Footer';

export default function Home() {
  return (
    <div className="relative min-h-screen bg-void-950">
      <div className="noise-overlay" />
      <StarField />
      <Navbar />
      <main>
        <Hero />
        <Features />
        <Comparison />
        <Performance />
        <Download />
      </main>
      <Footer />
    </div>
  );
}
