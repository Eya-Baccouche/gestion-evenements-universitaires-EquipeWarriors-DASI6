import React from 'react';
import {
  GraduationCap,
  CalendarDays,
  Trophy,
  Building2,
  Handshake,
  Award,
  Users,
  ArrowRight,
  Sparkles,
  CheckCircle2,
  ShieldCheck,
} from 'lucide-react';
import { useAuth } from '../../core/auth/AuthContext';
import { ThemeToggle } from '../../core/theme/ThemeContext';
import CampusBackground from '../../core/ui/CampusBackground';

const PILLARS = [
  {
    icon: CalendarDays,
    title: 'Événements & Inscriptions',
    text: 'Conférences, forums entreprises, ateliers et hackathons avec suivi des places en temps réel.',
  },
  {
    icon: Trophy,
    title: 'Hackathons & Smart Matching',
    text: 'Formation d’équipes par compétences, dépôt des projets, jury pondéré et podium officiel.',
  },
  {
    icon: Building2,
    title: 'Salles & Logistique Campus',
    text: 'Réservation des amphithéâtres, contrôle automatique des créneaux, prêt de kits IoT et stands.',
  },
  {
    icon: Handshake,
    title: 'Partenaires & Fidélité',
    text: 'Gestion des conventions sponsors, stands dédiés et programme d’engagement étudiant récompensé.',
  },
];

const CAMPUS_ROLES = [
  {
    role: 'Étudiants & Participants',
    points: [
      'S’inscrire aux événements du campus',
      'Rejoindre une équipe ou trouver des coéquipiers',
      'Cumuler des points et débloquer des récompenses',
    ],
  },
  {
    role: 'Organisateurs & Clubs',
    points: [
      'Publier un événement et réserver les salles',
      'Piloter les concours, le matériel et les stands',
      'Clôturer les hackathons et publier le podium',
    ],
  },
  {
    role: 'Jurys, Intervenants & Sponsors',
    points: [
      'Évaluer les projets selon des critères pondérés',
      'Gérer ses interventions et avis participants',
      'Choisir un pack partenaire et suivre son stand',
    ],
  },
];

