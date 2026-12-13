import axios from 'axios';

export const TOKEN_STORAGE_KEY = 'gims_jwt_token';
export const USER_STORAGE_KEY = 'gims_current_user';

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 60000,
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

const IS_LOCAL_API = !import.meta.env.VITE_API_BASE_URL;
const BACKEND_UNREACHABLE_MSG = IS_LOCAL_API
  ? 'Không thể kết nối tới máy chủ Backend (http://localhost:8080). Hãy chắc chắn Spring Boot và MySQL đang chạy.'
  : 'Không thể kết nối tới máy chủ Backend. Nếu hệ thống vừa khởi động lại sau thời gian nghỉ, vui lòng đợi khoảng 30–50 giây rồi thử lại.';

export function getApiErrorMessage(error, fallback = 'Không thể kết nối đến máy chủ Backend') {
  const backendMsg = error?.response?.data?.message;
  if (typeof backendMsg === 'string' && backendMsg.trim()) {
    return backendMsg.trim();
  }

  if (error?.code === 'ECONNABORTED') {
    return 'Yêu cầu quá thời gian chờ phản hồi từ máy chủ. Vui lòng thử lại.';
  }

  if (error?.code === 'ERR_NETWORK' || !error?.response) {
    return BACKEND_UNREACHABLE_MSG;
  }

  const status = error.response.status;
  if (status === 502 || status === 503 || status === 504) {
    return `${BACKEND_UNREACHABLE_MSG} (HTTP ${status})`;
  }
  if (status === 500) {
    // Khi Backend tắt, Vite dev proxy thường trả HTTP 500 với body rỗng hoặc chuỗi text thô
    const rawData = error.response.data;
    const isEmptyOrRawProxyError =
      !rawData ||
      typeof rawData === 'string' ||
      (typeof rawData === 'object' && !rawData.timestamp);
    if (isEmptyOrRawProxyError) {
      return `${BACKEND_UNREACHABLE_MSG} (HTTP 500)`;
    }
    return 'Máy chủ gặp lỗi nội bộ khi xử lý yêu cầu (HTTP 500). Vui lòng thử lại sau.';
  }
  if (status === 400) {
    return 'Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại thông tin đã nhập.';
  }
  if (status === 401) {
    return 'Phiên đăng nhập đã hết hạn hoặc thông tin xác thực không đúng. Vui lòng đăng nhập lại.';
  }
  if (status === 403) {
    return 'Bạn không có quyền thực hiện thao tác này.';
  }
  if (status === 404) {
    return 'Không tìm thấy tài nguyên hoặc dữ liệu yêu cầu trên máy chủ (HTTP 404).';
  }
  if (status === 429) {
    return 'Bạn thao tác quá nhiều lần trong thời gian ngắn. Vui lòng thử lại sau ít phút.';
  }
  if (status >= 500) {
    return `Máy chủ gặp sự cố (HTTP ${status}). Vui lòng thử lại sau.`;
  }

  return fallback;
}

export default axiosClient;
