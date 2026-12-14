import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowUpRight, Award, Building2, CalendarDays, Handshake, MapPin, Package, Sparkles, Trophy, Users } from 'lucide-react';
import { competitionsApi } from '../competitionEquipe/competitionsApi';
import { evenementsApi } from '../evenements/evenementsApi';
import { fideliteApi } from '../fidelite/fideliteApi';
import { logistiqueApi } from '../logistique/logistiqueApi';
import { sponsorsApi } from '../sponsors/sponsorsApi';
import { PageHeader, StatCard, StatusBadge, LoadingState } from '../../core/ui/UI';
import { useAuth } from '../../core/auth/AuthContext';

export default function DashboardPage() {
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [data, setData] = useState({
    events: [],
    competitions: [],
    equipment: [],
    stands: [],
    sponsors: [],
    conventions: [],
    rewards: [],
    leaderboard: [],
  });

  useEffect(() => {
    let active = true;
    Promise.allSettled([
      evenementsApi.list(),
      competitionsApi.list(),
      logistiqueApi.listEquipment(),
      logistiqueApi.listStands(),
      sponsorsApi.listSponsors(),
      sponsorsApi.listConventions(),
      fideliteApi.listRewards(),
      fideliteApi.getLeaderboard(),
    ]).then(([ev, comp, eq, st, sp, conv, rew, lb]) => {
      if (!active) return;
      const toArr = (res) => (res.status === 'fulfilled' && Array.isArray(res.value) ? res.value : []);
      setData({
        events: toArr(ev),
        competitions: toArr(comp),
        equipment: toArr(eq),
        stands: toArr(st),
        sponsors: toArr(sp),
        conventions: toArr(conv),
        rewards: toArr(rew),
        leaderboard: toArr(lb),
      });
      setLoading(false);
    });
    return () => {
      active = false;
    };
  }, []);

  if (loading) return <LoadingState label="Préparation de votre tableau de bord..." />;

  const availableStands = data.stands.filter((s) => !s.evenementId && !s.sponsorId).length;
  const totalAvailableEquipment = data.equipment.reduce(
    (sum, item) => sum + (Number(item.quantiteDisponible) || 0),
    0
  );

  return (
    <div>
      <PageHeader
        eyebrow={`Espace ${user?.roleLabel || 'Campus'}`}
        title={`Bonjour, ${user?.name || 'Membre ESPRIT'}`}
        subtitle="Retrouvez en un coup d’œil l’activité du campus : événements à venir, concours ouverts, partenaires et ressources disponibles."
        actions={
          <>
            <Link to="/evenements" className="btn-secondary">
              <CalendarDays className="h-4 w-4" />
              Calendrier
            </Link>
            <Link to="/competitions" className="btn-primary">
              <Trophy className="h-4 w-4" />
              Compétitions
            </Link>
          </>
        }
      />

      {/* Indicateurs clés */}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Compétitions & Hackathons"
          value={data.competitions.length}
          hint={`${data.competitions.filter((c) => ['INSCRIPTION_OUVERTE', 'EN_COURS', 'EVALUATION'].includes(c.statut)).length} actif(s) en ce moment`}
          icon={Trophy}
          accent="crimson"
        />
        <StatCard
          label="Événements Campus"
          value={data.events.length}
          hint="Conférences, ateliers & forums"
          icon={CalendarDays}
          accent="sky"
        />
        <StatCard
          label="Partenaires & Conventions"
          value={data.sponsors.length}
          hint={`${data.conventions.length} convention(s) enregistrée(s)`}
          icon={Handshake}
          accent="emerald"
        />
        <StatCard
          label="Logistique & Stands"
          value={`${totalAvailableEquipment} unités`}
          hint={`${availableStands} stand(s) disponible(s)`}
          icon={Package}
          accent="amber"
        />
      </div>

      {/* Section principale 2 colonnes */}
      <div className="mt-7 grid gap-6 lg:grid-cols-12">
        {/* Compétitions récentes */}
        <section className="glass-card rounded-3xl p-6 lg:col-span-7">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="font-display text-lg font-bold text-white">
                Compétitions & Hackathons
              </h2>
              <p className="text-xs text-slate-400">
                Suivez les concours ouverts, les équipes et les classements
              </p>
            </div>
            <Link
              to="/competitions"
              className="inline-flex items-center gap-1 text-xs font-semibold text-crimson-400 hover:text-crimson-300"
            >
              Tout voir <ArrowUpRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          {data.competitions.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-white/10 bg-white/[0.025] p-8 text-center text-sm text-slate-400">
              Aucune compétition publiée pour le moment.
            </div>
          ) : (
            <div className="space-y-3">
              {data.competitions.slice(0, 4).map((comp) => (
                <Link
                  key={comp.id}
                  to={`/competitions?id=${comp.id}`}
                  className="flex items-center justify-between gap-4 rounded-2xl border border-white/[0.08] bg-white/[0.04] p-4 shadow-sm transition hover:border-crimson-500/40 hover:bg-white/[0.08]"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="truncate text-sm font-bold text-white">
                        {comp.titre}
                      </p>
                      <StatusBadge status={comp.statut} />
                    </div>
                    <p className="mt-1 truncate text-xs text-slate-400">
                      {comp.description || 'Concours universitaire ouvert aux équipes du campus'}
                    </p>
                  </div>
                  <div className="shrink-0 text-right text-xs text-slate-400">
                    <span className="inline-flex items-center gap-1 font-medium text-slate-200">
                      <Users className="h-3.5 w-3.5 text-crimson-400" />
                      {comp.tailleEquipeMin}–{comp.tailleEquipeMax} membres
                    </span>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </section>

        {/* Accès rapides & Classement fidélité */}
        <div className="space-y-6 lg:col-span-5">
          <section className="glass-card rounded-3xl p-6">
            <h2 className="font-display text-lg font-bold text-white">
              Accès rapides
            </h2>
            <div className="mt-4 grid grid-cols-2 gap-3">
              {[
                { to: '/planning', label: 'Réserver une salle', icon: Building2 },
                { to: '/logistique', label: 'Emprunter du matériel', icon: Package },
                { to: '/partenaires', label: 'Conventions & Packs', icon: Handshake },
                { to: '/fidelite', label: 'Récompenses', icon: Award },
              ].map(({ to, label, icon: Icon }) => (
                <Link
                  key={to}
                  to={to}
                  className="flex flex-col gap-2 rounded-2xl border border-white/[0.08] bg-white/[0.04] p-3.5 text-left shadow-sm transition hover:border-crimson-500/40 hover:bg-white/[0.08]"
                >
                  <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-crimson-500/15 text-crimson-400">
                    <Icon className="h-4 w-4" />
                  </div>
                  <span className="text-xs font-semibold text-slate-100">{label}</span>
                </Link>
              ))}
            </div>
          </section>

          <section className="glass-card rounded-3xl p-6">
            <div className="mb-3 flex items-center justify-between">
              <h2 className="font-display text-base font-bold text-white">
                Top Engagement Campus
              </h2>
              <Link
                to="/fidelite"
                className="text-xs font-semibold text-crimson-400 hover:text-crimson-300"
              >
                Classement →
              </Link>
            </div>
            {data.leaderboard.length === 0 ? (
              <p className="text-xs text-slate-400">
                Participez aux événements et remportez des compétitions pour gagner des points.
              </p>
            ) : (
              <div className="space-y-2.5">
                {data.leaderboard.slice(0, 3).map((entry, idx) => (
                  <div
                    key={entry.participantId || idx}
                    className="flex items-center justify-between rounded-xl bg-white/[0.04] border border-white/[0.08] px-3.5 py-2.5 text-xs"
                  >
                    <div className="flex items-center gap-2.5">
                      <span className="flex h-6 w-6 items-center justify-center rounded-full bg-crimson-500/15 font-bold text-crimson-300">
                        #{entry.rang || idx + 1}
                      </span>
                      <span className="font-semibold text-slate-100">
                        Membre #{entry.participantId}
                      </span>
                    </div>
                    <span className="inline-flex items-center gap-1 font-bold text-white">
                      <Sparkles className="h-3.5 w-3.5 text-amber-500" />
                      {entry.points} pts
                    </span>
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>
      </div>

      {/* Aperçu Stands disponibles */}
      {data.stands.length > 0 && (
        <section className="glass-card mt-6 rounded-3xl p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="font-display text-base font-bold text-white">
              Stands & Espaces Partenaires
            </h2>
            <Link
              to="/logistique"
              className="text-xs font-semibold text-crimson-400 hover:text-crimson-300"
            >
              Gérer les stands →
            </Link>
          </div>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {data.stands.slice(0, 4).map((stand) => {
              const reserved = Boolean(stand.evenementId || stand.sponsorId);
              return (
                <div
                  key={stand.id}
                  className="rounded-2xl border border-white/[0.08] bg-white/[0.04] p-4 shadow-sm"
                >
                  <div className="flex items-center justify-between">
                    <span className="font-display text-sm font-bold text-white">
                      {stand.code}
                    </span>
                    <StatusBadge status={reserved ? 'RESERVE' : 'DISPONIBLE'} />
                  </div>
                  <p className="mt-1.5 flex items-center gap-1 text-xs text-slate-400">
                    <MapPin className="h-3.5 w-3.5" />
                    {stand.zone} · {stand.surfaceM2} m²
                  </p>
                  {stand.nomEntreprise && (
                    <p className="mt-2 text-xs font-semibold text-crimson-300">
                      {stand.nomEntreprise}
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        </section>
      )}
    </div>
  );
}
