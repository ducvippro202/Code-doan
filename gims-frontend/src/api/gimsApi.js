import axiosClient from './axiosClient';

const unwrap = (promise) => promise.then((res) => res.data?.data);

async function downloadBinaryFile(url, fallbackFileName) {
  const res = await axiosClient.get(url, { responseType: 'blob' });
  const blobUrl = URL.createObjectURL(res.data);
  const link = document.createElement('a');
  link.href = blobUrl;
  link.download = fallbackFileName;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(blobUrl);
}

export const authApi = {
  login: (payload) => unwrap(axiosClient.post('/auth/login', payload)),
  registerLecturer: (payload) => unwrap(axiosClient.post('/auth/register-lecturer', payload)),
  logout: () => unwrap(axiosClient.post('/auth/logout')),
  me: () => unwrap(axiosClient.get('/auth/me')),
  changePassword: (payload) => unwrap(axiosClient.post('/auth/change-password', payload)),
};

export const profileApi = {
  getMe: () => unwrap(axiosClient.get('/profile/me')),
  updateMe: (payload) => unwrap(axiosClient.put('/profile/me', payload)),
};

export const accountApi = {
  getAll: (params) => unwrap(axiosClient.get('/accounts', { params })),
  getPaged: (params) => unwrap(axiosClient.get('/accounts/paged', { params })),
  createStudent: (payload) => unwrap(axiosClient.post('/accounts/students', payload)),
  updateStudent: (userId, payload) => unwrap(axiosClient.put(`/accounts/students/${userId}`, payload)),
  downloadStudentImportTemplate: () =>
    downloadBinaryFile('/accounts/students/import-template', 'Mau_Nhap_SinhVien_GIMS.xlsx'),
  previewStudentImport: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return unwrap(
      axiosClient.post('/accounts/students/import/preview', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 120000,
      })
    );
  },
  importStudents: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return unwrap(
      axiosClient.post('/accounts/students/import', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 180000,
      })
    );
  },
  exportStudentImportResult: async (createdRows) => {
    const res = await axiosClient.post('/accounts/students/import/export-result', createdRows, {
      responseType: 'blob',
      timeout: 60000,
    });
    const blobUrl = URL.createObjectURL(res.data);
    const link = document.createElement('a');
    link.href = blobUrl;
    link.download = 'DanhSach_TaiKhoan_SinhVien_GIMS.xlsx';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(blobUrl);
  },
  createCompany: (payload) => unwrap(axiosClient.post('/accounts/companies', payload)),
  updateCompany: (userId, payload) => unwrap(axiosClient.put(`/accounts/companies/${userId}`, payload)),
  createLecturer: (payload) => unwrap(axiosClient.post('/accounts/lecturers', payload)),
  updateLecturer: (userId, payload) => unwrap(axiosClient.put(`/accounts/lecturers/${userId}`, payload)),
  approveLecturer: (userId) => unwrap(axiosClient.post(`/accounts/lecturers/${userId}/approve`)),
  rejectLecturer: (userId) => unwrap(axiosClient.delete(`/accounts/lecturers/${userId}/reject`)),
  toggleActive: (userId) => unwrap(axiosClient.patch(`/accounts/${userId}/toggle-active`)),
  resetPassword: (userId) => unwrap(axiosClient.post(`/accounts/${userId}/reset-password`)),
};

export const majorApi = {
  getAll: () => unwrap(axiosClient.get('/majors')),
};

export const companyApi = {
  getAll: () => unwrap(axiosClient.get('/companies')),
  create: (payload) => unwrap(axiosClient.post('/companies', payload)),
  update: (id, payload) => unwrap(axiosClient.put(`/companies/${id}`, payload)),
  toggleApproved: (id) => unwrap(axiosClient.patch(`/companies/${id}/toggle-approved`)),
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
  getApprovedPaged: (params) => unwrap(axiosClient.get('/positions/approved/paged', { params })),
  getById: (id) => unwrap(axiosClient.get(`/positions/${id}`)),
  getMyCompany: (params) => unwrap(axiosClient.get('/positions/company/my', { params })),
  create: (payload) => unwrap(axiosClient.post('/positions', payload)),
  update: (id, payload) => unwrap(axiosClient.put(`/positions/${id}`, payload)),
  submit: (id) => unwrap(axiosClient.patch(`/positions/${id}/submit`)),
  recall: (id) => unwrap(axiosClient.patch(`/positions/${id}/recall`)),
  getForFaculty: (status) =>
    unwrap(axiosClient.get('/positions/faculty', { params: status ? { status } : undefined })),
  getForFacultyPaged: (params) => unwrap(axiosClient.get('/positions/faculty/paged', { params })),
  approve: (id) => unwrap(axiosClient.put(`/positions/${id}/approve`)),
  reject: (id, reason) => unwrap(axiosClient.put(`/positions/${id}/reject`, { reason })),
};

export const applicationApi = {
  getMy: () => unwrap(axiosClient.get('/applications/my')),
  register: (positionId, note = '') =>
    unwrap(axiosClient.post('/applications', { positionId, note })),
  cancelMy: () => unwrap(axiosClient.delete('/applications/my')),
  getCompany: (params) => unwrap(axiosClient.get('/applications/company', { params })),
  getCompanyPaged: (params) => unwrap(axiosClient.get('/applications/company/paged', { params })),
  approve: (id) => unwrap(axiosClient.put(`/applications/${id}/approve`)),
  reject: (id) => unwrap(axiosClient.put(`/applications/${id}/reject`)),
  approveAllPending: () => unwrap(axiosClient.post('/applications/company/approve-all-pending')),
  assignLecturer: (id, lecturerId) =>
    unwrap(axiosClient.patch(`/applications/${id}/lecturer`, { lecturerId })),
};

export const studentApi = {
  getAll: (params) => unwrap(axiosClient.get('/students', { params })),
  getPaged: (params) => unwrap(axiosClient.get('/students/paged', { params })),
  updateInternStatus: (studentId, internStatus) =>
    unwrap(axiosClient.patch(`/students/${studentId}/intern-status`, { internStatus })),
  getLecturers: () => unwrap(axiosClient.get('/students/lecturers')),
};

export const taskApi = {
  getMy: () => unwrap(axiosClient.get('/tasks/my')),
  getCompany: () => unwrap(axiosClient.get('/tasks/company')),
  create: (payload) => unwrap(axiosClient.post('/tasks', payload)),
  update: (id, payload) => unwrap(axiosClient.put(`/tasks/${id}`, payload)),
  delete: (id) => unwrap(axiosClient.delete(`/tasks/${id}`)),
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

export const notificationApi = {
  getMy: () => unwrap(axiosClient.get('/notifications/my')),
  markRead: (id) => unwrap(axiosClient.patch(`/notifications/${id}/read`)),
  markAllRead: () => unwrap(axiosClient.patch('/notifications/read-all')),
};

export const reportApi = {
  downloadGradesExcel: () => downloadBinaryFile('/reports/grades/excel', 'BangDiem_ThucTap_GIMS.xlsx'),
  downloadSummaryPdf: () => downloadBinaryFile('/reports/summary/pdf', 'BaoCao_ThucTap_GIMS.pdf'),
};
