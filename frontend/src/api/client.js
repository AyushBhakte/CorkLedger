import axios from 'axios';

export const IS_DEMO_MODE = import.meta.env.VITE_DEMO_MODE === 'true';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  timeout: 20000,
});

const demoReadyPromise = IS_DEMO_MODE ? import('./demoAdapter') : null;

api.interceptors.request.use(async (config) => {
  if (IS_DEMO_MODE) {
    const mod = await demoReadyPromise;
    config.adapter = mod.demoAdapter;
  }
  const token = localStorage.getItem('ws_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      const isLoginRequest = error.config?.url?.includes('/auth/login');
      if (!isLoginRequest) {
        localStorage.removeItem('ws_token');
        localStorage.removeItem('ws_user');
        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
      }
    }
    return Promise.reject(error);
  }
);

export function getErrorMessage(err, fallback = 'Something went wrong. Please try again.') {
  return err?.response?.data?.message || err?.message || fallback;
}

export async function downloadAuthorizedFile(url, filename, openInTab = false) {
  let res;
  try {
    res = await api.get(url, { responseType: 'blob' });
  } catch (err) {
    if (err?.response?.data instanceof Blob && err.response.data.type?.includes('json')) {
      try {
        const text = await err.response.data.text();
        err.response.data = JSON.parse(text);
      } catch {
        // Keep original error if blob isn't JSON
      }
    }
    throw err;
  }
  const blobUrl = URL.createObjectURL(res.data);
  const effectiveOpen = openInTab || res.data?.type?.includes('text/html');
  const effectiveName = res.data?.type?.includes('text/csv')
    ? filename.replace(/\.xlsx$/i, '.csv')
    : filename;
  if (effectiveOpen) {
    window.open(blobUrl, '_blank', 'noopener,noreferrer');
    setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
  } else {
    const link = document.createElement('a');
    link.href = blobUrl;
    link.download = effectiveName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(blobUrl), 10000);
  }
}

export default api;
