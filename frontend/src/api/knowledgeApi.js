import axiosClient from './axiosClient.js';

export const knowledgeApi = {
  list: () => axiosClient.get('/api/knowledge/documents').then((r) => r.data),
  upload: (file, category, accessScope) => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('category', category);
    formData.append('accessScope', accessScope);
    return axiosClient.post('/api/knowledge/documents', formData).then((r) => r.data);
  },
  reprocess: (id) => axiosClient.post(`/api/knowledge/documents/${id}/reprocess`).then((r) => r.data),
  remove: (id) => axiosClient.delete(`/api/knowledge/documents/${id}`),
};
