import api from '../../core/http/api';

export const sponsorsApi = {
  listSponsors: () => api.get('/api/sponsors').then((r) => r.data),
  createSponsor: (payload) => api.post('/api/sponsors', payload).then((r) => r.data),
  listPacks: () => api.get('/api/packs').then((r) => r.data),
  createPack: (payload) => api.post('/api/packs', payload).then((r) => r.data),
  listConventions: () => api.get('/api/conventions').then((r) => r.data),
  createSolicitation: (payload) =>
    api.post('/api/conventions/sollicitations', payload).then((r) => r.data),
  processSolicitation: (id, decision) =>
    api.put(`/api/conventions/${id}/traiter`, { decision }).then((r) => r.data),
  validateConvention: (id) =>
    api.put(`/api/conventions/${id}/valider`).then((r) => r.data),
};
