import React, { useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import {
  LayoutDashboard,
  CalendarDays,
  Trophy,
  Building2,
  Handshake,
  Package,
  MessageSquareQuote,
  Award,
  LogOut,
  Menu,
  X,
  GraduationCap,
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { ThemeToggle } from '../theme/ThemeContext';
import CampusBackground from './CampusBackground';

const NAV_ITEMS = [
  { to: '/', label: 'Tableau de bord', icon: LayoutDashboard, end: true },
  { to: '/evenements', label: 'Événements', icon: CalendarDays },
  { to: '/competitions', label: 'Compétitions & Équipes', icon: Trophy },
  { to: '/planning', label: 'Planning & Salles', icon: Building2 },
  { to: '/partenaires', label: 'Partenaires & Sponsors', icon: Handshake },
  { to: '/logistique', label: 'Logistique & Stands', icon: Package },
  { to: '/intervenants', label: 'Intervenants & Avis', icon: MessageSquareQuote },
  { to: '/fidelite', label: 'Fidélité & Récompenses', icon: Award },
];

export default function AppShell() {
  const { user, logout } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);

  const navContent = (
    <div className="flex h-full flex-col">
      {/* Logo officiel ESPRIT + Toggle Thème */}
      <div className="flex items-center justify-between gap-2 px-4 pb-5 pt-4">
        <div className="flex min-w-0 items-center gap-2.5">
          <div className="esprit-logo-badge flex items-center rounded-xl px-2.5 py-1.5">
            <img
              src="/esprit-logo.png"
              alt="ESPRIT — École Supérieure Privée d'Ingénierie et de Technologies"
              className="h-9 w-auto object-contain"
            />
          </div>
        </div>
        <ThemeToggle compact />
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-1 px-3">
        {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            onClick={() => setMobileOpen(false)}
            className={({ isActive }) =>
              `group flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                isActive
                  ? 'bg-gradient-to-r from-crimson-600 to-crimson-500 text-white shadow-crimson'
                  : 'text-slate-400 hover:bg-white/[0.06] hover:text-white'
              }`
            }
          >
            <Icon className="h-[18px] w-[18px] shrink-0" />
            <span className="truncate">{label}</span>
          </NavLink>
        ))}
      </nav>

      {/* Profil utilisateur en bas de sidebar */}
      <div className="mt-auto border-t border-white/10 p-3">
        <div className="flex items-center gap-3 rounded-2xl border border-white/10 bg-white/[0.04] p-2.5">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-crimson-500/20 font-display text-xs font-bold text-crimson-300 ring-1 ring-crimson-500/35">
            {user?.initials || 'EC'}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-xs font-bold text-white">
              {user?.name || 'Membre Campus'}
            </p>
            <p className="truncate text-[11px] font-medium text-crimson-400">
              {user?.roleLabel || 'Campus'}
            </p>
          </div>
          <button
            onClick={logout}
            title="Se déconnecter"
            className="rounded-lg p-1.5 text-slate-400 transition hover:bg-crimson-500/15 hover:text-crimson-300"
          >
            <LogOut className="h-4 w-4" />
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen">
      <CampusBackground />

      {/* Sidebar Desktop */}
      <aside className="glass-panel fixed inset-y-3 left-3 z-30 hidden w-64 rounded-3xl lg:block">
        {navContent}
      </aside>

      {/* Topbar Mobile */}
      <header className="glass-panel sticky top-0 z-30 flex items-center justify-between px-4 py-2.5 lg:hidden">
        <div className="esprit-logo-badge flex items-center rounded-xl px-2 py-1">
          <img
            src="/esprit-logo.png"
            alt="ESPRIT"
            className="h-7 w-auto object-contain"
          />
        </div>
        <div className="flex items-center gap-2">
          <ThemeToggle compact />
          <button
            onClick={() => setMobileOpen(true)}
            className="rounded-xl p-2 text-slate-300 hover:bg-white/10"
          >
            <Menu className="h-5 w-5" />
          </button>
        </div>
      </header>

      {/* Drawer Mobile */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-black/65 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <div className="glass-panel relative z-10 h-full w-72 bg-[#121722]/95">
            <button
              onClick={() => setMobileOpen(false)}
              className="absolute right-3 top-4 rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
            >
              <X className="h-5 w-5" />
            </button>
            {navContent}
          </div>
        </div>
      )}

      {/* Contenu principal */}
      <main className="min-h-screen px-4 py-6 sm:px-6 lg:ml-[276px] lg:px-8 lg:py-8">
        <div className="mx-auto max-w-7xl">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
