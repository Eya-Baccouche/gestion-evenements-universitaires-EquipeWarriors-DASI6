import api from '../../core/http/api';

export const evenementsApi = {
  list: () => api.get('/events').then((r) => r.data),
  get: (id) => api.get(`/events/${id}`).then((r) => r.data),
  create: (payload) => api.post('/events', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/events/${id}`, payload).then((r) => r.data),
  publish: (id) => api.put(`/events/${id}/publish`).then((r) => r.data),
  cancel: (id) => api.put(`/events/${id}/cancel`).then((r) => r.data),
  complete: (id) => api.put(`/events/${id}/complete`).then((r) => r.data),
  register: (eventId, participantId) =>
    api.post(`/events/${eventId}/registrations`, { participantId }).then((r) => r.data),
  listRegistrations: (eventId) =>
    api.get(`/events/${eventId}/registrations`).then((r) => r.data),
};
