import axiosClient from './axiosClient.js';

export const orderApi = {
  list: () => axiosClient.get('/api/orders').then((r) => r.data),
  getByOrderNumber: (orderNumber) => axiosClient.get(`/api/orders/${encodeURIComponent(orderNumber)}`).then((r) => r.data),
};
