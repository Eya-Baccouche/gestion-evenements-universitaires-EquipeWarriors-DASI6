import api from '../../core/http/api';

export const logistiqueApi = {
  listEquipment: () => api.get('/api/logistique/equipements').then((r) => r.data),
  createEquipment: (payload) =>
    api.post('/api/logistique/equipements', payload).then((r) => r.data),
  listLoans: () => api.get('/api/logistique/emprunts').then((r) => r.data),
  createLoan: (payload) =>
    api.post('/api/logistique/emprunts', payload).then((r) => r.data),
  approveLoan: (id) =>
    api.put(`/api/logistique/emprunts/${id}/approuver`).then((r) => r.data),
  returnLoan: (id, payload) =>
    api.put(`/api/logistique/emprunts/${id}/restituer`, payload).then((r) => r.data),
  cancelLoan: (id) =>
    api.put(`/api/logistique/emprunts/${id}/annuler`).then((r) => r.data),
  listStands: () => api.get('/api/logistique/stands').then((r) => r.data),
  createStand: (payload) =>
    api.post('/api/logistique/stands', payload).then((r) => r.data),
  assignStand: (id, payload) =>
    api.put(`/api/logistique/stands/${id}/affecter`, payload).then((r) => r.data),
  releaseStand: (id) =>
    api.put(`/api/logistique/stands/${id}/liberer`).then((r) => r.data),
};
