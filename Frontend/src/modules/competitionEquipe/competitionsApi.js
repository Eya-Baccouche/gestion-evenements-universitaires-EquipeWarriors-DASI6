import api from '../../core/http/api';

const COMP_BASE = '/Competitions&Equipes/api/competitions';

export const competitionsApi = {
  list: () => api.get(COMP_BASE).then((r) => r.data),
  get: (id) => api.get(`${COMP_BASE}/${id}`).then((r) => r.data),
  create: (payload) => api.post(COMP_BASE, payload).then((r) => r.data),
  updateStatus: (id, nouveauStatut) =>
    api.put(`${COMP_BASE}/${id}/statut`, null, { params: { nouveauStatut } }).then((r) => r.data),
  closeAndPublishPodium: (id) =>
    api.put(`${COMP_BASE}/${id}/cloturer`).then((r) => r.data),
  listParentEvents: () => api.get(`${COMP_BASE}/evenements`).then((r) => r.data),
  getParentEvent: (competitionId) =>
    api.get(`${COMP_BASE}/${competitionId}/evenement`).then((r) => r.data),

  listTeams: (competitionId) =>
    api.get(`${COMP_BASE}/${competitionId}/equipes`).then((r) => r.data),
  createTeam: (competitionId, payload) =>
    api.post(`${COMP_BASE}/${competitionId}/equipes`, payload).then((r) => r.data),
  joinTeamByCode: (codeInvitation, userId, role) =>
    api
      .post(`${COMP_BASE}/equipes/rejoindre`, null, {
        params: { codeInvitation, userId, role },
      })
      .then((r) => r.data),

  submitProject: (payload) => api.post(`${COMP_BASE}/projets`, payload).then((r) => r.data),
  getTeamProject: (equipeId) =>
    api.get(`${COMP_BASE}/projets/equipe/${equipeId}`).then((r) => r.data),
  evaluateProject: (payload) =>
    api.post(`${COMP_BASE}/evaluations`, payload).then((r) => r.data),

  applySolo: (payload) =>
    api.post(`${COMP_BASE}/matching/postuler`, payload).then((r) => r.data),
  getSuggestions: (candidatureId) =>
    api.get(`${COMP_BASE}/matching/suggestions/${candidatureId}`).then((r) => r.data),

  listAnnouncements: (competitionId) =>
    api.get(`${COMP_BASE}/${competitionId}/annonces`).then((r) => r.data),
  postAnnouncement: (competitionId, payload) =>
    api.post(`${COMP_BASE}/${competitionId}/annonces`, payload).then((r) => r.data),
};
