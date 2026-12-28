import React, { useCallback, useEffect, useState } from 'react';
import {
  Building2,
  CalendarClock,
  CheckCircle2,
  XCircle,
  Search,
  Users,
  Plus,
} from 'lucide-react';
import { planningApi } from './planningApi';
import { evenementsApi } from '../evenements/evenementsApi';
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

export default function PlanningPage() {
  const { isOrganizer } = useAuth();
  const { notify } = useToast();

  const [rooms, setRooms] = useState([]);
  const [reservations, setReservations] = useState([]);
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [unavailable, setUnavailable] = useState(false);
  const [openCreate, setOpenCreate] = useState(false);

  const [checkForm, setCheckForm] = useState({
    salleId: '',
    debut: '2026-12-22T09:00',
    fin: '2026-12-22T12:00',
  });
  const [availability, setAvailability] = useState(null);

  const [resForm, setResForm] = useState({
    salleId: '',
    titre: '',
    description: '',
    dateReservation: '2026-12-24',
    heureDebut: '09:00',
    heureFin: '12:00',
    nombrePersonnes: 30,
    evenementId: '',
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [roomsRes, allRes, evRes] = await Promise.allSettled([
        planningApi.listRooms(),
        planningApi.listReservations(),
        evenementsApi.list(),
      ]);

      if (roomsRes.status === 'rejected') {
        setUnavailable(true);
        return;
      }

      const rArr = Array.isArray(roomsRes.value) ? roomsRes.value : [];
      setRooms(rArr);

      if (allRes.status === 'fulfilled' && Array.isArray(allRes.value)) {
        setReservations(allRes.value);
      } else {
        try {
          const mine = await planningApi.listMyReservations();
          setReservations(Array.isArray(mine) ? mine : []);
        } catch {
          setReservations([]);
        }
      }

      if (evRes.status === 'fulfilled' && Array.isArray(evRes.value)) {
        setEvents(evRes.value);
      }

      const firstAvailable = rArr.find((r) => r.statut === 'DISPONIBLE') || rArr[0];
      if (firstAvailable) {
        setCheckForm((prev) => (prev.salleId ? prev : { ...prev, salleId: String(firstAvailable.id) }));
        setResForm((prev) => (prev.salleId ? prev : { ...prev, salleId: String(firstAvailable.id) }));
      }
      setUnavailable(false);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCheck = async (e) => {
    e.preventDefault();
    if (!checkForm.salleId) return;
    try {
      const res = await planningApi.checkAvailability(checkForm.salleId, {
        debut: checkForm.debut,
        fin: checkForm.fin,
      });
      setAvailability(res);
    } catch (err) {
      notify('Vérification impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleCreateReservation = async (e) => {
    e.preventDefault();
    try {
      await planningApi.createReservation({
        salleId: Number(resForm.salleId),
        titre: resForm.titre,
        description: resForm.description || null,
        dateReservation: resForm.dateReservation,
        heureDebut: `${resForm.heureDebut}:00`,
        heureFin: `${resForm.heureFin}:00`,
        nombrePersonnes: Number(resForm.nombrePersonnes) || 20,
        evenementId: resForm.evenementId ? Number(resForm.evenementId) : null,
      });
      notify('Réservation enregistrée', 'La demande de réservation est en attente de validation.');
      setResForm((prev) => ({ ...prev, titre: '', description: '' }));
      setOpenCreate(false);
      loadData();
    } catch (err) {
      notify('Réservation refusée', formatErrorMessage(err), 'error');
    }
  };

  const handleDecision = async (id, action) => {
    try {
      if (action === 'validate') await planningApi.validateReservation(id);
      if (action === 'cancel') await planningApi.cancelReservation(id);
      if (action === 'refuse') {
        await planningApi.refuseReservation(id, 'Créneau non disponible pour cet événement');
      }
      notify('Réservation mise à jour', 'Le planning de la salle a été actualisé.');
      loadData();
    } catch (err) {
      notify('Action impossible', formatErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingState label="Chargement du planning des salles..." />;

  return (
    <div>
      <PageHeader
        eyebrow="Espaces & Amphithéâtres"
        title="Planning & Réservation des Salles"
        subtitle="Consultez les espaces disponibles sur le campus, vérifiez l’absence de conflit horaire et gérez vos réservations."
        actions={
          !unavailable && (
            <button onClick={() => setOpenCreate(true)} className="btn-primary">
              <Plus className="h-4 w-4" />
              Nouvelle réservation
            </button>
          )
        }
      />

      {unavailable ? (
        <EmptyState
          icon={Building2}
          title="Le planning des salles est momentanément indisponible"
          description="Les salles et réservations s’afficheront ici dès que le module sera en ligne."
          action={
            <button onClick={loadData} className="btn-secondary">
              Actualiser
            </button>
          }
        />
      ) : (
        <div className="space-y-6">
          {/* Vérificateur instantané anti-conflit */}
          <form onSubmit={handleCheck} className="glass-card rounded-3xl p-6">
            <h2 className="font-display text-base font-bold text-white">
              Vérifier un créneau en temps réel
            </h2>
            <div className="mt-4 grid gap-3 sm:grid-cols-4">
              <select
                className="glass-input"
                value={checkForm.salleId}
                onChange={(e) => setCheckForm({ ...checkForm, salleId: e.target.value })}
              >
                {rooms.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.nom} ({s.capacite} pl.)
                  </option>
                ))}
              </select>
              <input
                type="datetime-local"
                className="glass-input"
                value={checkForm.debut}
                onChange={(e) => setCheckForm({ ...checkForm, debut: e.target.value })}
              />
              <input
                type="datetime-local"
                className="glass-input"
                value={checkForm.fin}
                onChange={(e) => setCheckForm({ ...checkForm, fin: e.target.value })}
              />
              <button type="submit" className="btn-primary">
                <Search className="h-4 w-4" />
                Vérifier
              </button>
            </div>

            {availability && (
              <div
                className={`mt-4 flex items-center gap-2.5 rounded-2xl border px-4 py-3 text-sm ${
                  availability.disponible
                    ? 'border-emerald-500/35 bg-emerald-500/15 text-emerald-200'
                    : 'border-rose-500/35 bg-rose-500/15 text-rose-200'
                }`}
              >
                {availability.disponible ? (
                  <CheckCircle2 className="h-5 w-5 text-emerald-400" />
                ) : (
                  <XCircle className="h-5 w-5 text-rose-400" />
                )}
                <span>
                  <strong>{availability.salleNom} :</strong>{' '}
                  {availability.message ||
                    (availability.disponible
                      ? 'Créneau libre, prêt pour réservation.'
                      : 'Conflit détecté sur ce créneau.')}
                </span>
              </div>
            )}
          </form>

          {/* Grille des salles + Réservations */}
          <div className="grid gap-6 lg:grid-cols-12">
            <div className="glass-card rounded-3xl p-6 lg:col-span-5">
              <h2 className="mb-4 font-display text-base font-bold text-white">
                Salles du campus ({rooms.length})
              </h2>
              <div className="space-y-2.5">
                {rooms.map((room) => (
                  <div
                    key={room.id}
                    className="flex items-center justify-between rounded-2xl border border-white/[0.08] bg-white/[0.04] p-3.5 shadow-sm"
                  >
                    <div>
                      <p className="text-sm font-bold text-white">{room.nom}</p>
                      <p className="mt-0.5 flex items-center gap-2 text-xs text-slate-400">
                        <Users className="h-3.5 w-3.5" />
                        {room.capacite} places
                        {room.batimentNom ? ` · ${room.batimentNom}` : ''}
                      </p>
                    </div>
                    <StatusBadge status={room.statut || 'DISPONIBLE'} />
                  </div>
                ))}
              </div>
            </div>

            <div className="glass-card rounded-3xl p-6 lg:col-span-7">
              <h2 className="mb-4 font-display text-base font-bold text-white">
                Réservations ({reservations.length})
              </h2>
              {reservations.length === 0 ? (
                <p className="py-8 text-center text-sm text-slate-400">
                  Aucune réservation enregistrée.
                </p>
              ) : (
                <div className="space-y-3">
                  {reservations.map((res) => (
                    <div
                      key={res.id}
                      className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-white/[0.08] bg-white/[0.04] p-4 shadow-sm"
                    >
                      <div>
                        <div className="flex items-center gap-2">
                          <p className="text-sm font-bold text-white">{res.titre}</p>
                          <StatusBadge status={res.statut} />
                        </div>
                        <p className="mt-1 flex items-center gap-2 text-xs text-slate-400">
                          <CalendarClock className="h-3.5 w-3.5 text-crimson-400" />
                          {res.salleNom} · {res.dateReservation} ({res.heureDebut} – {res.heureFin})
                        </p>
                      </div>

                      {isOrganizer && res.statut === 'EN_ATTENTE' && (
                        <div className="flex gap-2">
                          <button
                            onClick={() => handleDecision(res.id, 'validate')}
                            className="btn-primary py-1.5 text-xs"
                          >
                            Valider
                          </button>
                          <button
                            onClick={() => handleDecision(res.id, 'refuse')}
                            className="btn-secondary py-1.5 text-xs text-rose-300"
                          >
                            Refuser
                          </button>
                          <button
                            onClick={() => handleDecision(res.id, 'cancel')}
                            className="btn-secondary py-1.5 text-xs"
                          >
                            Annuler
                          </button>
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      <Modal
        open={openCreate}
        onClose={() => setOpenCreate(false)}
        title="Nouvelle réservation de salle"
        subtitle="Les conflits horaires sont contrôlés automatiquement."
      >
        <form onSubmit={handleCreateReservation} className="space-y-3.5">
          <select
            required
            className="glass-input"
            value={resForm.salleId}
            onChange={(e) => setResForm({ ...resForm, salleId: e.target.value })}
          >
            {rooms.map((s) => (
              <option key={s.id} value={s.id}>
                {s.nom} ({s.capacite} pl. · {s.statut})
              </option>
            ))}
          </select>
          <input
            required
            className="glass-input"
            placeholder="Objet de la réservation"
            value={resForm.titre}
            onChange={(e) => setResForm({ ...resForm, titre: e.target.value })}
          />
          <div className="grid grid-cols-3 gap-2.5">
            <input
              type="date"
              required
              className="glass-input"
              value={resForm.dateReservation}
              onChange={(e) => setResForm({ ...resForm, dateReservation: e.target.value })}
            />
            <input
              type="time"
              required
              className="glass-input"
              value={resForm.heureDebut}
              onChange={(e) => setResForm({ ...resForm, heureDebut: e.target.value })}
            />
            <input
              type="time"
              required
              className="glass-input"
              value={resForm.heureFin}
              onChange={(e) => setResForm({ ...resForm, heureFin: e.target.value })}
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <input
              type="number"
              min={1}
              required
              className="glass-input"
              placeholder="Nombre de personnes"
              value={resForm.nombrePersonnes}
              onChange={(e) => setResForm({ ...resForm, nombrePersonnes: e.target.value })}
            />
            <select
              className="glass-input"
              value={resForm.evenementId}
              onChange={(e) => setResForm({ ...resForm, evenementId: e.target.value })}
            >
              <option value="">— Sans événement lié —</option>
              {events.map((ev) => (
                <option key={ev.id} value={ev.id}>
                  #{ev.id} · {ev.titre}
                </option>
              ))}
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenCreate(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Réserver la salle
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
