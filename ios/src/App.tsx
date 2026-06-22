import { HashRouter as Router, Routes, Route, Navigate } from "react-router-dom";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import HomePage from "./pages/HomePage";
import ChatPage from "./pages/ChatPage";
import CharactersPage from "./pages/CharactersPage";
import MemberPage from "./pages/MemberPage";
import SettingsPage from "./pages/SettingsPage";
import CompanionPage from "./pages/CompanionPage";
import MomentPage from "./pages/MomentPage";
import InteractionPage from "./pages/InteractionPage";
import LifeAssistantPage from "./pages/LifeAssistantPage";
import EmotionPage from "./pages/EmotionPage";
import ProviderPage from "./pages/ProviderPage";
import LanguagePage from "./pages/LanguagePage";
import VoicePage from "./pages/VoicePage";
import VoiceCallPage from "./pages/VoiceCallPage";
import GiftsPage from "./pages/GiftsPage";
import AchievementsPage from "./pages/AchievementsPage";
import FocusModePage from "./pages/FocusModePage";

function PrivateRoute({ children }: { children: React.ReactNode }) {
  const token = localStorage.getItem('token');
  if (!token) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
}

export default function App() {
  return (
    <Router>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route
          path="/"
          element={
            <PrivateRoute>
              <HomePage />
            </PrivateRoute>
          }
        />
        <Route
          path="/chat"
          element={
            <PrivateRoute>
              <ChatPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/chat/:id"
          element={
            <PrivateRoute>
              <ChatPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/characters"
          element={
            <PrivateRoute>
              <CharactersPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/member"
          element={
            <PrivateRoute>
              <MemberPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/settings"
          element={
            <PrivateRoute>
              <SettingsPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/companion/:id"
          element={
            <PrivateRoute>
              <CompanionPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/moments"
          element={
            <PrivateRoute>
              <MomentPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/interaction/:id"
          element={
            <PrivateRoute>
              <InteractionPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/life-assistant"
          element={
            <PrivateRoute>
              <LifeAssistantPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/emotion"
          element={
            <PrivateRoute>
              <EmotionPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/provider"
          element={
            <PrivateRoute>
              <ProviderPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/language"
          element={
            <PrivateRoute>
              <LanguagePage />
            </PrivateRoute>
          }
        />
        <Route
          path="/voice"
          element={
            <PrivateRoute>
              <VoicePage />
            </PrivateRoute>
          }
        />
        <Route
          path="/voice-call"
          element={
            <PrivateRoute>
              <VoiceCallPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/gifts"
          element={
            <PrivateRoute>
              <GiftsPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/achievements"
          element={
            <PrivateRoute>
              <AchievementsPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/focus"
          element={
            <PrivateRoute>
              <FocusModePage />
            </PrivateRoute>
          }
        />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Router>
  );
}