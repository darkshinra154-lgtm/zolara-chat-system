import axios from 'axios';
import { getApiBaseUrl } from '../lib/config';
import { firebaseAuth } from '../lib/firebase';

interface RuntimeEnv {
  VITE_API_BASE_URL?: string;
  VITE_FIREBASE_API_KEY?: string;
  VITE_FIREBASE_AUTH_DOMAIN?: string;
  VITE_FIREBASE_PROJECT_ID?: string;
  VITE_FIREBASE_STORAGE_BUCKET?: string;
  VITE_FIREBASE_APP_ID?: string;
}

declare global {
  interface Window {
    _env_?: RuntimeEnv;
  }
}

interface UserParams {
  page?: number;
  limit?: number;
  search?: string;
}

const api = axios.create({
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Attach fresh Firebase ID token from memory on every request (never stored in localStorage)
api.interceptors.request.use(
  async (config) => {
    config.baseURL = getApiBaseUrl();
    const user = firebaseAuth.currentUser;
    if (user) {
      const idToken = await user.getIdToken();
      config.headers.Authorization = `Bearer ${idToken}`;
    }
    return config;
  },
  (error) => Promise.reject(error),
);

api.interceptors.response.use(
  (response) => response,
  (error) => Promise.reject(error),
);

export const apiService = {
  // Firebase session sync & admin verification
  syncSession: () => api.post('/auth/session'),
  getMe: () => api.get('/auth/me'),
  verifyAdmin: () => api.get('/auth/admin/verify'),
  logout: () => api.post('/auth/logout'),

  // Dashboard
  getDashboardStats: () => api.get('/dashboard/stats'),
  getUserStatistics: () => api.get('/dashboard/user-statistics'),

  // User management
  getUsers: (params?: UserParams) => api.get('/users', { params }),
  getUserById: (id: string) => api.get(`/users/${id}`),
  getUserBasicInfo: (id: string) => api.get(`/users/${id}/basic-info`),
  deleteUser: (id: string) => api.delete(`/users/${id}`),
  searchUser: (searchData: { email?: string; phoneNumber?: string }) =>
    api.post('/users/search', searchData),
  getBlockedUsers: () => api.get('/users/blocked'),
  blockUser: (data: { userId: string; blockUntil: string }) =>
    api.post('/users/block', data),
  unblockUser: (data: { userId: string }) => api.put('/users/unblock', data),
};

export default api;