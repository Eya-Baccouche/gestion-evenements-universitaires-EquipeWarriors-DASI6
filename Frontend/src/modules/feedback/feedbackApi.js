import api from '../../core/http/api';

export const feedbackApi = {
  listSpeakers: () => api.get('/speakers').then((r) => r.data),
  createSpeaker: (payload) => api.post('/speakers', payload).then((r) => r.data),
  createAssignment: (payload) => api.post('/assignments', payload).then((r) => r.data),
  listSpeakerAssignments: (speakerId) =>
    api.get(`/speakers/${speakerId}/assignments`).then((r) => r.data),
  listEventFeedback: (eventId) =>
    api.get(`/events/${eventId}/feedback`).then((r) => r.data),
  postEventFeedback: (eventId, payload) =>
    api.post(`/events/${eventId}/feedback`, payload).then((r) => r.data),
};
