import React, { useCallback, useEffect, useState } from 'react';
import { Award, Gift, Sparkles, Trophy, Plus, History } from 'lucide-react';
import { fideliteApi } from './fideliteApi';
import { formatErrorMessage } from '../../core/http/api';
import { useAuth } from '../../core/auth/AuthContext';
import {
  PageHeader,
  Modal,
  EmptyState,
  LoadingState,
  useToast,
} from '../../core/ui/UI';

const REWARD_CATS = ['SWEAT', 'GOODIES', 'CERTIFICATION'];

export default function LoyaltyPage() {
  const { user, isOrganizer } = useAuth();
  const { notify } = useToast();

  const [account, setAccount] = useState(null);
  const [movements, setMovements] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [rewards, setRewards] = useState([]);
  const [loading, setLoading] = useState(true);
  const [openReward, setOpenReward] = useState(false);

  const [rewardForm, setRewardForm] = useState({
    nom: '',
    categorie: 'GOODIES',
    partenaire: 'ESPRIT Campus',
    coutPoints: 200,
    stock: 20,
  });

  const loadAll = useCallback(async () => {
    setLoading(true);
    const participantId = user?.id || 1;
    const [acc, mov, lb, rew] = await Promise.allSettled([
      fideliteApi.getMyAccount().catch(() => fideliteApi.getAccount(participantId)),
      fideliteApi.getMyMovements().catch(() => fideliteApi.getAccountMovements(participantId)),
      fideliteApi.getLeaderboard(),
      fideliteApi.listRewards(),
    ]);
    setAccount(acc.status === 'fulfilled' ? acc.value : null);
    setMovements(mov.status === 'fulfilled' && Array.isArray(mov.value) ? mov.value : []);
    setLeaderboard(lb.status === 'fulfilled' && Array.isArray(lb.value) ? lb.value : []);
    setRewards(rew.status === 'fulfilled' && Array.isArray(rew.value) ? rew.value : []);
    setLoading(false);
  }, [user?.id]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleRedeem = async (reward) => {
    try {
      const res = await fideliteApi.redeemReward(reward.id);
      notify(
        'Récompense débloquée !',
        `${res.recompense || reward.nom} obtenue · Solde restant : ${res.soldeRestant} pts.`
      );
      loadAll();
    } catch (err) {
      notify('Échange impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleCreateReward = async (e) => {
    e.preventDefault();
    try {
      await fideliteApi.createReward({
        ...rewardForm,
        coutPoints: Number(rewardForm.coutPoints),
        stock: Number(rewardForm.stock),
      });
      notify('Récompense ajoutée', `« ${rewardForm.nom} » est disponible au catalogue.`);
      setRewardForm({
        nom: '',
        categorie: 'GOODIES',
        partenaire: 'ESPRIT Campus',
        coutPoints: 200,
        stock: 20,
      });
      setOpenReward(false);
      loadAll();
    } catch (err) {
      notify('Ajout impossible', formatErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingState label="Chargement de votre espace fidélité..." />;

  return (
    <div>
      <PageHeader
        eyebrow="Programme d’Engagement"
        title="Fidélité & Récompenses"
        subtitle="Votre participation aux événements et vos victoires en hackathon vous rapportent automatiquement des points échangeables."
        actions={
          isOrganizer && (
            <button onClick={() => setOpenReward(true)} className="btn-primary">
              <Plus className="h-4 w-4" />
              Ajouter une récompense
            </button>
          )
        }
      />

      {/* Carte Solde + Classement */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="glass-card relative overflow-hidden rounded-3xl p-6 lg:col-span-5">
          <p className="text-xs font-semibold uppercase tracking-wider text-crimson-400">
            Mon statut campus
          </p>
          <div className="mt-4 flex items-baseline gap-2">
            <span className="font-display text-4xl font-extrabold text-white">
              {account?.points ?? 0}
            </span>
            <span className="text-sm font-semibold text-slate-400">points</span>
          </div>
          <div className="mt-3 inline-flex items-center gap-1.5 rounded-full bg-amber-500/15 px-3 py-1 text-xs font-bold text-amber-200">
            <Award className="h-4 w-4 text-amber-500" />
            Niveau {account?.niveau || 'BRONZE'}
          </div>

          <div className="mt-6 border-t border-white/10 pt-4">
            <p className="mb-2.5 flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-slate-400">
              <History className="h-3.5 w-3.5" />
              Derniers mouvements
            </p>
            {movements.length === 0 ? (
              <p className="text-xs text-slate-400">
                Participez à un événement ou remportez un hackathon pour voir vos gains ici.
              </p>
            ) : (
              <div className="space-y-2">
                {movements.slice(0, 4).map((m, idx) => (
                  <div
                    key={m.id || idx}
                    className="flex items-center justify-between rounded-xl bg-white/[0.04] border border-white/[0.08] px-3 py-2 text-xs"
                  >
                    <span className="truncate text-slate-200">
                      {m.motif || String(m.action || 'Activité campus').replaceAll('_', ' ')}
                    </span>
                    <span
                      className={`font-bold ${
                        (m.points || 0) >= 0 ? 'text-emerald-400' : 'text-rose-400'
                      }`}
                    >
                      {(m.points || 0) >= 0 ? `+${m.points}` : m.points} pts
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Classement */}
        <div className="glass-card rounded-3xl p-6 lg:col-span-7">
          <div className="mb-4 flex items-center gap-2">
            <Trophy className="h-5 w-5 text-crimson-400" />
            <h2 className="font-display text-lg font-bold text-white">
              Classement Engagement Campus
            </h2>
          </div>

          {leaderboard.length === 0 ? (
            <p className="py-10 text-center text-sm text-slate-400">
              Le classement s’actualise dès les premières participations et victoires.
            </p>
          ) : (
            <div className="space-y-2.5">
              {leaderboard.slice(0, 8).map((entry, idx) => (
                <div
                  key={entry.participantId || idx}
                  className={`flex items-center justify-between rounded-2xl px-4 py-3 text-sm ${
                    idx === 0
                      ? 'border border-amber-500/35 bg-amber-500/12'
                      : 'bg-white/[0.04] border border-white/[0.08] shadow-sm'
                  }`}
                >
                  <div className="flex items-center gap-3">
                    <span
                      className={`flex h-7 w-7 items-center justify-center rounded-full text-xs font-bold ${
                        idx === 0
                          ? 'bg-amber-500 text-white'
                          : idx === 1
                            ? 'bg-slate-400 text-white'
                            : idx === 2
                              ? 'bg-amber-700 text-white'
                              : 'bg-white/[0.08] text-slate-200'
                      }`}
                    >
                      #{entry.rang || idx + 1}
                    </span>
                    <div>
                      <p className="font-semibold text-white">
                        Étudiant #{entry.participantId}
                      </p>
                      <p className="text-[11px] text-slate-400">Niveau {entry.niveau}</p>
                    </div>
                  </div>
                  <span className="inline-flex items-center gap-1 font-display font-bold text-white">
                    <Sparkles className="h-4 w-4 text-amber-500" />
                    {entry.points} pts
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Catalogue Récompenses */}
      <section className="mt-8">
        <h2 className="mb-4 font-display text-lg font-bold text-white">
          Catalogue des Récompenses ({rewards.length})
        </h2>
        {rewards.length === 0 ? (
          <EmptyState
            icon={Gift}
            title="Aucune récompense disponible"
            description="Les avantages campus et partenaires apparaîtront ici dès leur mise en ligne."
          />
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {rewards.map((rew) => (
              <div
                key={rew.id}
                className="glass-card glass-card-hover flex flex-col justify-between rounded-3xl p-5"
              >
                <div>
                  <div className="flex items-center justify-between">
                    <span className="rounded-full bg-white/[0.08] px-2.5 py-0.5 text-[10px] font-semibold uppercase tracking-wider text-slate-300">
                      {rew.categorie || 'AVANTAGE'}
                    </span>
                    <span className="text-xs font-semibold text-slate-400">
                      Stock : {rew.stock ?? '—'}
                    </span>
                  </div>
                  <h3 className="mt-3 font-display text-base font-bold text-white">
                    {rew.nom}
                  </h3>
                  {rew.partenaire && (
                    <p className="mt-1 text-xs text-slate-400">Offert par {rew.partenaire}</p>
                  )}
                </div>

                <div className="mt-5 flex items-center justify-between border-t border-white/10 pt-4">
                  <span className="font-display text-lg font-extrabold text-crimson-400">
                    {rew.coutPoints} pts
                  </span>
                  <button
                    onClick={() => handleRedeem(rew)}
                    className="btn-primary py-1.5 text-xs"
                  >
                    <Gift className="h-3.5 w-3.5" />
                    Échanger
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      <Modal open={openReward} onClose={() => setOpenReward(false)} title="Nouvelle récompense">
        <form onSubmit={handleCreateReward} className="space-y-3.5">
          <input
            required
            className="glass-input"
            placeholder="Nom (ex. Sweat ESPRIT, Pass Formation Cloud...)"
            value={rewardForm.nom}
            onChange={(e) => setRewardForm({ ...rewardForm, nom: e.target.value })}
          />
          <div className="grid grid-cols-2 gap-3">
            <select
              className="glass-input"
              value={rewardForm.categorie}
              onChange={(e) => setRewardForm({ ...rewardForm, categorie: e.target.value })}
            >
              {REWARD_CATS.map((c) => (
                <option key={c} value={c}>
                  {c.replaceAll('_', ' ')}
                </option>
              ))}
            </select>
            <input
              className="glass-input"
              placeholder="Partenaire"
              value={rewardForm.partenaire}
              onChange={(e) => setRewardForm({ ...rewardForm, partenaire: e.target.value })}
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <input
              type="number"
              min={1}
              required
              className="glass-input"
              placeholder="Coût en points"
              value={rewardForm.coutPoints}
              onChange={(e) => setRewardForm({ ...rewardForm, coutPoints: e.target.value })}
            />
            <input
              type="number"
              min={1}
              required
              className="glass-input"
              placeholder="Stock"
              value={rewardForm.stock}
              onChange={(e) => setRewardForm({ ...rewardForm, stock: e.target.value })}
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenReward(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Publier la récompense
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
