import { BrowserRouter, HashRouter, Routes, Route } from "react-router-dom";
import Home from "@/pages/Home";

export default function App() {
  const isFileProtocol = typeof window !== 'undefined' && window.location.protocol === 'file:';
  const Router: any = isFileProtocol ? HashRouter : BrowserRouter;

  return (
    <Router>
      <Routes>
        <Route path="/" element={<Home />} />
      </Routes>
    </Router>
  );
}
