import axios, { AxiosError, AxiosRequestConfig } from 'axios';
import { useAuthStore } from '../store/authStore';

const baseURL = (import.meta as any).env?.VITE_API_BASE_URL || '/api';

export const api = axios.create({ baseURL, timeout: 30000 });

api.interceptors.request.use((cfg) => {
  const { accessToken } = useAuthStore.getState();
  if (accessToken) {
    cfg.headers = cfg.headers || {};
    (cfg.headers as any).Authorization = `Bearer ${accessToken}`;
  }
  return cfg;
});

let refreshing: Promise<string | null> | null = null;

async function tryRefresh(): Promise<string | null> {
  if (refreshing) return refreshing;
  const { refreshToken, setAccessToken, clear } = useAuthStore.getState();
  if (!refreshToken) return null;
  refreshing = axios
    .post(`${baseURL}/auth/refresh`, { refreshToken })
    .then((r) => {
      const data = r.data?.data;
      if (data?.accessToken) {
        setAccessToken(data.accessToken);
        return data.accessToken as string;
      }
      clear();
      return null;
    })
    .catch(() => {
      clear();
      return null;
    })
    .finally(() => {
      refreshing = null;
    });
  return refreshing;
}

api.interceptors.response.use(
  (res) => {
    const body = res.data;
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 0) {
        return Promise.reject(new Error(body.msg || 'request failed'));
      }
      return { ...res, data: body.data };
    }
    return res;
  },
  async (err: AxiosError) => {
    const cfg = err.config as AxiosRequestConfig & { _retry?: boolean };
    if (err.response?.status === 401 && !cfg._retry) {
      cfg._retry = true;
      const newToken = await tryRefresh();
      if (newToken) {
        cfg.headers = cfg.headers || {};
        (cfg.headers as any).Authorization = `Bearer ${newToken}`;
        return api.request(cfg);
      }
      if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(err);
  }
);
