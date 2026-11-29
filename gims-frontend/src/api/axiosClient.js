import axios from 'axios';

export const TOKEN_STORAGE_KEY = 'gims_jwt_token';
export const USER_STORAGE_KEY = 'gims_current_user';

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
});

axiosClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || '';
    if (status === 401 && !requestUrl.includes('/auth/login')) {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
      localStorage.removeItem(USER_STORAGE_KEY);
      window.dispatchEvent(new Event('gims:unauthorized'));
    }
    return Promise.reject(error);
  }
);

export function getApiErrorMessage(error, fallback = 'Không thể kết nối đến máy chủ Backend') {
  if (error?.response?.data?.message) {
    return error.response.data.message;
  }
  if (error?.code === 'ERR_NETWORK' || !error?.response) {
    return 'Không thể kết nối tới máy chủ Backend (http://localhost:8080). Hãy chắc chắn Spring Boot và MySQL đang chạy.';
  }
  return error?.message || fallback;
}

export default axiosClient;
