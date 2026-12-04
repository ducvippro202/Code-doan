import axiosClient from './axiosClient';

const unwrap = (promise) => promise.then((res) => res.data?.data);

export const authApi = {
  login: (payload) => unwrap(axiosClient.post('/auth/login', payload)),
  me: () => unwrap(axiosClient.get('/auth/me')),
  changePassword: (payload) => unwrap(axiosClient.post('/auth/change-password', payload)),
};

export const profileApi = {
  getMe: () => unwrap(axiosClient.get('/profile/me')),
  updateMe: (payload) => unwrap(axiosClient.put('/profile/me', payload)),
};

export const majorApi = {
  getAll: () => unwrap(axiosClient.get('/majors')),
};

export const companyApi = {
  getAll: () => unwrap(axiosClient.get('/companies')),
  getMyInterns: () => unwrap(axiosClient.get('/companies/me/interns')),
};

export const batchApi = {
  getAll: () => unwrap(axiosClient.get('/batches')),
  getActive: () => unwrap(axiosClient.get('/batches/active')),
  create: (payload) => unwrap(axiosClient.post('/batches', payload)),
  update: (id, payload) => unwrap(axiosClient.put(`/batches/${id}`, payload)),
  toggleStatus: (id) => unwrap(axiosClient.patch(`/batches/${id}/toggle-status`)),
};

export const positionApi = {
  getApproved: (params) => unwrap(axiosClient.get('/positions/approved', { params })),
  getById: (id) => unwrap(axiosClient.get(`/positions/${id}`)),
  getMyCompany: () => unwrap(axiosClient.get('/positions/company/my')),
  create: (payload) => unwrap(axiosClient.post('/positions', payload)),
  update: (id, payload) => unwrap(axiosClient.put(`/positions/${id}`, payload)),
  submit: (id) => unwrap(axiosClient.patch(`/positions/${id}/submit`)),
  recall: (id) => unwrap(axiosClient.patch(`/positions/${id}/recall`)),
  getForFaculty: (status) =>
    unwrap(axiosClient.get('/positions/faculty', { params: status ? { status } : undefined })),
  approve: (id) => unwrap(axiosClient.put(`/positions/${id}/approve`)),
  reject: (id, reason) => unwrap(axiosClient.put(`/positions/${id}/reject`, { reason })),
};

export const applicationApi = {
  getMy: () => unwrap(axiosClient.get('/applications/my')),
  register: (positionId, note = '') =>
    unwrap(axiosClient.post('/applications', { positionId, note })),
  cancelMy: () => unwrap(axiosClient.delete('/applications/my')),
  getCompany: (params) => unwrap(axiosClient.get('/applications/company', { params })),
  approve: (id) => unwrap(axiosClient.put(`/applications/${id}/approve`)),
  reject: (id) => unwrap(axiosClient.put(`/applications/${id}/reject`)),
  approveAllPending: () => unwrap(axiosClient.post('/applications/company/approve-all-pending')),
};

export const studentApi = {
  getAll: (params) => unwrap(axiosClient.get('/students', { params })),
};

export const taskApi = {
  getMy: () => unwrap(axiosClient.get('/tasks/my')),
  getCompany: () => unwrap(axiosClient.get('/tasks/company')),
  create: (payload) => unwrap(axiosClient.post('/tasks', payload)),
  update: (id, payload) => unwrap(axiosClient.put(`/tasks/${id}`, payload)),
};

export const submissionApi = {
  submit: (taskId, file, studentNote = '') => {
    const formData = new FormData();
    formData.append('file', file);
    if (studentNote) formData.append('studentNote', studentNote);
    return unwrap(
      axiosClient.post(`/submissions/task/${taskId}`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
    );
  },
  saveFeedback: (submissionId, feedback) =>
    unwrap(axiosClient.put(`/submissions/${submissionId}/feedback`, { feedback })),
  download: async (submissionId, fallbackFileName = 'baocao.pdf') => {
    const res = await axiosClient.get(`/submissions/${submissionId}/download`, {
      responseType: 'blob',
    });
    const url = URL.createObjectURL(res.data);
    const link = document.createElement('a');
    link.href = url;
    link.download = fallbackFileName;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  },
};

export const evaluationApi = {
  getMy: () => unwrap(axiosClient.get('/evaluations/my')),
  getCompany: () => unwrap(axiosClient.get('/evaluations/company')),
  saveCompany: (studentId, payload) =>
    unwrap(axiosClient.put(`/evaluations/company/${studentId}`, payload)),
  getFaculty: () => unwrap(axiosClient.get('/evaluations/faculty')),
  saveFaculty: (studentId, payload) =>
    unwrap(axiosClient.put(`/evaluations/faculty/${studentId}`, payload)),
};
