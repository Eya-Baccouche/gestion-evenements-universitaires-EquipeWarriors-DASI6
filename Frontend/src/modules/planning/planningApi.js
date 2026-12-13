import api from '../../core/http/api';

export const planningApi = {
  listBuildings: () => api.get('/api/planning/batiments').then((r) => r.data),
  listRooms: () => api.get('/api/planning/salles').then((r) => r.data),
  listAvailableRooms: (params) =>
    api.get('/api/planning/salles/disponibles', { params }).then((r) => r.data),
  checkAvailability: (salleId, params) =>
    api.get(`/api/planning/salles/${salleId}/disponibilite`, { params }).then((r) => r.data),
  listReservations: () => api.get('/api/planning/reservations').then((r) => r.data),
  listMyReservations: () =>
    api.get('/api/planning/reservations/mes-reservations').then((r) => r.data),
  createReservation: (payload) =>
    api.post('/api/planning/reservations', payload).then((r) => r.data),
  validateReservation: (id) =>
    api.patch(`/api/planning/reservations/${id}/valider`).then((r) => r.data),
  refuseReservation: (id, motifRefus) =>
    api.patch(`/api/planning/reservations/${id}/refuser`, { motifRefus }).then((r) => r.data),
  cancelReservation: (id) =>
    api.patch(`/api/planning/reservations/${id}/annuler`).then((r) => r.data),
  getStats: (params) =>
    api.get('/api/planning/statistiques/occupation', { params }).then((r) => r.data),
};
