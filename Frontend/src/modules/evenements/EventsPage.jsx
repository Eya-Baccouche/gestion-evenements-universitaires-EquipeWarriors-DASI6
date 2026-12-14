import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  CalendarDays,
  Plus,
  Users,
  CheckCircle2,
  XCircle,
  Send,
  Clock,
  MapPin,
  Search,
  Pencil,
} from 'lucide-react';
import { evenementsApi } from './evenementsApi';
import { planningApi } from '../planning/planningApi';
import { formatErrorMessage } from '../../core/http/api';
import { useAuth } from '../../core/auth/AuthContext';
import {
  PageHeader,
  StatusBadge,
  Modal,
  EmptyState,
  LoadingState,
  useToast,
} from '../../core/ui/UI';

const EVENT_TYPES = ['TOUS', 'HACKATHON', 'CONFERENCE', 'ATELIER', 'FORUM', 'SEMINAIRE', 'SOUTENANCE'];

export default function EventsPage() {
  const { user, isOrganizer } = useAuth();
  const { notify } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();

  const [events, setEvents] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [roomAvailability, setRoomAvailability] = useState(null);
  const filter = searchParams.get('type') || 'TOUS';
  const setFilter = (nextType) =>
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev);
        if (nextType === 'TOUS') next.delete('type');
        else next.set('type', nextType);
        return next;
      },
      { replace: true }
    );
  const [loading, setLoading] = useState(true);
  const [unavailable, setUnavailable] = useState(false);
  const [openCreate, setOpenCreate] = useState(false);
  const [editingEvent, setEditingEvent] = useState(null);

  const [form, setForm] = useState({
    titre: '',
    description: '',
    type: 'HACKATHON',
    dateDebut: '2026-12-22T09:00',
    dateFin: '2026-12-22T18:00',
    salleId: '',
    capacite: 80,
  });

  const loadEvents = useCallback(async () => {
    setLoading(true);
    const [evRes, roomRes] = await Promise.allSettled([
      evenementsApi.list(),
      planningApi.listRooms(),
    ]);
    if (evRes.status === 'fulfilled') {
      setEvents(Array.isArray(evRes.value) ? evRes.value : []);
      setUnavailable(false);
    } else {
      setEvents([]);
      setUnavailable(true);
    }
    if (roomRes.status === 'fulfilled' && Array.isArray(roomRes.value)) {
      setRooms(roomRes.value);
      const firstAvailable =
        roomRes.value.find((r) => r.statut === 'DISPONIBLE') || roomRes.value[0];
      if (firstAvailable) {
        setForm((prev) =>
          prev.salleId ? prev : { ...prev, salleId: String(firstAvailable.id) }
        );
      }
    }
    setLoading(false);
  }, []);

  const handleCheckRoom = async () => {
    if (!form.salleId || !form.dateDebut || !form.dateFin) return;
    try {
      const res = await planningApi.checkAvailability(form.salleId, {
        debut: form.dateDebut,
        fin: form.dateFin,
      });
      setRoomAvailability(res);
    } catch (err) {
      notify('Vérification impossible', formatErrorMessage(err), 'error');
    }
  };

  useEffect(() => {
    loadEvents();
  }, [loadEvents]);

  const openNewModal = () => {
    const firstAvailable = rooms.find((r) => r.statut === 'DISPONIBLE') || rooms[0];
    setEditingEvent(null);
    setRoomAvailability(null);
    setForm({
      titre: '',
      description: '',
      type: 'HACKATHON',
      dateDebut: '2026-12-22T09:00',
      dateFin: '2026-12-22T18:00',
      salleId: firstAvailable ? String(firstAvailable.id) : '',
      capacite: 80,
    });
    setOpenCreate(true);
  };

  const openEditModal = (ev) => {
    setEditingEvent(ev);
    setRoomAvailability(null);
    setForm({
      titre: ev.titre || '',
      description: ev.description || '',
      type: ev.type || 'HACKATHON',
      dateDebut: ev.dateDebut ? String(ev.dateDebut).slice(0, 16) : '2026-12-22T09:00',
      dateFin: ev.dateFin ? String(ev.dateFin).slice(0, 16) : '2026-12-22T18:00',
      salleId: ev.salleId ? String(ev.salleId) : '',
      capacite: ev.capacite || 50,
    });
    setOpenCreate(true);
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        ...form,
        salleId: form.salleId ? Number(form.salleId) : null,
        capacite: Number(form.capacite) || 50,
        organisateurId: Number(user?.id) || 1,
      };
      if (editingEvent) {
        const updated = await evenementsApi.update(editingEvent.id, payload);
        notify(
          'Événement mis à jour',
          `« ${updated.titre} » a été modifié. Vous pouvez maintenant le publier.`
        );
      } else {
        const created = await evenementsApi.create(payload);
        notify(
          'Événement créé',
          form.type === 'HACKATHON'
            ? `« ${created.titre} » est créé : la salle est vérifiée et l’espace concours a été initialisé dans Compétitions.`
            : `« ${created.titre} » a été ajouté au programme du campus.`
        );
      }
      setRoomAvailability(null);
      setEditingEvent(null);
      setOpenCreate(false);
      loadEvents();
    } catch (err) {
      notify(editingEvent ? 'Modification impossible' : 'Création impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleAction = async (event, action) => {
    try {
      if (action === 'publish') {
        await evenementsApi.publish(event.id);
        notify('Événement publié', `Les inscriptions pour « ${event.titre} » sont ouvertes.`);
      } else if (action === 'cancel') {
        await evenementsApi.cancel(event.id);
        notify(
          'Événement annulé',
          'Les salles, matériels et stands associés sont automatiquement libérés.'
        );
      } else if (action === 'complete') {
        await evenementsApi.complete(event.id);
        notify('Événement clôturé', 'Les participants peuvent désormais laisser leur avis.');
      } else if (action === 'register') {
        await evenementsApi.register(event.id, Number(user?.id) || 1);
        notify('Inscription confirmée !', `Votre place pour « ${event.titre} » est réservée.`);
      }
      loadEvents();
    } catch (err) {
      notify('Action impossible', formatErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingState label="Chargement du programme campus..." />;

  const filtered =
    filter === 'TOUS' ? events : events.filter((ev) => String(ev.type).toUpperCase() === filter);

  return (
    <div>
      <PageHeader
        eyebrow="Programme Universitaire"
        title="Événements & Inscriptions"
        subtitle="Découvrez les conférences, ateliers, forums et hackathons du campus et réservez votre place en un clic."
        actions={
          isOrganizer && (
            <button onClick={openNewModal} className="btn-primary">
              <Plus className="h-4 w-4" />
              Créer un événement
            </button>
          )
        }
      />

      {/* Filtres */}
      <div className="mb-6 flex flex-wrap gap-2">
        {EVENT_TYPES.map((t) => (
          <button
            key={t}
            onClick={() => setFilter(t)}
            className={`rounded-full px-4 py-1.5 text-xs font-semibold transition ${
              filter === t
                ? 'bg-crimson-600 text-white shadow-crimson'
                : 'glass-panel text-slate-300 hover:text-white'
            }`}
          >
            {t === 'TOUS' ? 'Tous les événements' : t}
          </button>
        ))}
      </div>

      {unavailable ? (
        <EmptyState
          icon={CalendarDays}
          title="Le calendrier des événements est momentanément indisponible"
          description="Ce module reprendra automatiquement son affichage dès qu’il sera en ligne."
          action={
            <button onClick={loadEvents} className="btn-secondary">
              Actualiser
            </button>
          }
        />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={CalendarDays}
          title="Aucun événement dans cette catégorie"
          description="Publiez un nouvel événement pour animer la vie du campus."
        />
      ) : (
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {filtered.map((ev) => {
            const inscrits = ev.nombreInscrits || 0;
            const capacite = ev.capacite || 1;
            const ratio = Math.min(100, Math.round((inscrits / capacite) * 100));

            return (
              <div
                key={ev.id}
                className="glass-card glass-card-hover flex flex-col justify-between rounded-3xl p-5"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="rounded-full bg-white/[0.08] px-2.5 py-0.5 text-[11px] font-semibold text-slate-200">
                      {ev.type || 'ÉVÉNEMENT'}
                    </span>
                    <StatusBadge status={ev.statut} />
                  </div>

                  <h3 className="mt-3 font-display text-lg font-bold text-white">
                    {ev.titre}
                  </h3>
                  <p className="mt-1.5 line-clamp-2 text-sm text-slate-300">
                    {ev.description}
                  </p>

                  <div className="mt-4 space-y-2 text-xs text-slate-400">
                    <p className="flex items-center gap-1.5">
                      <Clock className="h-3.5 w-3.5 text-crimson-400" />
                      {ev.dateDebut ? new Date(ev.dateDebut).toLocaleString('fr-FR') : 'À confirmer'}
                    </p>
                    {ev.salleId && (
                      <p className="flex items-center gap-1.5">
                        <MapPin className="h-3.5 w-3.5 text-crimson-400" />
                        {rooms.find((r) => r.id === ev.salleId)?.nom || `Salle #${ev.salleId}`}
                      </p>
                    )}
                    <div>
                      <div className="mb-1 flex justify-between font-medium">
                        <span className="inline-flex items-center gap-1">
                          <Users className="h-3.5 w-3.5" />
                          Places occupées
                        </span>
                        <span className="text-slate-100">
                          {inscrits} / {capacite}
                        </span>
                      </div>
                      <div className="h-1.5 overflow-hidden rounded-full bg-white/10">
                        <div
                          className="h-full rounded-full bg-crimson-600"
                          style={{ width: `${ratio}%` }}
                        />
                      </div>
                    </div>
                  </div>
                </div>

                <div className="mt-5 flex flex-wrap gap-2 border-t border-white/10 pt-4">
                  {ev.statut === 'PUBLIE' && (
                    <button
                      onClick={() => handleAction(ev, 'register')}
                      className="btn-primary flex-1 py-2 text-xs"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      S’inscrire
                    </button>
                  )}
                  {isOrganizer && ev.statut === 'BROUILLON' && (
                    <>
                      <button
                        onClick={() => openEditModal(ev)}
                        className="btn-secondary py-2 text-xs"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                        Modifier
                      </button>
                      <button
                        onClick={() => handleAction(ev, 'publish')}
                        className="btn-primary flex-1 py-2 text-xs"
                      >
                        <Send className="h-3.5 w-3.5" />
                        Publier
                      </button>
                    </>
                  )}
                  {isOrganizer && ev.statut === 'PUBLIE' && (
                    <>
                      <button
                        onClick={() => openEditModal(ev)}
                        className="btn-secondary py-2 text-xs"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                        Modifier
                      </button>
                      <button
                        onClick={() => handleAction(ev, 'cancel')}
                        className="btn-secondary py-2 text-xs text-rose-300 hover:border-rose-500/35 hover:bg-rose-500/15"
                      >
                        <XCircle className="h-3.5 w-3.5" />
                        Annuler
                      </button>
                    </>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      <Modal
        open={openCreate}
        onClose={() => {
          setOpenCreate(false);
          setEditingEvent(null);
        }}
        title={editingEvent ? `Modifier — ${editingEvent.titre}` : 'Créer un événement campus'}
        subtitle={
          editingEvent
            ? 'Changez la salle ou le créneau horaire, vérifiez la disponibilité puis enregistrez.'
            : 'Si vous choisissez Hackathon, l’espace concours associé s’initialise automatiquement.'
        }
      >
        <form onSubmit={handleCreate} className="space-y-3.5">
          <input
            required
            className="glass-input"
            placeholder="Titre de l’événement"
            value={form.titre}
            onChange={(e) => setForm({ ...form, titre: e.target.value })}
          />
          <textarea
            rows={2}
            className="glass-input"
            placeholder="Présentation & objectifs"
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <div className="grid grid-cols-2 gap-3">
            <select
              className="glass-input"
              value={form.type}
              onChange={(e) => setForm({ ...form, type: e.target.value })}
            >
              <option value="HACKATHON">Hackathon</option>
              <option value="CONFERENCE">Conférence</option>
              <option value="ATELIER">Atelier</option>
              <option value="FORUM">Forum</option>
              <option value="SEMINAIRE">Séminaire</option>
              <option value="SOUTENANCE">Soutenance</option>
            </select>
            <input
              type="number"
              min={5}
              className="glass-input"
              placeholder="Capacité"
              value={form.capacite}
              onChange={(e) => setForm({ ...form, capacite: e.target.value })}
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <input
              type="datetime-local"
              required
              className="glass-input"
              value={form.dateDebut}
              onChange={(e) => {
                setForm({ ...form, dateDebut: e.target.value });
                setRoomAvailability(null);
              }}
            />
            <input
              type="datetime-local"
              required
              className="glass-input"
              value={form.dateFin}
              onChange={(e) => {
                setForm({ ...form, dateFin: e.target.value });
                setRoomAvailability(null);
              }}
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-300">
              Salle du campus
            </label>
            <div className="flex gap-2">
              {rooms.length > 0 ? (
                <select
                  required
                  className="glass-input flex-1"
                  value={form.salleId}
                  onChange={(e) => {
                    setForm({ ...form, salleId: e.target.value });
                    setRoomAvailability(null);
                  }}
                >
                  <option value="">— Sélectionner une salle —</option>
                  {rooms.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.nom} ({s.capacite} pl. · {s.statut})
                    </option>
                  ))}
                </select>
              ) : (
                <input
                  type="number"
                  min={1}
                  required
                  className="glass-input flex-1"
                  placeholder="Numéro de salle (ex. 4)"
                  value={form.salleId}
                  onChange={(e) => setForm({ ...form, salleId: e.target.value })}
                />
              )}
              <button
                type="button"
                onClick={handleCheckRoom}
                title="Vérifier la disponibilité de cette salle"
                className="btn-secondary shrink-0 px-3"
              >
                <Search className="h-4 w-4" />
                Vérifier
              </button>
            </div>

            {roomAvailability && (
              <div
                className={`mt-2 flex items-center gap-2 rounded-xl border px-3 py-2 text-xs ${
                  roomAvailability.disponible
                    ? 'border-emerald-500/35 bg-emerald-500/15 text-emerald-200'
                    : 'border-rose-500/35 bg-rose-500/15 text-rose-200'
                }`}
              >
                {roomAvailability.disponible ? (
                  <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-400" />
                ) : (
                  <XCircle className="h-4 w-4 shrink-0 text-rose-400" />
                )}
                <span>
                  {roomAvailability.message ||
                    (roomAvailability.disponible
                      ? 'Salle libre sur ce créneau.'
                      : 'Conflit détecté : cette salle n’est pas disponible sur ce créneau.')}
                </span>
              </div>
            )}
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenCreate(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              {editingEvent ? 'Enregistrer les modifications' : 'Créer l’événement'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
