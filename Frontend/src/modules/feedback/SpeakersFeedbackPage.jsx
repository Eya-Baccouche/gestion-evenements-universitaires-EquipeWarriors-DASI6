import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  MessageSquareQuote,
  Star,
  UserCheck,
  Search,
  Send,
  Plus,
  CalendarPlus,
  Clock,
} from 'lucide-react';
import { feedbackApi } from './feedbackApi';
import { evenementsApi } from '../evenements/evenementsApi';
import { formatErrorMessage } from '../../core/http/api';
import { useAuth } from '../../core/auth/AuthContext';
import {
  PageHeader,
  Modal,
  EmptyState,
  LoadingState,
  useToast,
} from '../../core/ui/UI';

export default function SpeakersFeedbackPage() {
  const { user, isOrganizer } = useAuth();
  const { notify } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();

  const tab = searchParams.get('tab') || 'speakers';
  const setTab = (nextTab) =>
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev);
        next.set('tab', nextTab);
        return next;
      },
      { replace: true }
    );
  const [speakers, setSpeakers] = useState([]);
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [unavailable, setUnavailable] = useState(false);

  const [openAddSpeaker, setOpenAddSpeaker] = useState(false);
  const [assignSpeaker, setAssignSpeaker] = useState(null);

  const [speakerForm, setSpeakerForm] = useState({
    nom: '',
    fonction: '',
    disponibilites: '',
  });
  const [assignForm, setAssignForm] = useState({
    evenementId: '',
    role: 'JURY',
  });

  const eventId = searchParams.get('event') || (events[0]?.id ? String(events[0].id) : '1');
  const setEventId = useCallback(
    (nextEventId) => {
      setSearchParams(
        (prev) => {
          const next = new URLSearchParams(prev);
          next.set('event', String(nextEventId));
          return next;
        },
        { replace: true }
      );
    },
    [setSearchParams]
  );
  const [reviews, setReviews] = useState([]);
  const [reviewForm, setReviewForm] = useState({ note: 5, commentaire: '' });

  const loadData = useCallback(async () => {
    setLoading(true);
    const [spRes, evRes] = await Promise.allSettled([
      feedbackApi.listSpeakers(),
      evenementsApi.list(),
    ]);

    if (spRes.status === 'fulfilled') {
      setSpeakers(Array.isArray(spRes.value) ? spRes.value : []);
      setUnavailable(false);
    } else {
      setUnavailable(true);
    }

    if (evRes.status === 'fulfilled' && Array.isArray(evRes.value)) {
      setEvents(evRes.value);
      if (evRes.value[0]) {
        const firstId = String(evRes.value[0].id);
        setAssignForm((prev) => (prev.evenementId ? prev : { ...prev, evenementId: firstId }));
      }
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleLoadReviews = useCallback(
    async (targetId) => {
      const id = targetId || eventId;
      if (!id) return;
      try {
        const list = await feedbackApi.listEventFeedback(id);
        setReviews(Array.isArray(list) ? list : []);
      } catch (err) {
        notify('Consultation impossible', formatErrorMessage(err), 'error');
      }
    },
    [eventId, notify]
  );

  useEffect(() => {
    if (tab === 'reviews' && eventId && !unavailable) {
      handleLoadReviews(eventId);
    }
  }, [tab, eventId, unavailable, handleLoadReviews]);

  const handleCreateSpeaker = async (e) => {
    e.preventDefault();
    try {
      await feedbackApi.createSpeaker(speakerForm);
      notify('Intervenant ajouté', `« ${speakerForm.nom} » figure maintenant dans l’annuaire.`);
      setSpeakerForm({ nom: '', fonction: '', disponibilites: '' });
      setOpenAddSpeaker(false);
      loadData();
    } catch (err) {
      notify('Ajout impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleAssignSpeaker = async (e) => {
    e.preventDefault();
    if (!assignSpeaker) return;
    try {
      await feedbackApi.createAssignment({
        intervenantId: assignSpeaker.id,
        evenementId: Number(assignForm.evenementId),
        role: assignForm.role,
      });
      notify(
        'Affectation confirmée',
        `${assignSpeaker.nom} a été affecté en tant que ${assignForm.role}.`
      );
      setAssignSpeaker(null);
    } catch (err) {
      notify('Affectation impossible', formatErrorMessage(err), 'error');
    }
  };

  const handlePostReview = async (e) => {
    e.preventDefault();
    try {
      await feedbackApi.postEventFeedback(eventId, {
        participantId: user?.id || 1,
        note: Number(reviewForm.note),
        commentaire: reviewForm.commentaire,
      });
      notify(
        'Merci pour votre avis !',
        'Votre retour a été enregistré et vos points de fidélité ont été crédités.'
      );
      setReviewForm({ note: 5, commentaire: '' });
      handleLoadReviews(eventId);
    } catch (err) {
      notify('Envoi impossible', formatErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingState label="Chargement des intervenants et avis..." />;

  return (
    <div>
      <PageHeader
        eyebrow="Communauté & Qualité"
        title="Intervenants, Jurys & Avis"
        subtitle="Gérez les conférenciers et membres de jury du campus et recueillez les avis des participants après chaque événement."
        actions={
          isOrganizer && (
            <button onClick={() => setOpenAddSpeaker(true)} className="btn-primary">
              <Plus className="h-4 w-4" />
              Nouvel intervenant
            </button>
          )
        }
      />

      <div className="mb-6 flex gap-2">
        {[
          { id: 'speakers', label: `Intervenants & Jurys (${speakers.length})` },
          { id: 'reviews', label: 'Avis & Satisfaction' },
        ].map((item) => (
          <button
            key={item.id}
            onClick={() => setTab(item.id)}
            className={`rounded-full px-4 py-1.5 text-xs font-semibold transition ${
              tab === item.id
                ? 'bg-crimson-600 text-white shadow-crimson'
                : 'glass-panel text-slate-300 hover:text-white'
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {unavailable ? (
        <EmptyState
          icon={MessageSquareQuote}
          title="L’espace intervenants et avis est momentanément indisponible"
          description="Réessayez dans quelques instants dès que le module sera actif."
          action={
            <button onClick={loadData} className="btn-secondary">
              Actualiser
            </button>
          }
        />
      ) : tab === 'speakers' ? (
        speakers.length === 0 ? (
          <EmptyState
            icon={UserCheck}
            title="Aucun intervenant répertorié"
            description="Ajoutez vos conférenciers et membres de jury pour les affecter aux événements du campus."
            action={
              isOrganizer && (
                <button onClick={() => setOpenAddSpeaker(true)} className="btn-primary">
                  <Plus className="h-4 w-4" />
                  Ajouter un intervenant
                </button>
              )
            }
          />
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {speakers.map((sp) => (
              <div
                key={sp.id}
                className="glass-card glass-card-hover flex flex-col justify-between rounded-3xl p-5"
              >
                <div>
                  <div className="flex items-center gap-3">
                    <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-crimson-500/15 font-display text-sm font-bold text-crimson-300">
                      {(sp.nom || 'IN').slice(0, 2).toUpperCase()}
                    </div>
                    <div className="min-w-0">
                      <h3 className="truncate font-display text-base font-bold text-white">
                        {sp.nom}
                      </h3>
                      <p className="truncate text-xs text-slate-400">
                        {sp.fonction || 'Intervenant Campus'}
                      </p>
                    </div>
                  </div>
                  {sp.disponibilites && (
                    <p className="mt-3 flex items-center gap-1.5 text-xs text-slate-400">
                      <Clock className="h-3.5 w-3.5 text-crimson-400" />
                      {sp.disponibilites}
                    </p>
                  )}
                </div>

                {isOrganizer && (
                  <div className="mt-4 border-t border-white/10 pt-3.5">
                    <button
                      onClick={() => setAssignSpeaker(sp)}
                      className="btn-secondary w-full py-1.5 text-xs"
                    >
                      <CalendarPlus className="h-3.5 w-3.5" />
                      Affecter à un événement
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="glass-card rounded-3xl p-6 lg:col-span-5">
            <h3 className="font-display text-base font-bold text-white">
              Donner mon avis sur un événement
            </h3>
            <form onSubmit={handlePostReview} className="mt-4 space-y-3.5">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-200">
                  Événement concerné
                </label>
                <div className="flex gap-2">
                  {events.length > 0 ? (
                    <select
                      required
                      className="glass-input flex-1"
                      value={eventId}
                      onChange={(e) => setEventId(e.target.value)}
                    >
                      {events.map((ev) => (
                        <option key={ev.id} value={ev.id}>
                          #{ev.id} · {ev.titre} ({ev.statut})
                        </option>
                      ))}
                    </select>
                  ) : (
                    <input
                      type="number"
                      min={1}
                      required
                      className="glass-input"
                      value={eventId}
                      onChange={(e) => setEventId(e.target.value)}
                    />
                  )}
                  <button
                    type="button"
                    onClick={() => handleLoadReviews(eventId)}
                    className="btn-secondary shrink-0"
                  >
                    <Search className="h-4 w-4" />
                  </button>
                </div>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-semibold text-slate-200">
                  Note globale ({reviewForm.note} / 5)
                </label>
                <div className="flex gap-1.5">
                  {[1, 2, 3, 4, 5].map((n) => (
                    <button
                      key={n}
                      type="button"
                      onClick={() => setReviewForm({ ...reviewForm, note: n })}
                      className="rounded-lg p-1.5 transition hover:bg-amber-500/15"
                    >
                      <Star
                        className={`h-6 w-6 ${
                          n <= reviewForm.note
                            ? 'fill-amber-400 text-amber-400'
                            : 'text-slate-400'
                        }`}
                      />
                    </button>
                  ))}
                </div>
              </div>

              <textarea
                required
                rows={3}
                className="glass-input"
                placeholder="Votre retour sur l’organisation, le contenu et les intervenants..."
                value={reviewForm.commentaire}
                onChange={(e) =>
                  setReviewForm({ ...reviewForm, commentaire: e.target.value })
                }
              />

              <button type="submit" className="btn-primary w-full">
                <Send className="h-4 w-4" />
                Publier mon avis
              </button>
            </form>
          </div>

          <div className="glass-card rounded-3xl p-6 lg:col-span-7">
            <h3 className="font-display text-base font-bold text-white">
              Avis publiés — {events.find((e) => String(e.id) === String(eventId))?.titre || `Événement #${eventId}`}
            </h3>
            {reviews.length === 0 ? (
              <p className="py-10 text-center text-sm text-slate-400">
                Aucun avis publié pour cet événement pour le moment.
              </p>
            ) : (
              <div className="mt-4 space-y-3">
                {reviews.map((rev, idx) => (
                  <div
                    key={rev.id || idx}
                    className="rounded-2xl border border-white/[0.08] bg-white/[0.04] p-4 shadow-sm"
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-slate-100">
                        Participant #{rev.participantId || idx + 1}
                      </span>
                      <span className="inline-flex items-center gap-1 text-xs font-bold text-amber-300">
                        <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" />
                        {rev.note} / 5
                      </span>
                    </div>
                    <p className="mt-1.5 text-sm text-slate-300">{rev.commentaire}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* MODALE : NOUVEL INTERVENANT */}
      <Modal
        open={openAddSpeaker}
        onClose={() => setOpenAddSpeaker(false)}
        title="Nouvel intervenant ou membre de jury"
      >
        <form onSubmit={handleCreateSpeaker} className="space-y-3.5">
          <input
            required
            className="glass-input"
            placeholder="Nom complet (ex. Dr. Karim Mansouri)"
            value={speakerForm.nom}
            onChange={(e) => setSpeakerForm({ ...speakerForm, nom: e.target.value })}
          />
          <input
            required
            className="glass-input"
            placeholder="Fonction / Spécialité (ex. Architecte Cloud, Enseignant IA)"
            value={speakerForm.fonction}
            onChange={(e) => setSpeakerForm({ ...speakerForm, fonction: e.target.value })}
          />
          <input
            className="glass-input"
            placeholder="Disponibilités (ex. Mercredi & Vendredi après-midi)"
            value={speakerForm.disponibilites}
            onChange={(e) =>
              setSpeakerForm({ ...speakerForm, disponibilites: e.target.value })
            }
          />
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setOpenAddSpeaker(false)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Enregistrer
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE : AFFECTER À UN ÉVÉNEMENT */}
      <Modal
        open={Boolean(assignSpeaker)}
        onClose={() => setAssignSpeaker(null)}
        title={`Affecter — ${assignSpeaker?.nom || ''}`}
      >
        <form onSubmit={handleAssignSpeaker} className="space-y-3.5">
          {events.length > 0 ? (
            <select
              required
              className="glass-input"
              value={assignForm.evenementId}
              onChange={(e) =>
                setAssignForm({ ...assignForm, evenementId: e.target.value })
              }
            >
              <option value="">— Choisir un événement —</option>
              {events.map((ev) => (
                <option key={ev.id} value={ev.id}>
                  #{ev.id} · {ev.titre}
                </option>
              ))}
            </select>
          ) : (
            <input
              type="number"
              min={1}
              required
              className="glass-input"
              placeholder="N° Événement"
              value={assignForm.evenementId}
              onChange={(e) =>
                setAssignForm({ ...assignForm, evenementId: e.target.value })
              }
            />
          )}

          <select
            className="glass-input"
            value={assignForm.role}
            onChange={(e) => setAssignForm({ ...assignForm, role: e.target.value })}
          >
            <option value="JURY">Jury</option>
            <option value="CONFERENCIER">Conférencier</option>
          </select>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setAssignSpeaker(null)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Confirmer l’affectation
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
