import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Handshake,
  Plus,
  CheckCircle2,
  XCircle,
  Sparkles,
  Mail,
  FileSignature,
  Building,
  ThumbsUp,
} from 'lucide-react';
import { sponsorsApi } from './sponsorsApi';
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

export default function PartnersPage() {
  const { isOrganizer } = useAuth();
  const { notify } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();

  const tab = searchParams.get('tab') || 'conventions';
  const setTab = (nextTab) =>
    setSearchParams({ tab: nextTab }, { replace: true });
  const [sponsors, setSponsors] = useState([]);
  const [packs, setPacks] = useState([]);
  const [conventions, setConventions] = useState([]);
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);

  const [openSponsor, setOpenSponsor] = useState(false);
  const [openPack, setOpenPack] = useState(false);
  const [openConv, setOpenConv] = useState(false);

  const [sponsorForm, setSponsorForm] = useState({
    nomEntreprise: '',
    contactEmail: '',
    logoUrl: '',
  });
  const [packForm, setPackForm] = useState({
    nomPack: 'Pack Gold',
    tarif: 3500,
    standInclus: true,
  });
  const [convForm, setConvForm] = useState({
    sponsorId: '',
    packId: '',
    evenementId: '',
    budgetAlloue: 3500,
  });

  const loadAll = useCallback(async () => {
    setLoading(true);
    const [sp, pk, cv, ev] = await Promise.allSettled([
      sponsorsApi.listSponsors(),
      sponsorsApi.listPacks(),
      sponsorsApi.listConventions(),
      evenementsApi.list(),
    ]);
    const spArr = sp.status === 'fulfilled' && Array.isArray(sp.value) ? sp.value : [];
    const pkArr = pk.status === 'fulfilled' && Array.isArray(pk.value) ? pk.value : [];
    const evArr = ev.status === 'fulfilled' && Array.isArray(ev.value) ? ev.value : [];
    setSponsors(spArr);
    setPacks(pkArr);
    setConventions(cv.status === 'fulfilled' && Array.isArray(cv.value) ? cv.value : []);
    setEvents(evArr);

    const publishedEvent = evArr.find((e) => e.statut === 'PUBLIE') || evArr[0];
    setConvForm((prev) => ({
      sponsorId: prev.sponsorId || (spArr[0]?.id ? String(spArr[0].id) : ''),
      packId: prev.packId || (pkArr[0]?.id ? String(pkArr[0].id) : ''),
      evenementId: prev.evenementId || (publishedEvent?.id ? String(publishedEvent.id) : '1'),
      budgetAlloue: prev.packId
        ? prev.budgetAlloue
        : pkArr[0]?.tarif ?? prev.budgetAlloue,
    }));
    setLoading(false);
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handlePackSelect = (packId) => {
    const found = packs.find((p) => String(p.id) === String(packId));
    setConvForm((prev) => ({
      ...prev,
      packId,
      budgetAlloue: found?.tarif ?? prev.budgetAlloue,
    }));
  };

  const handleCreateSponsor = async (e) => {
    e.preventDefault();
    try {
      await sponsorsApi.createSponsor(sponsorForm);
      notify('Partenaire ajouté', `« ${sponsorForm.nomEntreprise} » a rejoint l’annuaire.`);
      setSponsorForm({ nomEntreprise: '', contactEmail: '', logoUrl: '' });
      setOpenSponsor(false);
      loadAll();
    } catch (err) {
      notify('Ajout impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleCreatePack = async (e) => {
    e.preventDefault();
    try {
      await sponsorsApi.createPack({
        ...packForm,
        tarif: Number(packForm.tarif),
      });
      notify('Pack créé', `Le pack « ${packForm.nomPack} » est disponible.`);
      setOpenPack(false);
      loadAll();
    } catch (err) {
      notify('Création impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleCreateConvention = async (e) => {
    e.preventDefault();
    try {
      await sponsorsApi.createSolicitation({
        sponsorId: Number(convForm.sponsorId),
        packId: Number(convForm.packId),
        evenementId: Number(convForm.evenementId),
        budgetAlloue: Number(convForm.budgetAlloue),
      });
      notify('Convention enregistrée', 'La sollicitation de partenariat est en attente de validation.');
      setOpenConv(false);
      loadAll();
    } catch (err) {
      notify('Création impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleProcess = async (conv, decision) => {
    try {
      await sponsorsApi.processSolicitation(conv.id, decision);
      notify(
        decision === 'ACCEPTER' ? 'Sollicitation acceptée' : 'Sollicitation refusée',
        decision === 'ACCEPTER'
          ? 'Vous pouvez maintenant valider définitivement la convention.'
          : 'La sollicitation a été clôturée.'
      );
      loadAll();
    } catch (err) {
      notify('Traitement impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleValidateConvention = async (conv) => {
    try {
      await sponsorsApi.validateConvention(conv.id);
      notify(
        'Convention validée et payée !',
        conv.standInclus
          ? 'Un stand disponible a été automatiquement réservé dans Logistique & Stands.'
          : 'Le partenariat est officiellement actif.'
      );
      loadAll();
    } catch (err) {
      notify('Validation impossible', formatErrorMessage(err), 'error');
    }
  };

  if (loading) return <LoadingState label="Chargement des partenaires et conventions..." />;

  return (
    <div>
      <PageHeader
        eyebrow="Relations Entreprises"
        title="Partenaires & Sponsors"
        subtitle="Pilotez les entreprises partenaires, les packs de sponsoring et la validation des conventions avec attribution automatique de stand."
        actions={
          isOrganizer && (
            <>
              <button onClick={() => setOpenSponsor(true)} className="btn-secondary">
                <Plus className="h-4 w-4" />
                Sponsor
              </button>
              <button onClick={() => setOpenPack(true)} className="btn-secondary">
                <Plus className="h-4 w-4" />
                Pack
              </button>
              <button onClick={() => setOpenConv(true)} className="btn-primary">
                <FileSignature className="h-4 w-4" />
                Nouvelle convention
              </button>
            </>
          )
        }
      />

      {/* Onglets */}
      <div className="mb-6 flex flex-wrap gap-2">
        {[
          { id: 'conventions', label: `Conventions (${conventions.length})` },
          { id: 'sponsors', label: `Entreprises (${sponsors.length})` },
          { id: 'packs', label: `Packs Sponsoring (${packs.length})` },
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

      {/* TAB CONVENTIONS */}
      {tab === 'conventions' && (
        conventions.length === 0 ? (
          <EmptyState
            icon={FileSignature}
            title="Aucune convention enregistrée"
            description="Créez une convention entre une entreprise partenaire et un pack pour activer le partenariat."
          />
        ) : (
          <div className="grid gap-4 md:grid-cols-2">
            {conventions.map((conv) => {
              const status = conv.statutPaiement || conv.statut || 'EN_ATTENTE';
              const evName = events.find((e) => e.id === conv.evenementId)?.titre;
              return (
                <div key={conv.id} className="glass-card rounded-3xl p-5">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <p className="text-xs font-semibold text-crimson-400">
                        Convention #{conv.id} · {evName || `Événement #${conv.evenementId}`}
                      </p>
                      <h3 className="mt-1 font-display text-base font-bold text-white">
                        {conv.nomEntreprise || `Partenaire #${conv.sponsorId || ''}`}
                      </h3>
                      <p className="mt-1 text-xs text-slate-400">
                        {conv.nomPack || 'Pack partenaire'} · Budget :{' '}
                        <strong className="text-slate-100">{conv.budgetAlloue} DT</strong>
                        {conv.standInclus && ' · Stand inclus'}
                      </p>
                    </div>
                    <StatusBadge status={status} />
                  </div>

                  {isOrganizer && status === 'EN_ATTENTE' && (
                    <div className="mt-4 flex flex-wrap gap-2 border-t border-white/10 pt-4">
                      <button
                        onClick={() => handleProcess(conv, 'ACCEPTER')}
                        className="btn-primary py-1.5 text-xs"
                      >
                        <ThumbsUp className="h-3.5 w-3.5" />
                        Accepter
                      </button>
                      <button
                        onClick={() => handleProcess(conv, 'REFUSER')}
                        className="btn-secondary py-1.5 text-xs text-rose-300"
                      >
                        <XCircle className="h-3.5 w-3.5" />
                        Refuser
                      </button>
                    </div>
                  )}

                  {isOrganizer && status === 'ACCEPTEE' && (
                    <div className="mt-4 flex flex-wrap gap-2 border-t border-white/10 pt-4">
                      <button
                        onClick={() => handleValidateConvention(conv)}
                        className="btn-primary py-1.5 text-xs"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Valider & Réserver le stand
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )
      )}

      {/* TAB SPONSORS */}
      {tab === 'sponsors' && (
        sponsors.length === 0 ? (
          <EmptyState
            icon={Handshake}
            title="Aucun partenaire enregistré"
            description="Ajoutez vos premiers sponsors entreprises pour préparer vos forums et hackathons."
          />
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {sponsors.map((sp) => (
              <div key={sp.id} className="glass-card glass-card-hover rounded-3xl p-5">
                <div className="flex items-center gap-3">
                  <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-crimson-500/20 ring-1 ring-crimson-500/35 font-display text-sm font-bold text-white">
                    {(sp.nomEntreprise || 'S').slice(0, 2).toUpperCase()}
                  </div>
                  <div className="min-w-0">
                    <h3 className="truncate font-display text-base font-bold text-white">
                      {sp.nomEntreprise}
                    </h3>
                    <p className="flex items-center gap-1 truncate text-xs text-slate-400">
                      <Mail className="h-3 w-3" />
                      {sp.contactEmail}
                    </p>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )
      )}

      {/* TAB PACKS */}
      {tab === 'packs' && (
        packs.length === 0 ? (
          <EmptyState
            icon={Sparkles}
            title="Aucun pack défini"
            description="Créez des offres Gold, Silver ou Bronze pour structurer vos partenariats."
          />
        ) : (
          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {packs.map((pack) => (
              <div key={pack.id} className="glass-card glass-card-hover rounded-3xl p-6">
                <div className="flex items-center justify-between">
                  <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-crimson-500/15 text-crimson-400">
                    <Building className="h-5 w-5" />
                  </span>
                  {pack.standInclus && (
                    <span className="rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-300">
                      Stand inclus
                    </span>
                  )}
                </div>
                <h3 className="mt-4 font-display text-lg font-bold text-white">
                  {pack.nomPack}
                </h3>
                <p className="mt-2 font-display text-2xl font-extrabold text-crimson-400">
                  {pack.tarif} DT
                </p>
              </div>
            ))}
          </div>
        )
      )}

      {/* MODALE SPONSOR */}
      <Modal
        open={openSponsor}
        onClose={() => setOpenSponsor(false)}
        title="Nouvelle entreprise partenaire"
      >
        <form onSubmit={handleCreateSponsor} className="space-y-3.5">
          <input
            required
            className="glass-input"
            placeholder="Nom de l’entreprise"
            value={sponsorForm.nomEntreprise}
            onChange={(e) => setSponsorForm({ ...sponsorForm, nomEntreprise: e.target.value })}
          />
          <input
            required
            type="email"
            className="glass-input"
            placeholder="Email de contact"
            value={sponsorForm.contactEmail}
            onChange={(e) => setSponsorForm({ ...sponsorForm, contactEmail: e.target.value })}
          />
          <input
            className="glass-input"
            placeholder="URL du logo (optionnel)"
            value={sponsorForm.logoUrl}
            onChange={(e) => setSponsorForm({ ...sponsorForm, logoUrl: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenSponsor(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Enregistrer
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE PACK */}
      <Modal open={openPack} onClose={() => setOpenPack(false)} title="Nouveau pack partenaire">
        <form onSubmit={handleCreatePack} className="space-y-3.5">
          <input
            required
            className="glass-input"
            placeholder="Nom du pack (ex. Pack Gold)"
            value={packForm.nomPack}
            onChange={(e) => setPackForm({ ...packForm, nomPack: e.target.value })}
          />
          <input
            required
            type="number"
            min={100}
            className="glass-input"
            placeholder="Tarif (DT)"
            value={packForm.tarif}
            onChange={(e) => setPackForm({ ...packForm, tarif: e.target.value })}
          />
          <label className="flex items-center gap-2.5 text-sm text-slate-200">
            <input
              type="checkbox"
              className="h-4 w-4 rounded accent-crimson-600"
              checked={packForm.standInclus}
              onChange={(e) => setPackForm({ ...packForm, standInclus: e.target.checked })}
            />
            Inclut un stand dédié dans le hall du campus
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenPack(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Créer le pack
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE CONVENTION */}
      <Modal
        open={openConv}
        onClose={() => setOpenConv(false)}
        title="Nouvelle convention de sponsoring"
        subtitle="Sélectionnez un événement publié ; le budget est aligné automatiquement sur le tarif du pack."
      >
        <form onSubmit={handleCreateConvention} className="space-y-3.5">
          <select
            required
            className="glass-input"
            value={convForm.sponsorId}
            onChange={(e) => setConvForm({ ...convForm, sponsorId: e.target.value })}
          >
            <option value="">— Choisir un sponsor —</option>
            {sponsors.map((s) => (
              <option key={s.id} value={s.id}>
                {s.nomEntreprise}
              </option>
            ))}
          </select>
          <select
            required
            className="glass-input"
            value={convForm.packId}
            onChange={(e) => handlePackSelect(e.target.value)}
          >
            <option value="">— Choisir un pack —</option>
            {packs.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nomPack} ({p.tarif} DT{p.standInclus ? ' · Stand inclus' : ''})
              </option>
            ))}
          </select>
          {events.length > 0 ? (
            <select
              required
              className="glass-input"
              value={convForm.evenementId}
              onChange={(e) => setConvForm({ ...convForm, evenementId: e.target.value })}
            >
              <option value="">— Choisir un événement publié —</option>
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
              placeholder="N° Événement publié"
              value={convForm.evenementId}
              onChange={(e) => setConvForm({ ...convForm, evenementId: e.target.value })}
            />
          )}
          <input
            type="number"
            min={1}
            required
            className="glass-input"
            placeholder="Budget alloué (DT)"
            value={convForm.budgetAlloue}
            onChange={(e) => setConvForm({ ...convForm, budgetAlloue: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOpenConv(false)} className="btn-secondary">
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Enregistrer la convention
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
