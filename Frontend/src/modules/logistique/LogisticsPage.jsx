import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Package,
  Plus,
  RotateCcw,
  MapPin,
  CheckCircle2,
  ClipboardList,
  Store,
} from 'lucide-react';
import { logistiqueApi } from './logistiqueApi';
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

const CATEGORIES = ['AUDIOVISUEL', 'IOT_ROBOTIQUE', 'INFORMATIQUE', 'MOBILIER', 'RESEAU', 'AUTRE'];

export default function LogisticsPage() {
  const { user, isOrganizer } = useAuth();
  const { notify } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();

  const tab = searchParams.get('tab') || 'equipements';
  const setTab = (nextTab) =>
    setSearchParams({ tab: nextTab }, { replace: true });
  const [equipment, setEquipment] = useState([]);
  const [loans, setLoans] = useState([]);
  const [stands, setStands] = useState([]);
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);

  const [openEquip, setOpenEquip] = useState(false);
  const [openLoan, setOpenLoan] = useState(false);
  const [openStand, setOpenStand] = useState(false);
  const [returnModal, setReturnModal] = useState(null);
  const [assignStandModal, setAssignStandModal] = useState(null);
  const [assignStandForm, setAssignStandForm] = useState({
    evenementId: '',
    nomEntreprise: '',
  });

  const [equipForm, setEquipForm] = useState({
    designation: '',
    categorie: 'IOT_ROBOTIQUE',
    description: '',
    quantiteStock: 10,
  });
  const [loanForm, setLoanForm] = useState({
    equipementId: '',
    evenementId: 1,
    quantite: 2,
    dateRetourPrevue: '2026-12-25T18:00',
    commentaire: '',
  });
  const [returnForm, setReturnForm] = useState({
    etat: 'BON_ETAT',
    commentaire: 'Matériel vérifié et complet',
  });
  const [standForm, setStandForm] = useState({
    code: '',
    zone: 'Hall Principal',
    surfaceM2: 9,
    equipementInclus: 'Table, 2 chaises et alimentation électrique',
  });

  const loadAll = useCallback(async () => {
    setLoading(true);
    const [eq, ln, st, ev] = await Promise.allSettled([
      logistiqueApi.listEquipment(),
      logistiqueApi.listLoans(),
      logistiqueApi.listStands(),
      evenementsApi.list(),
    ]);
    const eqArr = eq.status === 'fulfilled' && Array.isArray(eq.value) ? eq.value : [];
    const evArr = ev.status === 'fulfilled' && Array.isArray(ev.value) ? ev.value : [];
    setEquipment(eqArr);
    setLoans(ln.status === 'fulfilled' && Array.isArray(ln.value) ? ln.value : []);
    setStands(st.status === 'fulfilled' && Array.isArray(st.value) ? st.value : []);
    setEvents(evArr);
    setLoanForm((prev) => ({
      ...prev,
      equipementId: prev.equipementId || (eqArr[0]?.id ? String(eqArr[0].id) : ''),
      evenementId: evArr[0]?.id ? String(evArr[0].id) : prev.evenementId,
    }));
    if (evArr[0]?.id) {
      setAssignStandForm((prev) =>
        prev.evenementId ? prev : { ...prev, evenementId: String(evArr[0].id) }
      );
    }
    setLoading(false);
  }, []);

  const handleAssignStand = async (e) => {
    e.preventDefault();
    if (!assignStandModal) return;
    try {
      await logistiqueApi.assignStand(assignStandModal.id, {
        evenementId: Number(assignStandForm.evenementId),
        nomEntreprise: assignStandForm.nomEntreprise || null,
      });
      notify('Stand affecté', `Le stand ${assignStandModal.code} est maintenant réservé.`);
      setAssignStandModal(null);
      loadAll();
    } catch (err) {
      notify('Affectation impossible', formatErrorMessage(err), 'error');
    }
  };

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleCreateEquipment = async (e) => {
    e.preventDefault();
    try {
      await logistiqueApi.createEquipment({
        ...equipForm,
        quantiteStock: Number(equipForm.quantiteStock),
      });
      notify('Matériel ajouté', `« ${equipForm.designation} » est disponible au stock.`);
      setEquipForm({
        designation: '',
        categorie: 'IOT_ROBOTIQUE',
        description: '',
        quantiteStock: 10,
      });
      setOpenEquip(false);
      loadAll();
    } catch (err) {
      notify('Ajout impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleCreateLoan = async (e) => {
    e.preventDefault();
    try {
      await logistiqueApi.createLoan({
        equipementId: Number(loanForm.equipementId),
        evenementId: Number(loanForm.evenementId) || 1,
        demandeurId: Number(user?.id) || 1,
        quantite: Number(loanForm.quantite),
        dateRetourPrevue: `${loanForm.dateRetourPrevue}:00`,
        commentaire: loanForm.commentaire || null,
      });
      notify('Emprunt enregistré', 'Le stock disponible a été mis à jour.');
      setOpenLoan(false);
      loadAll();
    } catch (err) {
      notify('Emprunt refusé', formatErrorMessage(err), 'error');
    }
  };

  const handleReturnLoan = async (e) => {
    e.preventDefault();
    if (!returnModal) return;
    try {
      await logistiqueApi.returnLoan(returnModal.id, returnForm);
      notify(
        'Retour confirmé !',
        'Le stock a été réintégré et l’état du matériel est mis à jour sur l’événement et le partenaire.'
      );
      setReturnModal(null);
      loadAll();
    } catch (err) {
      notify('Restitution impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleCreateStand = async (e) => {
    e.preventDefault();
    try {
      await logistiqueApi.createStand({
        ...standForm,
        surfaceM2: Number(standForm.surfaceM2),
      });
      notify('Stand créé', `L’emplacement ${standForm.code} est prêt à être attribué.`);
      setStandForm({
        code: '',
        zone: 'Hall Principal',
        surfaceM2: 9,
        equipementInclus: 'Table, 2 chaises et alimentation électrique',
      });
      setOpenStand(false);
      loadAll();
    } catch (err) {
      notify('Création impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleReleaseStand = async (stand) => {
    try {
      await logistiqueApi.releaseStand(stand.id);
      notify('Stand libéré', `Le stand ${stand.code} est de nouveau disponible.`);
      loadAll();
    } catch (err) {
      notify('Libération impossible', formatErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingState label="Chargement de l’inventaire et des stands..." />;

  const equipById = Object.fromEntries(equipment.map((e) => [e.id, e]));

  return (
    <div>
      <PageHeader
        eyebrow="Ressources Campus"
        title="Logistique, Matériel & Stands"
        subtitle="Suivez le stock matériel en temps réel, gérez les emprunts/restitutions et supervisez l’occupation des stands partenaires."
        actions={
          <>
            <button onClick={() => setOpenLoan(true)} className="btn-secondary">
              <ClipboardList className="h-4 w-4" />
              Emprunter du matériel
            </button>
            {isOrganizer && (
              <>
                <button onClick={() => setOpenStand(true)} className="btn-secondary">
                  <Store className="h-4 w-4" />
                  Ajouter un stand
                </button>
                <button onClick={() => setOpenEquip(true)} className="btn-primary">
                  <Plus className="h-4 w-4" />
                  Nouveau matériel
                </button>
              </>
            )}
          </>
        }
      />

      {/* Onglets */}
      <div className="mb-6 flex flex-wrap gap-2">
        {[
          { id: 'equipements', label: `Inventaire (${equipment.length})` },
          { id: 'emprunts', label: `Emprunts & Retours (${loans.length})` },
          { id: 'stands', label: `Stands Campus (${stands.length})` },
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

      {/* INVENTAIRE */}
      {tab === 'equipements' && (
        equipment.length === 0 ? (
          <EmptyState
            icon={Package}
            title="Inventaire vide"
            description="Ajoutez vos kits IoT, microphones, vidéoprojecteurs ou matériel réseau pour gérer les prêts."
          />
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {equipment.map((item) => {
              const ratio = item.quantiteStock
                ? Math.round((item.quantiteDisponible / item.quantiteStock) * 100)
                : 0;
              return (
                <div key={item.id} className="glass-card glass-card-hover rounded-3xl p-5">
                  <div className="flex items-start justify-between gap-2">
                    <span className="rounded-full bg-white/[0.08] px-2.5 py-0.5 text-[10px] font-semibold uppercase tracking-wider text-slate-300">
                      {String(item.categorie || 'AUTRE').replaceAll('_', ' ')}
                    </span>
                    <StatusBadge
                      status={item.quantiteDisponible > 0 ? 'DISPONIBLE' : 'RESERVE'}
                    />
                  </div>
                  <h3 className="mt-3 font-display text-base font-bold text-white">
                    {item.designation}
                  </h3>
                  {item.description && (
                    <p className="mt-1 text-xs text-slate-400">{item.description}</p>
                  )}
                  <div className="mt-4">
                    <div className="mb-1 flex justify-between text-xs font-medium">
                      <span className="text-slate-400">Disponibilité</span>
                      <span className="font-bold text-white">
                        {item.quantiteDisponible} / {item.quantiteStock}
                      </span>
                    </div>
                    <div className="h-1.5 overflow-hidden rounded-full bg-white/10">
                      <div
                        className="h-full rounded-full bg-emerald-500"
                        style={{ width: `${ratio}%` }}
                      />
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )
      )}

      {/* EMPRUNTS & RETOURS */}
      {tab === 'emprunts' && (
        loans.length === 0 ? (
          <EmptyState
            icon={ClipboardList}
            title="Aucun emprunt enregistré"
            description="Les demandes de matériel pour les événements du campus apparaîtront ici."
          />
        ) : (
          <div className="space-y-3">
            {loans.map((loan) => {
              const eq = equipById[loan.equipementId];
              return (
                <div
                  key={loan.id}
                  className="glass-card flex flex-wrap items-center justify-between gap-4 rounded-2xl p-4"
                >
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h4 className="font-display text-sm font-bold text-white">
                        {eq?.designation || `Matériel #${loan.equipementId}`} × {loan.quantite}
                      </h4>
                      <StatusBadge status={loan.statut} />
                      {loan.etatRetour && <StatusBadge status={loan.etatRetour} />}
                    </div>
                    <p className="mt-1 text-xs text-slate-400">
                      Événement #{loan.evenementId} · Retour prévu :{' '}
                      {loan.dateRetourPrevue
                        ? new Date(loan.dateRetourPrevue).toLocaleString('fr-FR')
                        : '—'}
                    </p>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    {isOrganizer && loan.statut === 'EN_ATTENTE' && (
                      <button
                        onClick={async () => {
                          await logistiqueApi.approveLoan(loan.id);
                          notify('Emprunt approuvé', 'Le matériel est prêt à être remis.');
                          loadAll();
                        }}
                        className="btn-secondary py-1.5 text-xs"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Approuver
                      </button>
                    )}
                    {(loan.statut === 'EMPRUNTE' || loan.statut === 'APPROUVE') && (
                      <button
                        onClick={() => setReturnModal(loan)}
                        className="btn-primary py-1.5 text-xs"
                      >
                        <RotateCcw className="h-3.5 w-3.5" />
                        Confirmer le retour
                      </button>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )
      )}

      {/* STANDS */}
      {tab === 'stands' && (
        stands.length === 0 ? (
          <EmptyState
            icon={Store}
            title="Aucun stand configuré"
            description="Ajoutez les emplacements du hall principal pour les attribuer aux partenaires."
          />
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {stands.map((stand) => {
              const reserved = Boolean(stand.evenementId || stand.sponsorId);
              return (
                <div key={stand.id} className="glass-card rounded-3xl p-5">
                  <div className="flex items-center justify-between">
                    <h3 className="font-display text-lg font-bold text-white">
                      {stand.code}
                    </h3>
                    <StatusBadge status={reserved ? 'RESERVE' : 'DISPONIBLE'} />
                  </div>
                  <p className="mt-2 flex items-center gap-1.5 text-xs text-slate-400">
                    <MapPin className="h-3.5 w-3.5 text-crimson-400" />
                    {stand.zone} · {stand.surfaceM2} m²
                  </p>
                  {stand.equipementInclus && (
                    <p className="mt-1.5 text-xs text-slate-300">{stand.equipementInclus}</p>
                  )}
                  {reserved ? (
                    <div className="mt-4 flex items-center justify-between rounded-xl bg-crimson-500/15 border border-crimson-500/25 px-3 py-2 text-xs">
                      <span className="font-semibold text-crimson-200">
                        {stand.nomEntreprise || `Événement #${stand.evenementId}`}
                      </span>
                      {isOrganizer && (
                        <button
                          onClick={() => handleReleaseStand(stand)}
                          className="font-semibold text-slate-200 hover:underline"
                        >
                          Libérer
                        </button>
                      )}
                    </div>
                  ) : (
                    isOrganizer && (
                      <div className="mt-4 border-t border-white/10 pt-3">
                        <button
                          onClick={() => setAssignStandModal(stand)}
                          className="btn-secondary w-full py-1.5 text-xs"
                        >
                          Affecter à un événement
                        </button>
                      </div>
                    )
                  )}
                </div>
              );
            })}
          </div>
        )
      )}

      {/* MODALE MATÉRIEL */}
      <Modal
        open={openEquip}
        onClose={() => setOpenEquip(false)}
        title="Ajouter un équipement au stock"
      >
        <form onSubmit={handleCreateEquipment} className="space-y-3.5">
          <input
            required
            className="glass-input"
            placeholder="Désignation (ex. Kit IoT ESP32, Micro sans fil...)"
            value={equipForm.designation}
            onChange={(e) => setEquipForm({ ...equipForm, designation: e.target.value })}
          />
          <div className="grid grid-cols-2 gap-3">
            <select
              className="glass-input"
              value={equipForm.categorie}
              onChange={(e) => setEquipForm({ ...equipForm, categorie: e.target.value })}
            >
              {CATEGORIES.map((c) => (
                <option key={c} value={c}>
                  {c.replaceAll('_', ' ')}
                </option>
              ))}
            </select>
            <input
              type="number"
              min={1}
              required
              className="glass-input"
              placeholder="Quantité en stock"
              value={equipForm.quantiteStock}
              onChange={(e) => setEquipForm({ ...equipForm, quantiteStock: e.target.value })}
            />
          </div>
          <textarea
            rows={2}
            className="glass-input"
            placeholder="Description / accessoires inclus"
            value={equipForm.description}
            onChange={(e) => setEquipForm({ ...equipForm, description: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenEquip(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Ajouter au stock
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE EMPRUNT */}
      <Modal open={openLoan} onClose={() => setOpenLoan(false)} title="Demander un emprunt matériel">
        <form onSubmit={handleCreateLoan} className="space-y-3.5">
          <select
            required
            className="glass-input"
            value={loanForm.equipementId}
            onChange={(e) => setLoanForm({ ...loanForm, equipementId: e.target.value })}
          >
            <option value="">— Sélectionner un équipement —</option>
            {equipment.map((e) => (
              <option key={e.id} value={e.id}>
                {e.designation} ({e.quantiteDisponible} dispo)
              </option>
            ))}
          </select>
          <div className="grid grid-cols-2 gap-3">
            {events.length > 0 ? (
              <select
                required
                className="glass-input"
                value={loanForm.evenementId}
                onChange={(e) => setLoanForm({ ...loanForm, evenementId: e.target.value })}
              >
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
                value={loanForm.evenementId}
                onChange={(e) => setLoanForm({ ...loanForm, evenementId: e.target.value })}
              />
            )}
            <input
              type="number"
              min={1}
              required
              className="glass-input"
              placeholder="Quantité"
              value={loanForm.quantite}
              onChange={(e) => setLoanForm({ ...loanForm, quantite: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-200">
              Date de retour prévue
            </label>
            <input
              type="datetime-local"
              required
              className="glass-input"
              value={loanForm.dateRetourPrevue}
              onChange={(e) => setLoanForm({ ...loanForm, dateRetourPrevue: e.target.value })}
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenLoan(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Confirmer l’emprunt
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE RESTITUTION */}
      <Modal
        open={Boolean(returnModal)}
        onClose={() => setReturnModal(null)}
        title="Confirmer la restitution du matériel"
        subtitle="Le stock disponible et le suivi de l’événement seront mis à jour automatiquement."
      >
        <form onSubmit={handleReturnLoan} className="space-y-3.5">
          <select
            className="glass-input"
            value={returnForm.etat}
            onChange={(e) => setReturnForm({ ...returnForm, etat: e.target.value })}
          >
            <option value="BON_ETAT">Bon état</option>
            <option value="ENDOMMAGE">Endommagé</option>
            <option value="MANQUANT">Manquant</option>
          </select>
          <textarea
            rows={2}
            className="glass-input"
            placeholder="Remarque lors du contrôle retour"
            value={returnForm.commentaire}
            onChange={(e) => setReturnForm({ ...returnForm, commentaire: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setReturnModal(null)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Valider le retour
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE STAND */}
      <Modal open={openStand} onClose={() => setOpenStand(false)} title="Ajouter un stand campus">
        <form onSubmit={handleCreateStand} className="space-y-3.5">
          <div className="grid grid-cols-2 gap-3">
            <input
              required
              className="glass-input"
              placeholder="Code (ex. STAND-A1)"
              value={standForm.code}
              onChange={(e) => setStandForm({ ...standForm, code: e.target.value })}
            />
            <input
              type="number"
              min={2}
              required
              className="glass-input"
              placeholder="Surface (m²)"
              value={standForm.surfaceM2}
              onChange={(e) => setStandForm({ ...standForm, surfaceM2: e.target.value })}
            />
          </div>
          <input
            required
            className="glass-input"
            placeholder="Zone (ex. Hall Principal, Bloc K...)"
            value={standForm.zone}
            onChange={(e) => setStandForm({ ...standForm, zone: e.target.value })}
          />
          <input
            className="glass-input"
            placeholder="Équipement inclus"
            value={standForm.equipementInclus}
            onChange={(e) => setStandForm({ ...standForm, equipementInclus: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenStand(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Créer le stand
            </button>
          </div>
        </form>
      </Modal>
      {/* MODALE AFFECTER STAND */}
      <Modal
        open={Boolean(assignStandModal)}
        onClose={() => setAssignStandModal(null)}
        title={`Affecter le stand ${assignStandModal?.code || ''}`}
      >
        <form onSubmit={handleAssignStand} className="space-y-3.5">
          {events.length > 0 ? (
            <select
              required
              className="glass-input"
              value={assignStandForm.evenementId}
              onChange={(e) =>
                setAssignStandForm({ ...assignStandForm, evenementId: e.target.value })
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
              value={assignStandForm.evenementId}
              onChange={(e) =>
                setAssignStandForm({ ...assignStandForm, evenementId: e.target.value })
              }
            />
          )}
          <input
            className="glass-input"
            placeholder="Nom de l’entreprise / partenaire (optionnel)"
            value={assignStandForm.nomEntreprise}
            onChange={(e) =>
              setAssignStandForm({ ...assignStandForm, nomEntreprise: e.target.value })
            }
          />
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setAssignStandModal(null)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Affecter le stand
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
