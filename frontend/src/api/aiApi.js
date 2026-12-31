import axiosClient from './axiosClient.js';

export const aiApi = {
  chat: (conversationId, message) =>
    axiosClient.post('/api/ai/chat', { conversationId, message }).then((r) => r.data),
  classifyTicket: (title, description) =>
    axiosClient.post('/api/ai/classify-ticket', { title, description }).then((r) => r.data),
  agentAssist: (payload) =>
    axiosClient.post('/api/ai/agent-assist', payload).then((r) => r.data),
  listConversations: () => axiosClient.get('/api/ai/conversations').then((r) => r.data),
  getConversation: (id) => axiosClient.get(`/api/ai/conversations/${id}`).then((r) => r.data),
  deleteConversation: (id) => axiosClient.delete(`/api/ai/conversations/${id}`),
};
