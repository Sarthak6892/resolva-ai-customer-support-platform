import axiosClient from './axiosClient.js';

export const authApi = {
  login: (payload) => axiosClient.post('/api/auth/login', payload).then((r) => r.data),
  register: (payload) => axiosClient.post('/api/auth/register', payload).then((r) => r.data),
  me: () => axiosClient.get('/api/users/me').then((r) => r.data),
  listUsers: (params) => axiosClient.get('/api/users', { params }).then((r) => r.data),
  listAgents: () => axiosClient.get('/api/users/agents').then((r) => r.data),
  updateRole: (id, role) => axiosClient.patch(`/api/users/${id}/role`, { role }).then((r) => r.data),
  updateStatus: (id, enabled) => axiosClient.patch(`/api/users/${id}/status`, { enabled }).then((r) => r.data),
};
