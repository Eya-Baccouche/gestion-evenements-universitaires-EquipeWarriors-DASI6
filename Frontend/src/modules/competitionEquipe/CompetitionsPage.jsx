import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Trophy,
  Plus,
  Users,
  Sparkles,
  Megaphone,
  FolderGit2,
  Star,
  KeyRound,
  Flag,
  ExternalLink,
  CheckCircle2,
} from 'lucide-react';
import { competitionsApi } from './competitionsApi';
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

const ROLES_EQUIPE = [
  'LEADER',
  'DEVELOPPEUR_BACKEND',
  'DEVELOPPEUR_FRONTEND',
  'DEVELOPPEUR_FULLSTACK',
  'DESIGNER_UI_UX',
  'DATA_SCIENTIST',
  'CHEF_DE_PROJET',
  'AUTRE',
];

export default function CompetitionsPage() {
  const { user, isOrganizer, isJury } = useAuth();
  const { notify } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const initialUrlIdRef = useRef(searchParams.get('id'));

  const [competitions, setCompetitions] = useState([]);
  const [selected, setSelected] = useState(null);
  const [parentEvents, setParentEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const tab = searchParams.get('tab') || 'equipes';

  const selectCompetition = useCallback(
    (comp) => {
      setSelected(comp);
      if (comp?.id) {
        setSearchParams(
          (prev) => {
            const next = new URLSearchParams(prev);
            next.set('id', String(comp.id));
            return next;
          },
          { replace: true }
        );
      }
    },
    [setSearchParams]
  );

  const setTab = useCallback(
    (nextTab) => {
      setSearchParams(
        (prev) => {
          const next = new URLSearchParams(prev);
          next.set('tab', nextTab);
          return next;
        },
        { replace: true }
      );
    },
    [setSearchParams]
  );

  const [teams, setTeams] = useState([]);
  const [announcements, setAnnouncements] = useState([]);
  const [projectsByTeam, setProjectsByTeam] = useState({});
  const [matchingSuggestions, setMatchingSuggestions] = useState([]);

  // Modales
  const [openCreateComp, setOpenCreateComp] = useState(false);
  const [openCreateTeam, setOpenCreateTeam] = useState(false);
  const [openJoinTeam, setOpenJoinTeam] = useState(false);
  const [openProjectModal, setOpenProjectModal] = useState(null);
  const [openEvalModal, setOpenEvalModal] = useState(null);

  // Formulaires
  const [compForm, setCompForm] = useState({
    titre: '',
    description: '',
    evenementId: '',
    dateDebut: '2026-12-20T09:00',
    dateFin: '2026-12-21T18:00',
    tailleEquipeMin: 2,
    tailleEquipeMax: 5,
    nbEquipesMax: 20,
    coefInnovation: 1,
    coefTechnique: 2,
    coefPitch: 1,
  });

  const [teamForm, setTeamForm] = useState({ nom: '', leaderId: user?.id || 1 });
  const [joinForm, setJoinForm] = useState({
    codeInvitation: '',
    userId: user?.id || 2,
    role: 'DEVELOPPEUR_FRONTEND',
  });
  const [soloForm, setSoloForm] = useState({
    userId: user?.id || 5,
    competences: '',
    rolesSouhaites: ['DEVELOPPEUR_FRONTEND'],
  });
  const [projectForm, setProjectForm] = useState({
    titre: '',
    description: '',
    depotGithub: '',
    lienPresentation: '',
  });
  const [evalForm, setEvalForm] = useState({
    juryId: user?.id || 1,
    noteInnovation: 16,
    noteTechnique: 17,
    notePitch: 15,
    feedback: '',
  });
  const [annonceForm, setAnnonceForm] = useState({
    titre: '',
    message: '',
    type: 'INFO',
  });

  const loadCompetitions = useCallback(async () => {
    setLoading(true);
    try {
      const list = await competitionsApi.list();
      const arr = Array.isArray(list) ? list : [];
      setCompetitions(arr);
      const urlId = initialUrlIdRef.current;
      setSelected((prev) => {
        if (prev) return arr.find((c) => c.id === prev.id) || arr[0] || null;
        const fromUrl = urlId ? arr.find((c) => String(c.id) === String(urlId)) : null;
        return fromUrl || arr[0] || null;
      });
    } catch (err) {
      notify('Chargement impossible', formatErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  const loadCompetitionDetails = useCallback(async (comp) => {
    if (!comp) return;
    const [tRes, aRes] = await Promise.allSettled([
      competitionsApi.listTeams(comp.id),
      competitionsApi.listAnnouncements(comp.id),
    ]);
    const loadedTeams = tRes.status === 'fulfilled' && Array.isArray(tRes.value) ? tRes.value : [];
    setTeams(loadedTeams);
    setAnnouncements(aRes.status === 'fulfilled' && Array.isArray(aRes.value) ? aRes.value : []);

    // Charger les projets des équipes
    const projEntries = await Promise.all(
      loadedTeams.map(async (team) => {
        try {
          const p = await competitionsApi.getTeamProject(team.id);
          return [team.id, p];
        } catch {
          return [team.id, null];
        }
      })
    );
    setProjectsByTeam(Object.fromEntries(projEntries));
  }, []);

  useEffect(() => {
    loadCompetitions();
    competitionsApi
      .listParentEvents()
      .then((ev) => {
        const list = Array.isArray(ev) ? ev : [];
        setParentEvents(list);
        if (list[0]) {
          setCompForm((prev) =>
            prev.evenementId ? prev : { ...prev, evenementId: String(list[0].id) }
          );
        }
      })
      .catch(() => setParentEvents([]));
  }, [loadCompetitions]);

  useEffect(() => {
    loadCompetitionDetails(selected);
  }, [selected, loadCompetitionDetails]);

  const handleCreateCompetition = async (e) => {
    e.preventDefault();
    try {
      const created = await competitionsApi.create({
        ...compForm,
        evenementId: compForm.evenementId ? Number(compForm.evenementId) : null,
        tailleEquipeMin: Number(compForm.tailleEquipeMin),
        tailleEquipeMax: Number(compForm.tailleEquipeMax),
        nbEquipesMax: Number(compForm.nbEquipesMax),
        coefInnovation: Number(compForm.coefInnovation),
        coefTechnique: Number(compForm.coefTechnique),
        coefPitch: Number(compForm.coefPitch),
      });
      notify('Compétition créée', `« ${created.titre} » est maintenant disponible.`);
      setOpenCreateComp(false);
      await loadCompetitions();
      selectCompetition(created);
    } catch (err) {
      notify('Création refusée', formatErrorMessage(err), 'error');
    }
  };

  const handleClosePodium = async () => {
    if (!selected) return;
    try {
      const updated = await competitionsApi.closeAndPublishPodium(selected.id);
      notify(
        'Podium officiel publié !',
        'La compétition est clôturée et les points de victoire ont été crédités dans l’espace Fidélité.'
      );
      setSelected(updated);
      await loadCompetitions();
      await loadCompetitionDetails(updated);
    } catch (err) {
      notify('Clôture impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleChangeStatus = async (statut) => {
    if (!selected) return;
    try {
      const updated = await competitionsApi.updateStatus(selected.id, statut);
      notify('Statut mis à jour', `La compétition passe au statut ${statut}.`);
      setSelected(updated);
      await loadCompetitions();
    } catch (err) {
      notify('Mise à jour impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleCreateTeam = async (e) => {
    e.preventDefault();
    if (!selected) return;
    try {
      const created = await competitionsApi.createTeam(selected.id, {
        nom: teamForm.nom,
        leaderId: Number(teamForm.leaderId) || 1,
      });
      notify(
        'Équipe constituée',
        `Code d’invitation généré : ${created.codeInvitation}`
      );
      setTeamForm({ nom: '', leaderId: user?.id || 1 });
      setOpenCreateTeam(false);
      loadCompetitionDetails(selected);
    } catch (err) {
      notify('Création impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleJoinTeam = async (e) => {
    e.preventDefault();
    try {
      await competitionsApi.joinTeamByCode(
        joinForm.codeInvitation.trim(),
        Number(joinForm.userId) || 2,
        joinForm.role
      );
      notify('Bienvenue dans l’équipe !', 'Votre adhésion a bien été enregistrée.');
      setOpenJoinTeam(false);
      setJoinForm({ ...joinForm, codeInvitation: '' });
      loadCompetitionDetails(selected);
    } catch (err) {
      notify('Adhésion impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleSubmitProject = async (e) => {
    e.preventDefault();
    if (!openProjectModal) return;
    try {
      await competitionsApi.submitProject({
        ...projectForm,
        equipeId: openProjectModal.id,
      });
      notify('Projet déposé', `Le livrable de « ${openProjectModal.nom} » est enregistré.`);
      setOpenProjectModal(null);
      setProjectForm({ titre: '', description: '', depotGithub: '', lienPresentation: '' });
      loadCompetitionDetails(selected);
    } catch (err) {
      notify('Soumission impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleEvaluateProject = async (e) => {
    e.preventDefault();
    if (!openEvalModal) return;
    try {
      await competitionsApi.evaluateProject({
        juryId: Number(evalForm.juryId) || Number(user?.id) || 1,
        projetId: openEvalModal.id,
        noteInnovation: Number(evalForm.noteInnovation),
        noteTechnique: Number(evalForm.noteTechnique),
        notePitch: Number(evalForm.notePitch),
        feedback: evalForm.feedback,
      });
      notify('Évaluation enregistrée', 'La note pondérée de l’équipe a été recalculée.');
      setOpenEvalModal(null);
      setEvalForm({
        juryId: (Number(evalForm.juryId) || 1) + 1,
        noteInnovation: 16,
        noteTechnique: 17,
        notePitch: 15,
        feedback: '',
      });
      loadCompetitionDetails(selected);
    } catch (err) {
      notify('Évaluation impossible', formatErrorMessage(err), 'error');
    }
  };

  const handleSmartMatching = async (e) => {
    e.preventDefault();
    if (!selected) return;
    try {
      const cand = await competitionsApi.applySolo({
        userId: Number(soloForm.userId) || 5,
        competitionId: selected.id,
        competences: soloForm.competences,
        rolesSouhaites: soloForm.rolesSouhaites,
      });
      const suggestions = await competitionsApi.getSuggestions(cand.id);
      setMatchingSuggestions(Array.isArray(suggestions) ? suggestions : []);
      notify(
        'Profil enregistré',
        `${Array.isArray(suggestions) ? suggestions.length : 0} équipe(s) compatible(s) trouvée(s).`
      );
    } catch (err) {
      notify('Recherche impossible', formatErrorMessage(err), 'error');
    }
  };

  const handlePostAnnonce = async (e) => {
    e.preventDefault();
    if (!selected) return;
    try {
      await competitionsApi.postAnnouncement(selected.id, annonceForm);
      notify('Annonce publiée', 'Tous les participants peuvent la consulter.');
      setAnnonceForm({ titre: '', message: '', type: 'INFO' });
      loadCompetitionDetails(selected);
    } catch (err) {
      notify('Publication impossible', formatErrorMessage(err), 'error');
    }
  };

  const toggleRole = (role) => {
    setSoloForm((prev) => ({
      ...prev,
      rolesSouhaites: prev.rolesSouhaites.includes(role)
        ? prev.rolesSouhaites.filter((r) => r !== role)
        : [...prev.rolesSouhaites, role],
    }));
  };

  const weightedPreview = selected
    ? (
        (Number(evalForm.noteInnovation) * (selected.coefInnovation || 1) +
          Number(evalForm.noteTechnique) * (selected.coefTechnique || 1) +
          Number(evalForm.notePitch) * (selected.coefPitch || 1)) /
        ((selected.coefInnovation || 1) +
          (selected.coefTechnique || 1) +
          (selected.coefPitch || 1))
      ).toFixed(2)
    : '0.00';

  if (loading) return <LoadingState label="Chargement des compétitions..." />;

  const sortedTeams = [...teams].sort(
    (a, b) => (b.scoreFinal || 0) - (a.scoreFinal || 0)
  );

  return (
    <div>
      <PageHeader
        eyebrow="Hackathons & Concours"
        title="Compétitions & Équipes"
        subtitle="Constituez vos équipes, trouvez des coéquipiers compatibles, déposez vos projets et suivez les évaluations du jury en direct."
        actions={
          <>
            <button onClick={() => setOpenJoinTeam(true)} className="btn-secondary">
              <KeyRound className="h-4 w-4" />
              Rejoindre avec un code
            </button>
            {isOrganizer && (
              <button onClick={() => setOpenCreateComp(true)} className="btn-primary">
                <Plus className="h-4 w-4" />
                Nouvelle compétition
              </button>
            )}
          </>
        }
      />

      {competitions.length === 0 ? (
        <EmptyState
          icon={Trophy}
          title="Aucune compétition ouverte pour le moment"
          description="Créez votre premier hackathon ou publiez un événement Hackathon pour démarrer la saison."
          action={
            isOrganizer && (
              <button onClick={() => setOpenCreateComp(true)} className="btn-primary">
                <Plus className="h-4 w-4" />
                Créer une compétition
              </button>
            )
          }
        />
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          {/* Liste des compétitions */}
          <div className="space-y-3 lg:col-span-4">
            {competitions.map((comp) => {
              const active = selected?.id === comp.id;
              return (
                <button
                  key={comp.id}
                  onClick={() => selectCompetition(comp)}
                  className={`glass-card w-full rounded-2xl p-4 text-left transition ${
                    active
                      ? 'border-crimson-500/70 ring-2 ring-crimson-500/15'
                      : 'hover:border-white/20'
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="font-display text-sm font-bold text-white">
                      {comp.titre}
                    </h3>
                    <StatusBadge status={comp.statut} />
                  </div>
                  <p className="mt-1.5 line-clamp-2 text-xs text-slate-400">
                    {comp.description || 'Concours universitaire ESPRIT'}
                  </p>
                  <div className="mt-3 flex items-center justify-between text-[11px] font-medium text-slate-400">
                    <span>
                      Équipes : {comp.tailleEquipeMin}–{comp.tailleEquipeMax} pers.
                    </span>
                    <span>
                      Coefs {comp.coefInnovation}/{comp.coefTechnique}/{comp.coefPitch}
                    </span>
                  </div>
                </button>
              );
            })}
          </div>

          {/* Espace détaillé de la compétition sélectionnée */}
          {selected && (
            <div className="glass-card rounded-3xl p-6 lg:col-span-8">
              <div className="flex flex-col gap-4 border-b border-white/10 pb-5 sm:flex-row sm:items-start sm:justify-between">
                <div>
                  <div className="flex flex-wrap items-center gap-2.5">
                    <h2 className="font-display text-xl font-bold text-white">
                      {selected.titre}
                    </h2>
                    <StatusBadge status={selected.statut} />
                  </div>
                  <p className="mt-1.5 text-sm text-slate-300">{selected.description}</p>
                </div>

                {isOrganizer && selected.statut !== 'TERMINEE' && (
                  <div className="flex flex-wrap gap-2">
                    {selected.statut === 'PLANIFIEE' && (
                      <button
                        onClick={() => handleChangeStatus('INSCRIPTION_OUVERTE')}
                        className="btn-secondary py-2 text-xs"
                      >
                        Ouvrir les inscriptions
                      </button>
                    )}
                    {selected.statut === 'INSCRIPTION_OUVERTE' && (
                      <button
                        onClick={() => handleChangeStatus('EN_COURS')}
                        className="btn-secondary py-2 text-xs"
                      >
                        Démarrer le concours
                      </button>
                    )}
                    {selected.statut === 'EN_COURS' && (
                      <button
                        onClick={() => handleChangeStatus('EVALUATION')}
                        className="btn-secondary py-2 text-xs"
                      >
                        Ouvrir l’évaluation jury
                      </button>
                    )}
                    <button onClick={handleClosePodium} className="btn-primary py-2 text-xs">
                      <Flag className="h-3.5 w-3.5" />
                      Clôturer & Podium
                    </button>
                  </div>
                )}
              </div>

              {/* Onglets internes */}
              <div className="mt-4 flex flex-wrap gap-2">
                {[
                  { id: 'equipes', label: `Équipes & Projets (${teams.length})`, icon: Users },
                  { id: 'matching', label: 'Trouver mon équipe', icon: Sparkles },
                  { id: 'annonces', label: `Annonces (${announcements.length})`, icon: Megaphone },
                ].map(({ id, label, icon: Icon }) => (
                  <button
                    key={id}
                    onClick={() => setTab(id)}
                    className={`inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-semibold transition ${
                      tab === id
                        ? 'bg-crimson-600 text-white shadow-sm'
                        : 'bg-white/[0.04] border border-white/[0.08] text-slate-300 hover:bg-white/[0.08]/10 hover:text-white'
                    }`}
                  >
                    <Icon className="h-3.5 w-3.5" />
                    {label}
                  </button>
                ))}
              </div>

              {/* TAB 1 : ÉQUIPES, PROJETS, JURY & PODIUM */}
              {tab === 'equipes' && (
                <div className="mt-5 space-y-4">
                  <div className="flex items-center justify-between">
                    <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                      {selected.statut === 'TERMINEE'
                        ? 'Podium & Classement officiel'
                        : 'Équipes inscrites'}
                    </p>
                    {selected.statut !== 'TERMINEE' && (
                      <button
                        onClick={() => setOpenCreateTeam(true)}
                        className="btn-secondary py-1.5 text-xs"
                      >
                        <Plus className="h-3.5 w-3.5" />
                        Créer une équipe
                      </button>
                    )}
                  </div>

                  {sortedTeams.length === 0 ? (
                    <div className="rounded-2xl border border-dashed border-white/10 bg-white/[0.025] p-8 text-center text-sm text-slate-400">
                      Aucune équipe inscrite pour le moment. Créez la première équipe !
                    </div>
                  ) : (
                    <div className="space-y-3">
                      {sortedTeams.map((team, index) => {
                        const project = projectsByTeam[team.id];
                        const isWinner = selected.statut === 'TERMINEE' && index === 0;
                        return (
                          <div
                            key={team.id}
                            className={`rounded-2xl border p-4 transition ${
                              isWinner
                                ? 'border-amber-500/40 bg-amber-500/12 shadow-md'
                                : 'border-white/[0.08] bg-white/[0.04] shadow-sm'
                            }`}
                          >
                            <div className="flex flex-wrap items-center justify-between gap-3">
                              <div>
                                <div className="flex items-center gap-2">
                                  {isWinner && (
                                    <span className="inline-flex items-center gap-1 rounded-full bg-amber-500 px-2.5 py-0.5 text-[11px] font-bold text-white">
                                      <Trophy className="h-3 w-3" /> Vainqueur
                                    </span>
                                  )}
                                  <h4 className="font-display text-base font-bold text-white">
                                    {team.nom}
                                  </h4>
                                  <span className="rounded-lg bg-white/[0.08] px-2 py-0.5 font-mono text-[11px] font-semibold text-slate-300">
                                    Code : {team.codeInvitation}
                                  </span>
                                </div>
                                <p className="mt-1 text-xs text-slate-400">
                                  {team.nombreMembres || 1} membre(s)
                                  {team.scoreFinal != null
                                    ? ` · Note globale : ${Number(team.scoreFinal).toFixed(2)} / 20`
                                    : ' · En attente d’évaluation'}
                                </p>
                              </div>

                              <div className="flex flex-wrap gap-2">
                                {!project && selected.statut !== 'TERMINEE' && (
                                  <button
                                    onClick={() => setOpenProjectModal(team)}
                                    className="btn-secondary py-1.5 text-xs"
                                  >
                                    <FolderGit2 className="h-3.5 w-3.5" />
                                    Déposer le projet
                                  </button>
                                )}
                                {project && isJury && (
                                  <button
                                    onClick={() => setOpenEvalModal(project)}
                                    className="btn-primary py-1.5 text-xs"
                                  >
                                    <Star className="h-3.5 w-3.5" />
                                    Évaluer (Jury)
                                  </button>
                                )}
                              </div>
                            </div>

                            {project && (
                              <div className="mt-3 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-white/10 bg-white/[0.04] px-3.5 py-2.5 text-xs">
                                <div>
                                  <span className="font-semibold text-slate-100">
                                    Projet : {project.titre}
                                  </span>
                                  {project.description && (
                                    <p className="text-slate-400">{project.description}</p>
                                  )}
                                </div>
                                <div className="flex items-center gap-3">
                                  {project.depotGithub && (
                                    <a
                                      href={project.depotGithub}
                                      target="_blank"
                                      rel="noreferrer"
                                      className="inline-flex items-center gap-1 font-semibold text-crimson-400 hover:underline"
                                    >
                                      Code source <ExternalLink className="h-3 w-3" />
                                    </a>
                                  )}
                                  {project.lienPresentation && (
                                    <a
                                      href={project.lienPresentation}
                                      target="_blank"
                                      rel="noreferrer"
                                      className="inline-flex items-center gap-1 font-semibold text-slate-200 hover:underline"
                                    >
                                      Démo <ExternalLink className="h-3 w-3" />
                                    </a>
                                  )}
                                </div>
                              </div>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              )}

              {/* TAB 2 : SMART MATCHING */}
              {tab === 'matching' && (
                <div className="mt-5 space-y-5">
                  <form
                    onSubmit={handleSmartMatching}
                    className="rounded-2xl border border-white/[0.08] bg-white/[0.04] p-5 shadow-sm"
                  >
                    <h3 className="font-display text-sm font-bold text-white">
                      Candidature individuelle — Trouver une équipe compatible
                    </h3>
                    <p className="mt-1 text-xs text-slate-400">
                      Indiquez vos compétences et les rôles souhaités : la plateforme vous recommande automatiquement les équipes ayant une place libre.
                    </p>

                    <div className="mt-4 space-y-3">
                      <div>
                        <label className="mb-1 block text-xs font-semibold text-slate-200">
                          Compétences clés
                        </label>
                        <input
                          required
                          className="glass-input"
                          placeholder="Ex. React, Spring Boot, Figma, Python..."
                          value={soloForm.competences}
                          onChange={(e) =>
                            setSoloForm({ ...soloForm, competences: e.target.value })
                          }
                        />
                      </div>

                      <div>
                        <label className="mb-1.5 block text-xs font-semibold text-slate-200">
                          Rôles souhaités
                        </label>
                        <div className="flex flex-wrap gap-2">
                          {ROLES_EQUIPE.filter((r) => r !== 'LEADER').map((role) => {
                            const active = soloForm.rolesSouhaites.includes(role);
                            return (
                              <button
                                type="button"
                                key={role}
                                onClick={() => toggleRole(role)}
                                className={`rounded-full border px-3 py-1 text-xs font-medium transition ${
                                  active
                                    ? 'border-crimson-600 bg-crimson-600 text-white'
                                    : 'border-white/10 bg-white/[0.06] text-slate-300 hover:border-white/20'
                                }`}
                              >
                                {role.replaceAll('_', ' ')}
                              </button>
                            );
                          })}
                        </div>
                      </div>
                    </div>

                    <button type="submit" className="btn-primary mt-4">
                      <Sparkles className="h-4 w-4" />
                      Rechercher mes équipes compatibles
                    </button>
                  </form>

                  {matchingSuggestions.length > 0 && (
                    <div className="space-y-2.5">
                      <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                        Équipes recommandées pour votre profil
                      </p>
                      {matchingSuggestions.map((eq) => (
                        <div
                          key={eq.id}
                          className="flex items-center justify-between rounded-2xl border border-emerald-500/35 bg-emerald-500/12 p-4"
                        >
                          <div>
                            <p className="font-display text-sm font-bold text-white">
                              {eq.nom}
                            </p>
                            <p className="text-xs text-slate-300">
                              Code d’invitation : <strong>{eq.codeInvitation}</strong>
                            </p>
                          </div>
                          <button
                            onClick={() => {
                              setJoinForm({
                                ...joinForm,
                                codeInvitation: eq.codeInvitation,
                                role: soloForm.rolesSouhaites[0] || 'DEVELOPPEUR_FRONTEND',
                              });
                              setOpenJoinTeam(true);
                            }}
                            className="btn-primary py-1.5 text-xs"
                          >
                            <CheckCircle2 className="h-3.5 w-3.5" />
                            Rejoindre
                          </button>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}

              {/* TAB 3 : ANNONCES */}
              {tab === 'annonces' && (
                <div className="mt-5 space-y-4">
                  {isOrganizer && (
                    <form
                      onSubmit={handlePostAnnonce}
                      className="rounded-2xl border border-white/[0.08] bg-white/[0.04] p-4 shadow-sm"
                    >
                      <div className="grid gap-3 sm:grid-cols-3">
                        <input
                          required
                          className="glass-input sm:col-span-2"
                          placeholder="Titre de l’annonce..."
                          value={annonceForm.titre}
                          onChange={(e) =>
                            setAnnonceForm({ ...annonceForm, titre: e.target.value })
                          }
                        />
                        <select
                          className="glass-input"
                          value={annonceForm.type}
                          onChange={(e) =>
                            setAnnonceForm({ ...annonceForm, type: e.target.value })
                          }
                        >
                          <option value="INFO">Information</option>
                          <option value="URGENT">Urgent</option>
                          <option value="DEADLINE">Échéance</option>
                          <option value="LOGISTIQUE">Logistique</option>
                        </select>
                      </div>
                      <textarea
                        required
                        rows={2}
                        className="glass-input mt-2.5"
                        placeholder="Message aux équipes..."
                        value={annonceForm.message}
                        onChange={(e) =>
                          setAnnonceForm({ ...annonceForm, message: e.target.value })
                        }
                      />
                      <button type="submit" className="btn-primary mt-3 py-2 text-xs">
                        <Megaphone className="h-3.5 w-3.5" />
                        Diffuser l’annonce
                      </button>
                    </form>
                  )}

                  {announcements.length === 0 ? (
                    <p className="py-6 text-center text-sm text-slate-400">
                      Aucune annonce publiée pour cette compétition.
                    </p>
                  ) : (
                    <div className="space-y-2.5">
                      {announcements.map((a) => (
                        <div
                          key={a.id}
                          className="rounded-2xl border border-white/[0.08] bg-white/[0.04] p-4 shadow-sm"
                        >
                          <div className="flex items-center justify-between gap-2">
                            <h4 className="text-sm font-bold text-white">{a.titre}</h4>
                            <StatusBadge status={a.type} />
                          </div>
                          <p className="mt-1.5 text-sm text-slate-300">{a.message}</p>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* MODALE : CRÉER COMPÉTITION */}
      <Modal
        open={openCreateComp}
        onClose={() => setOpenCreateComp(false)}
        title="Nouvelle compétition universitaire"
        subtitle="Paramétrez les règles d’équipe et la pondération du jury."
        size="lg"
      >
        <form onSubmit={handleCreateCompetition} className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-semibold text-slate-200">Titre</label>
              <input
                required
                className="glass-input"
                placeholder="Ex. Hackathon IA & Campus Durable"
                value={compForm.titre}
                onChange={(e) => setCompForm({ ...compForm, titre: e.target.value })}
              />
            </div>

            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-semibold text-slate-200">
                Événement parent
              </label>
              {parentEvents.length > 0 ? (
                <select
                  required
                  className="glass-input"
                  value={compForm.evenementId}
                  onChange={(e) => setCompForm({ ...compForm, evenementId: e.target.value })}
                >
                  <option value="">— Choisir un événement —</option>
                  {parentEvents.map((ev) => (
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
                  placeholder="Identifiant de l’événement parent"
                  value={compForm.evenementId}
                  onChange={(e) => setCompForm({ ...compForm, evenementId: e.target.value })}
                />
              )}
            </div>

            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-semibold text-slate-200">
                Description
              </label>
              <textarea
                rows={2}
                className="glass-input"
                value={compForm.description}
                onChange={(e) => setCompForm({ ...compForm, description: e.target.value })}
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-200">Début</label>
              <input
                type="datetime-local"
                required
                className="glass-input"
                value={compForm.dateDebut}
                onChange={(e) => setCompForm({ ...compForm, dateDebut: e.target.value })}
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-200">Fin</label>
              <input
                type="datetime-local"
                required
                className="glass-input"
                value={compForm.dateFin}
                onChange={(e) => setCompForm({ ...compForm, dateFin: e.target.value })}
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-200">
                Taille équipe (min / max)
              </label>
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="number"
                  min={1}
                  className="glass-input"
                  value={compForm.tailleEquipeMin}
                  onChange={(e) =>
                    setCompForm({ ...compForm, tailleEquipeMin: e.target.value })
                  }
                />
                <input
                  type="number"
                  min={1}
                  className="glass-input"
                  value={compForm.tailleEquipeMax}
                  onChange={(e) =>
                    setCompForm({ ...compForm, tailleEquipeMax: e.target.value })
                  }
                />
              </div>
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-200">
                Coefficients (Innov. / Tech. / Pitch)
              </label>
              <div className="grid grid-cols-3 gap-2">
                <input
                  type="number"
                  min={1}
                  className="glass-input"
                  value={compForm.coefInnovation}
                  onChange={(e) =>
                    setCompForm({ ...compForm, coefInnovation: e.target.value })
                  }
                />
                <input
                  type="number"
                  min={1}
                  className="glass-input"
                  value={compForm.coefTechnique}
                  onChange={(e) =>
                    setCompForm({ ...compForm, coefTechnique: e.target.value })
                  }
                />
                <input
                  type="number"
                  min={1}
                  className="glass-input"
                  value={compForm.coefPitch}
                  onChange={(e) => setCompForm({ ...compForm, coefPitch: e.target.value })}
                />
              </div>
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setOpenCreateComp(false)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Créer la compétition
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE : CRÉER ÉQUIPE */}
      <Modal
        open={openCreateTeam}
        onClose={() => setOpenCreateTeam(false)}
        title="Créer une équipe"
        subtitle="Un code d’invitation unique sera généré pour vos coéquipiers."
      >
        <form onSubmit={handleCreateTeam} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-200">
              Nom de l’équipe
            </label>
            <input
              required
              className="glass-input"
              placeholder="Ex. Nova Coders"
              value={teamForm.nom}
              onChange={(e) => setTeamForm({ ...teamForm, nom: e.target.value })}
            />
          </div>
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setOpenCreateTeam(false)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Créer l’équipe
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE : REJOINDRE ÉQUIPE */}
      <Modal
        open={openJoinTeam}
        onClose={() => setOpenJoinTeam(false)}
        title="Rejoindre une équipe"
        subtitle="Saisissez le code d’invitation partagé par le chef d’équipe."
      >
        <form onSubmit={handleJoinTeam} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-200">
              Code d’invitation
            </label>
            <input
              required
              className="glass-input font-mono uppercase"
              placeholder="Ex. A1B2C3D4"
              value={joinForm.codeInvitation}
              onChange={(e) => setJoinForm({ ...joinForm, codeInvitation: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-200">
              Votre rôle dans l’équipe
            </label>
            <select
              className="glass-input"
              value={joinForm.role}
              onChange={(e) => setJoinForm({ ...joinForm, role: e.target.value })}
            >
              {ROLES_EQUIPE.map((r) => (
                <option key={r} value={r}>
                  {r.replaceAll('_', ' ')}
                </option>
              ))}
            </select>
          </div>
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setOpenJoinTeam(false)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Rejoindre l’équipe
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE : DÉPOSER PROJET */}
      <Modal
        open={Boolean(openProjectModal)}
        onClose={() => setOpenProjectModal(null)}
        title={`Déposer le projet — ${openProjectModal?.nom || ''}`}
      >
        <form onSubmit={handleSubmitProject} className="space-y-3.5">
          <input
            required
            className="glass-input"
            placeholder="Titre du projet"
            value={projectForm.titre}
            onChange={(e) => setProjectForm({ ...projectForm, titre: e.target.value })}
          />
          <textarea
            rows={2}
            className="glass-input"
            placeholder="Résumé de votre solution"
            value={projectForm.description}
            onChange={(e) => setProjectForm({ ...projectForm, description: e.target.value })}
          />
          <input
            required
            className="glass-input"
            placeholder="Lien du dépôt GitHub (https://github.com/...)"
            value={projectForm.depotGithub}
            onChange={(e) => setProjectForm({ ...projectForm, depotGithub: e.target.value })}
          />
          <input
            className="glass-input"
            placeholder="Lien de présentation ou démo (optionnel)"
            value={projectForm.lienPresentation}
            onChange={(e) =>
              setProjectForm({ ...projectForm, lienPresentation: e.target.value })
            }
          />
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setOpenProjectModal(null)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Soumettre le livrable
            </button>
          </div>
        </form>
      </Modal>

      {/* MODALE : ÉVALUATION JURY */}
      <Modal
        open={Boolean(openEvalModal)}
        onClose={() => setOpenEvalModal(null)}
        title={`Évaluation Jury — ${openEvalModal?.titre || ''}`}
        subtitle="La note globale est pondérée automatiquement selon les critères du concours."
      >
        <form onSubmit={handleEvaluateProject} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-200">
              Identifiant du membre du jury
            </label>
            <input
              type="number"
              min={1}
              required
              className="glass-input"
              value={evalForm.juryId}
              onChange={(e) => setEvalForm({ ...evalForm, juryId: e.target.value })}
            />
          </div>

          <div className="grid grid-cols-3 gap-3">
            {[
              { key: 'noteInnovation', label: 'Innovation /20' },
              { key: 'noteTechnique', label: 'Technique /20' },
              { key: 'notePitch', label: 'Pitch /20' },
            ].map(({ key, label }) => (
              <div key={key}>
                <label className="mb-1 block text-xs font-semibold text-slate-200">
                  {label}
                </label>
                <input
                  type="number"
                  min={0}
                  max={20}
                  step="0.5"
                  required
                  className="glass-input"
                  value={evalForm[key]}
                  onChange={(e) => setEvalForm({ ...evalForm, [key]: e.target.value })}
                />
              </div>
            ))}
          </div>

          <div className="flex items-center justify-between rounded-2xl bg-crimson-500/15 border border-crimson-500/25 px-4 py-3 text-sm">
            <span className="font-medium text-crimson-200">Note pondérée calculée</span>
            <span className="font-display text-lg font-extrabold text-crimson-300">
              {weightedPreview} / 20
            </span>
          </div>

          <textarea
            rows={3}
            className="glass-input"
            placeholder="Commentaire et recommandations du jury..."
            value={evalForm.feedback}
            onChange={(e) => setEvalForm({ ...evalForm, feedback: e.target.value })}
          />

          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setOpenEvalModal(null)}
              className="btn-secondary"
            >
              Annuler
            </button>
            <button type="submit" className="btn-primary">
              Valider la note
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
