import React from 'react';
import { useTheme } from '../theme/ThemeContext';

/**
 * Arrière-plan atmosphérique Glassy universitaire (adaptatif Clair / Sombre) :
 * - Sombre : #0c1017 assorti au thème Keycloak ESPRIT + facettes et halos carmin
 * - Clair : #f4f6fb lumineux + trame architecturale et arches campus subtiles
 */
export default function CampusBackground() {
  const { isDark } = useTheme();

  return (
    <div
      aria-hidden="true"
      className={`pointer-events-none fixed inset-0 -z-10 overflow-hidden transition-colors duration-300 ${
        isDark ? 'bg-[#0c1017]' : 'bg-[#f4f6fb]'
      }`}
    >
      {/* Trame architecturale d'ingénierie */}
      <div className="campus-grid-pattern absolute inset-0" />

      {/* Halos lumineux */}
      <div
        className="absolute -right-28 -top-28 h-[560px] w-[560px] rounded-full blur-3xl"
        style={{
          background: isDark
            ? 'radial-gradient(circle, rgba(200, 16, 46, 0.22) 0%, rgba(200, 16, 46, 0.05) 44%, transparent 72%)'
            : 'radial-gradient(circle, rgba(200, 16, 46, 0.12) 0%, rgba(200, 16, 46, 0.03) 48%, transparent 72%)',
        }}
      />
      <div
        className="absolute -bottom-44 -left-32 h-[640px] w-[640px] rounded-full blur-3xl"
        style={{
          background: isDark
            ? 'radial-gradient(circle, rgba(37, 99, 235, 0.16) 0%, rgba(30, 58, 138, 0.06) 45%, transparent 72%)'
            : 'radial-gradient(circle, rgba(30, 58, 138, 0.10) 0%, rgba(56, 189, 248, 0.05) 45%, transparent 72%)',
        }}
      />

      {/* Géométrie & arches du campus */}
      <svg
        className={`absolute inset-0 h-full w-full ${isDark ? 'opacity-[0.42]' : 'opacity-[0.36]'}`}
        viewBox="0 0 1440 900"
        fill="none"
        preserveAspectRatio="xMidYMid slice"
      >
        <defs>
          <linearGradient id="campusArcAdaptive" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#c8102e" stopOpacity={isDark ? '0.34' : '0.20'} />
            <stop offset="55%" stopColor={isDark ? '#94a3b8' : '#334155'} stopOpacity="0.12" />
            <stop offset="100%" stopColor="#3b82f6" stopOpacity={isDark ? '0.22' : '0.15'} />
          </linearGradient>
        </defs>

        {isDark && (
          <>
            <polygon points="0,0 420,0 180,290 0,180" fill="rgba(255,255,255,0.015)" />
            <polygon points="1440,0 1060,0 1280,340 1440,210" fill="rgba(200,16,46,0.03)" />
            <polygon points="0,900 360,900 140,620 0,720" fill="rgba(37,99,235,0.022)" />
          </>
        )}

        <circle cx="1220" cy="180" r="240" stroke="url(#campusArcAdaptive)" strokeWidth="1.15" />
        <circle cx="1220" cy="180" r="340" stroke="url(#campusArcAdaptive)" strokeWidth="0.85" strokeDasharray="6 8" />
        <circle cx="1220" cy="180" r="450" stroke="url(#campusArcAdaptive)" strokeWidth="0.65" />

        <path
          d="M840 900 L840 700 Q920 620 1000 700 L1000 900 M1030 900 L1030 660 Q1125 570 1220 660 L1220 900 M1250 900 L1250 710 Q1330 635 1410 710 L1410 900"
          stroke={isDark ? '#94a3b8' : '#64748b'}
          strokeOpacity="0.16"
          strokeWidth="1.2"
        />
        <path
          d="M-40 260 L340 -40 M-40 360 L460 -40 M-40 460 L580 -40"
          stroke="#94a3b8"
          strokeOpacity="0.12"
          strokeWidth="1"
        />
      </svg>
    </div>
  );
}
