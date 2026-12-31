import axios from 'axios';
import { store } from '../store/store.js';
import { clearCredentials } from '../store/authSlice.js';

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '';

const axiosClient = axios.create({
  baseURL,
  timeout: 60000,
});

axiosClient.interceptors.request.use((config) => {
  const token = store.getState().auth.token;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const isAuthEndpoint = error.config?.url?.startsWith('/api/auth/');
    if (status === 401 && !isAuthEndpoint) {
      store.dispatch(clearCredentials());
    }
    return Promise.reject(error);
  }
);

export default axiosClient;
