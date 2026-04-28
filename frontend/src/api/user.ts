import { api } from './client';

export const userApi = {
  me: () => api.get('/users/me').then((r) => r.data as any),
  updateProfile: (patch: Record<string, unknown>) =>
    api.put('/users/me', patch).then((r) => r.data as any),
  loginHistory: (page = 0, size = 20) =>
    api.get('/users/me/login-history', { params: { page, size } }).then((r) => r.data as any),
};
