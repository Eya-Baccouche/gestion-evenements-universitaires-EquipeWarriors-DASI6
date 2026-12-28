import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './core/auth/AuthContext';
import { ThemeProvider } from './core/theme/ThemeContext';
import { ToastProvider, LoadingState } from './core/ui/UI';
import CampusBackground from './core/ui/CampusBackground';
import AppShell from './core/ui/AppShell';
import LandingPage from './modules/landing/LandingPage';
import DashboardPage from './modules/dashboard/DashboardPage';
import EventsPage from './modules/evenements/EventsPage';
import CompetitionsPage from './modules/competitionEquipe/CompetitionsPage';
import PlanningPage from './modules/planning/PlanningPage';
import PartnersPage from './modules/sponsors/PartnersPage';
import LogisticsPage from './modules/logistique/LogisticsPage';
import SpeakersFeedbackPage from './modules/feedback/SpeakersFeedbackPage';
import LoyaltyPage from './modules/fidelite/LoyaltyPage';

function AppRoutes() {
  const { initialized, authenticated } = useAuth();

  if (!initialized) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <CampusBackground />
        <LoadingState label="Connexion au portail ESPRIT Campus..." />
      </div>
    );
  }

  if (!authenticated) {
    return <LandingPage />;
  }

  return (
    <Routes>
      <Route element={<AppShell />}>
        <Route path="/" element={<DashboardPage />} />
        <Route path="/evenements" element={<EventsPage />} />
        <Route path="/competitions" element={<CompetitionsPage />} />
        <Route path="/planning" element={<PlanningPage />} />
        <Route path="/partenaires" element={<PartnersPage />} />
        <Route path="/logistique" element={<LogisticsPage />} />
        <Route path="/intervenants" element={<SpeakersFeedbackPage />} />
        <Route path="/fidelite" element={<LoyaltyPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}

export default function App() {
  return (
    <ThemeProvider>
      <BrowserRouter>
        <AuthProvider>
          <ToastProvider>
            <AppRoutes />
          </ToastProvider>
        </AuthProvider>
      </BrowserRouter>
    </ThemeProvider>
  );
}
