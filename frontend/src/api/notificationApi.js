import axiosClient from './axiosClient.js';

export const notificationApi = {
  list: () => axiosClient.get('/api/notifications').then((r) => r.data),
  markRead: (id) => axiosClient.patch(`/api/notifications/${id}/read`).then((r) => r.data),
};
