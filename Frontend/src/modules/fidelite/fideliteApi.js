import api from '../../core/http/api';

export const fideliteApi = {
  getMyAccount: () => api.get('/loyalty/me').then((r) => r.data),
  getMyMovements: () => api.get('/loyalty/me/movements').then((r) => r.data),
  getAccount: (participantId) =>
    api.get(`/loyalty/accounts/${participantId}`).then((r) => r.data),
  getAccountMovements: (participantId) =>
    api.get(`/loyalty/accounts/${participantId}/movements`).then((r) => r.data),
  getLeaderboard: () => api.get('/loyalty/leaderboard').then((r) => r.data),
  listAccounts: () => api.get('/loyalty/accounts').then((r) => r.data),
  adjustPoints: (participantId, payload) =>
    api.post(`/loyalty/accounts/${participantId}/adjustments`, payload).then((r) => r.data),
  listRewards: () => api.get('/rewards').then((r) => r.data),
  createReward: (payload) => api.post('/rewards', payload).then((r) => r.data),
  redeemReward: (id) => api.post(`/rewards/${id}/redeem`).then((r) => r.data),
};
