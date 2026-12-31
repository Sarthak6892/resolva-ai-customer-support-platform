import axiosClient from './axiosClient.js';

export const ticketApi = {
  list: (params) => axiosClient.get('/api/tickets', { params }).then((r) => r.data),
  get: (id) => axiosClient.get(`/api/tickets/${id}`).then((r) => r.data),
  create: (payload) => axiosClient.post('/api/tickets', payload).then((r) => r.data),
  update: (id, payload) => axiosClient.put(`/api/tickets/${id}`, payload).then((r) => r.data),
  assign: (id, agentId) => axiosClient.patch(`/api/tickets/${id}/assign`, { agentId }).then((r) => r.data),
  updateStatus: (id, status) => axiosClient.patch(`/api/tickets/${id}/status`, { status }).then((r) => r.data),
  getMessages: (id) => axiosClient.get(`/api/tickets/${id}/messages`).then((r) => r.data),
  addMessage: (id, message) => axiosClient.post(`/api/tickets/${id}/messages`, { message }).then((r) => r.data),
};