export default function LandingPage() {
  const { login, register, authError } = useAuth();

  return (
    <div className="relative min-h-screen">
      <CampusBackground />

      {/* Navbar Vitrine Dark Glassy */}
      <header className="sticky top-0 z-30 px-4 pt-4 sm:px-8">
        <div className="glass-panel mx-auto flex max-w-6xl items-center justify-between rounded-2xl px-5 py-3.5">
          <div className="flex items-center gap-3">
            <div className="esprit-logo-badge flex items-center rounded-xl px-3 py-1.5">
              <img
                src="/esprit-logo.png"
                alt="ESPRIT — École Supérieure Privée d'Ingénierie et de Technologies"
                className="h-9 w-auto object-contain sm:h-10"
              />
            </div>
            <div className="hidden border-l border-white/15 pl-3 md:block">
              <p className="font-display text-xs font-bold uppercase tracking-wider text-crimson-400">
                Portail Campus
              </p>
              <p className="text-[11px] font-medium text-slate-400">
                Vie Universitaire & Événements
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            <ThemeToggle />
            <button onClick={register} className="btn-secondary hidden sm:inline-flex">
              Créer un compte
            </button>
            <button onClick={login} className="btn-primary">
              Se connecter
              <ArrowRight className="h-4 w-4" />
            </button>
          </div>
        </div>
      </header>

      {/* Hero Éditorial Dark Glassy */}
      <main className="mx-auto max-w-6xl px-4 pb-20 pt-12 sm:px-8 sm:pt-16">
        {authError && (
          <div className="mb-8 rounded-2xl border border-amber-500/35 bg-amber-500/10 px-4 py-3 text-sm text-amber-200 backdrop-blur-md">
            {authError}
          </div>
        )}

        <section className="grid items-center gap-10 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <span className="inline-flex items-center gap-2 rounded-full border border-crimson-500/30 bg-crimson-500/10 px-3.5 py-1.5 text-xs font-semibold text-crimson-300 backdrop-blur-md">
              <Sparkles className="h-3.5 w-3.5" />
              Année universitaire 2026 – 2027 · Campus El Ghazala
            </span>

            <h1 className="mt-5 font-display text-4xl font-extrabold leading-[1.1] text-white sm:text-5xl">
              Toute la vie événementielle du campus,{' '}
              <span className="bg-gradient-to-r from-crimson-400 to-crimson-600 bg-clip-text text-transparent">
                orchestrée au même endroit.
              </span>
            </h1>

            <p className="mt-5 max-w-xl text-base leading-relaxed text-slate-400">
              Des hackathons aux forums partenaires, découvrez le calendrier universitaire,
              constituez votre équipe, réservez les espaces et valorisez votre engagement
              tout au long de l’année.
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-3.5">
              <button onClick={login} className="btn-primary px-6 py-3 text-base">
                Accéder à mon espace
                <ArrowRight className="h-4 w-4" />
              </button>
              <button onClick={register} className="btn-secondary px-5 py-3 text-base">
                Créer un compte
              </button>
            </div>

            <div className="mt-8 flex flex-wrap items-center gap-6 text-xs font-medium text-slate-400">
              <span className="inline-flex items-center gap-1.5">
                <ShieldCheck className="h-4 w-4 text-crimson-400" />
                Connexion unifiée ESPRIT
              </span>
              <span className="inline-flex items-center gap-1.5">
                <Users className="h-4 w-4 text-crimson-400" />
                Étudiants · Clubs · Jurys · Sponsors
              </span>
              <span className="inline-flex items-center gap-1.5">
                <Award className="h-4 w-4 text-crimson-400" />
                Programme Fidélité Campus
              </span>
            </div>
          </div>

          {/* Carte Aperçu Dark Glassy Campus */}
          <div className="lg:col-span-5">
            <div className="glass-card relative overflow-hidden rounded-3xl border-t-2 border-t-crimson-600 p-6">
              <div className="flex items-center justify-between border-b border-white/10 pb-4">
                <div>
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-crimson-400">
                    À la une sur le campus
                  </p>
                  <h2 className="mt-1 font-display text-lg font-bold text-white">
                    Saison des Hackathons & Forums
                  </h2>
                </div>
                <div className="flex h-11 w-11 items-center justify-center rounded-2xl border border-crimson-500/25 bg-crimson-500/15 text-crimson-400">
                  <Trophy className="h-5 w-5" />
                </div>
              </div>

              <div className="mt-5 space-y-3">
                {[
                  {
                    badge: 'Hackathon',
                    title: 'Nuit de l’Info & Innovation IA',
                    meta: 'Bloc K · Équipes de 3 à 5 étudiants · Jury mixte',
                  },
                  {
                    badge: 'Forum',
                    title: 'Journée Entreprises & Partenaires',
                    meta: 'Hall Principal · Stands entreprises & conférences',
                  },
                  {
                    badge: 'Atelier',
                    title: 'Laboratoire IoT & Robotique',
                    meta: 'Salles TP · Kits matériels mis à disposition',
                  },
                ].map((item) => (
                  <div
                    key={item.title}
                    className="rounded-2xl border border-white/[0.08] bg-white/[0.04] p-3.5 transition hover:border-white/15 hover:bg-white/[0.06]"
                  >
                    <span className="inline-block rounded-full border border-white/10 bg-white/[0.07] px-2.5 py-0.5 text-[10px] font-semibold uppercase tracking-wider text-slate-300">
                      {item.badge}
                    </span>
                    <p className="mt-1.5 text-sm font-bold text-white">{item.title}</p>
                    <p className="mt-0.5 text-xs text-slate-400">{item.meta}</p>
                  </div>
                ))}
              </div>

              <button
                onClick={login}
                className="btn-primary mt-5 w-full py-3"
              >
                Se connecter pour participer
                <ArrowRight className="h-4 w-4" />
              </button>
            </div>
          </div>
        </section>

        {/* Piliers */}
        <section id="decouvrir" className="mt-20 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {PILLARS.map(({ icon: Icon, title, text }) => (
            <div key={title} className="glass-card glass-card-hover rounded-3xl p-6">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl border border-crimson-500/25 bg-crimson-500/15 text-crimson-400">
                <Icon className="h-5 w-5" />
              </div>
              <h3 className="mt-4 font-display text-base font-bold text-white">
                {title}
              </h3>
              <p className="mt-2 text-sm leading-relaxed text-slate-400">{text}</p>
            </div>
          ))}
        </section>

        {/* Espaces par profil */}
        <section className="mt-16 grid gap-5 lg:grid-cols-3">
          {CAMPUS_ROLES.map((item) => (
            <div key={item.role} className="glass-card rounded-3xl p-6">
              <h3 className="font-display text-base font-bold text-white">
                {item.role}
              </h3>
              <ul className="mt-4 space-y-2.5">
                {item.points.map((pt) => (
                  <li key={pt} className="flex items-start gap-2.5 text-sm text-slate-300">
                    <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-crimson-400" />
                    <span>{pt}</span>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </section>
      </main>

      <footer className="border-t border-white/10 py-6 text-center text-xs text-slate-500">
        ESPRIT — École Supérieure Privée d’Ingénierie et de Technologies · Portail Vie Universitaire
      </footer>
    </div>
  );
}
