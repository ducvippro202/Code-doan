import React, { createContext, useContext, useEffect, useState } from 'react';
import {
  INITIAL_BATCHES,
  INITIAL_POSITIONS,
  INITIAL_STUDENTS,
  INITIAL_TASKS,
  ROLE_USERS,
} from '../data/mockData';
import { calculateCriteriaAverage, formatTodayVN } from '../utils/helpers';

const STORAGE_KEY = 'gims_tlu_react_state_v1';

const AppStateContext = createContext(null);

function loadInitialState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && parsed.positions && parsed.students && parsed.tasks && parsed.batches) {
        return parsed;
      }
    }
  } catch {
    // fallback to default mock state
  }
  return {
    currentRole: null,
    batches: INITIAL_BATCHES,
    positions: INITIAL_POSITIONS,
    students: INITIAL_STUDENTS,
    tasks: INITIAL_TASKS,
  };
}

export function AppStateProvider({ children }) {
  const [state, setState] = useState(loadInitialState);
  const [toasts, setToasts] = useState([]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // ignore storage quota errors
    }
  }, [state]);

  const showToast = (message, type = 'success') => {
    const id = Date.now() + Math.random();
    setToasts((prev) => [...prev, { id, message, type }]);
    window.setTimeout(() => {
      setToasts((prev) => prev.filter((item) => item.id !== id));
    }, 3600);
  };

  const dismissToast = (id) => {
    setToasts((prev) => prev.filter((item) => item.id !== id));
  };

  // ---- AUTH ----
  const loginAs = (role) => {
    setState((prev) => ({ ...prev, currentRole: role }));
    const user = ROLE_USERS[role];
    if (user) {
      showToast(`Đã đăng nhập với vai trò ${user.displayName}`, 'info');
    }
  };

  const logout = () => {
    setState((prev) => ({ ...prev, currentRole: null }));
  };

  const resetDemoData = () => {
    setState((prev) => ({
      currentRole: prev.currentRole,
      batches: INITIAL_BATCHES,
      positions: INITIAL_POSITIONS,
      students: INITIAL_STUDENTS,
      tasks: INITIAL_TASKS,
    }));
    showToast('Đã khôi phục toàn bộ dữ liệu mẫu ban đầu', 'info');
  };

  // ---- SINH VIÊN (Nguyễn Văn An — sv-1) ----
  const registerPosition = (positionId) => {
    const activeBatch = state.batches[0];
    if (activeBatch && activeBatch.status !== 'open') {
      showToast('Đợt đăng ký hiện đã đóng, không thể đăng ký mới', 'warning');
      return;
    }

    const targetPos = state.positions.find((p) => p.id === positionId);
    if (!targetPos) return;

    setState((prev) => {
      const me = prev.students.find((s) => s.id === 'sv-1');
      if (me?.positionId) {
        return prev;
      }

      const positions = prev.positions.map((pos) =>
        pos.id === positionId
          ? { ...pos, registeredCount: pos.registeredCount + 1 }
          : pos
      );

      const students = prev.students.map((sv) =>
        sv.id === 'sv-1'
          ? {
              ...sv,
              positionId: targetPos.id,
              positionShort: targetPos.title,
              company: targetPos.company,
              companyShort: targetPos.companyShort,
              registeredDate: formatTodayVN(),
              approvalStatus: 'pending',
            }
          : sv
      );

      return { ...prev, positions, students };
    });

    showToast(`Đăng ký thành công vị trí "${targetPos.title}"`, 'success');
  };

  const cancelRegistration = () => {
    const me = state.students.find((s) => s.id === 'sv-1');
    if (!me?.positionId) return;
    const oldPosId = me.positionId;

    setState((prev) => {
      const positions = prev.positions.map((pos) =>
        pos.id === oldPosId
          ? { ...pos, registeredCount: Math.max(0, pos.registeredCount - 1) }
          : pos
      );

      const students = prev.students.map((sv) =>
        sv.id === 'sv-1'
          ? {
              ...sv,
              positionId: null,
              positionShort: 'Chưa đăng ký',
              company: '',
              companyShort: 'Chưa có',
              approvalStatus: 'none',
            }
          : sv
      );

      return { ...prev, positions, students };
    });

    showToast('Đã hủy đăng ký vị trí thực tập', 'warning');
  };

  const submitStudentTask = (taskId, fileName, note) => {
    setState((prev) => {
      const tasks = prev.tasks.map((task) => {
        if (task.id !== taskId) return task;
        const alreadySubmitted = task.studentStatus === 'Đã nộp';
        return {
          ...task,
          studentStatus: 'Đã nộp',
          submittedAt: formatTodayVN(),
          submissionFile: fileName || 'BaoCaoThucTap_NguyenVanAn.pdf',
          submissionNote: note || '',
          submittedCount: alreadySubmitted ? task.submittedCount : task.submittedCount + 1,
        };
      });

      const submittedTotal = tasks.filter((t) => t.studentStatus === 'Đã nộp').length;
      const newProgress = Math.round((submittedTotal / Math.max(1, tasks.length)) * 100);

      const students = prev.students.map((sv) =>
        sv.id === 'sv-1'
          ? {
              ...sv,
              submittedTasks: submittedTotal,
              totalTasks: tasks.length,
              progress: newProgress,
            }
          : sv
      );

      return { ...prev, tasks, students };
    });

    showToast('Nộp báo cáo thực tập thành công', 'success');
  };

  // ---- DOANH NGHIỆP ----
  const saveCompanyPosition = (payload, editingId = null) => {
    setState((prev) => {
      if (editingId) {
        const positions = prev.positions.map((p) =>
          p.id === editingId ? { ...p, ...payload } : p
        );
        return { ...prev, positions };
      }

      const newPos = {
        id: `pos-${Date.now()}`,
        company: 'Viện Khoa học Thủy lợi Việt Nam',
        companyShort: 'Viện KH Thủy lợi VN',
        period: '20/01/2026 – 20/05/2026',
        registeredCount: 0,
        approvedCount: 0,
        submittedDate: formatTodayVN(),
        ...payload,
      };
      return { ...prev, positions: [newPos, ...prev.positions] };
    });

    const msg = editingId
      ? 'Đã cập nhật thông tin vị trí tuyển dụng'
      : payload.status === 'pending'
      ? 'Đã gửi vị trí tuyển dụng tới Khoa để duyệt'
      : 'Đã lưu bản nháp vị trí tuyển dụng';
    showToast(msg, 'success');
  };

  const updatePositionStatus = (positionId, newStatus, toastMsg) => {
    setState((prev) => ({
      ...prev,
      positions: prev.positions.map((p) =>
        p.id === positionId ? { ...p, status: newStatus } : p
      ),
    }));
    showToast(toastMsg || 'Đã cập nhật trạng thái vị trí', 'info');
  };

  const updateStudentApproval = (studentId, newApprovalStatus) => {
    const activeBatch = state.batches[0];
    if (activeBatch?.status === 'open') {
      showToast('Đợt đăng ký đang mở, chỉ duyệt được sau khi Khoa đóng đợt', 'warning');
      return;
    }

    const targetSv = state.students.find((s) => s.id === studentId);
    if (!targetSv) return;

    setState((prev) => {
      const students = prev.students.map((sv) =>
        sv.id === studentId
          ? {
              ...sv,
              approvalStatus: newApprovalStatus,
              internStatus:
                newApprovalStatus === 'approved' && sv.internStatus === 'Chưa bắt đầu'
                  ? 'Đang thực tập'
                  : sv.internStatus,
            }
          : sv
      );

      // Đồng bộ lại số đã duyệt trên vị trí tương ứng
      const positions = prev.positions.map((pos) => {
        if (pos.id !== targetSv.positionId) return pos;
        const approvedForPos = students.filter(
          (s) => s.positionId === pos.id && s.approvalStatus === 'approved'
        ).length;
        return { ...pos, approvedCount: approvedForPos };
      });

      return { ...prev, students, positions };
    });

    showToast(
      newApprovalStatus === 'approved'
        ? `Đã duyệt đăng ký thực tập của ${targetSv.name}`
        : `Đã từ chối đăng ký của ${targetSv.name}`,
      newApprovalStatus === 'approved' ? 'success' : 'warning'
    );
  };

  const approveAllPendingForCompany = () => {
    const activeBatch = state.batches[0];
    if (activeBatch?.status === 'open') {
      showToast('Đợt đăng ký đang mở, chỉ duyệt được sau khi Khoa đóng đợt', 'warning');
      return;
    }

    setState((prev) => {
      const students = prev.students.map((sv) =>
        sv.company === 'Viện Khoa học Thủy lợi Việt Nam' && sv.approvalStatus === 'pending'
          ? { ...sv, approvalStatus: 'approved' }
          : sv
      );
      const positions = prev.positions.map((pos) => {
        if (pos.company !== 'Viện Khoa học Thủy lợi Việt Nam') return pos;
        const approvedForPos = students.filter(
          (s) => s.positionId === pos.id && s.approvalStatus === 'approved'
        ).length;
        return { ...pos, approvedCount: approvedForPos };
      });
      return { ...prev, students, positions };
    });
    showToast('Đã duyệt toàn bộ hồ sơ đang chờ theo chỉ tiêu', 'success');
  };

  const createCompanyTask = (payload) => {
    setState((prev) => {
      const newTask = {
        id: `task-${Date.now()}`,
        company: 'Viện Khoa học Thủy lợi Việt Nam',
        title: payload.title,
        deadline: payload.deadline,
        companyStatus: payload.companyStatus || 'Đang mở',
        submittedCount: 0,
        totalAssigned: 4,
        description: payload.description,
        detailedRequirements: payload.detailedRequirements,
        studentStatus: payload.companyStatus === 'Sắp mở' ? 'Chưa mở nộp' : 'Chờ nộp',
        submittedAt: null,
        submissionFile: null,
        submissionNote: '',
        companyFeedback: '',
      };

      const tasks = [...prev.tasks, newTask];
      const submittedAn = tasks.filter((t) => t.studentStatus === 'Đã nộp').length;
      const students = prev.students.map((sv) =>
        sv.id === 'sv-1'
          ? {
              ...sv,
              totalTasks: tasks.length,
              progress: Math.round((submittedAn / tasks.length) * 100),
            }
          : sv
      );
      return { ...prev, tasks, students };
    });
    showToast(`Đã giao nhiệm vụ mới "${payload.title}"`, 'success');
  };

  const saveTaskFeedback = (taskId, feedback) => {
    setState((prev) => ({
      ...prev,
      tasks: prev.tasks.map((t) =>
        t.id === taskId ? { ...t, companyFeedback: feedback } : t
      ),
    }));
    showToast('Đã lưu nhận xét cho bài nộp của sinh viên', 'success');
  };

  const saveCompanyEvaluation = (studentId, criteria, comment) => {
    const avg = calculateCriteriaAverage(criteria);
    setState((prev) => ({
      ...prev,
      students: prev.students.map((sv) =>
        sv.id === studentId
          ? {
              ...sv,
              companyCriteria: { ...criteria },
              companyScore: avg > 0 ? avg : null,
              companyComment: comment,
            }
          : sv
      ),
    }));
    const targetSv = state.students.find((s) => s.id === studentId);
    showToast(`Đã lưu đánh giá (${avg}/10) cho ${targetSv?.name || 'sinh viên'}`, 'success');
  };

  // ---- GIẢNG VIÊN / KHOA ----
  const saveLecturerGrade = (studentId, score) => {
    const num = Number(score);
    if (Number.isNaN(num) || num < 0 || num > 10) {
      showToast('Điểm giảng viên phải nằm trong khoảng từ 0 đến 10', 'error');
      return;
    }
    const rounded = Number(num.toFixed(1));
    setState((prev) => ({
      ...prev,
      students: prev.students.map((sv) =>
        sv.id === studentId ? { ...sv, lecturerScore: rounded } : sv
      ),
    }));
    const targetSv = state.students.find((s) => s.id === studentId);
    showToast(`Đã lưu điểm giảng viên (${rounded}) cho ${targetSv?.name || 'sinh viên'}`, 'success');
  };

  const saveBatch = (payload, editingId = null) => {
    setState((prev) => {
      if (editingId) {
        return {
          ...prev,
          batches: prev.batches.map((b) => (b.id === editingId ? { ...b, ...payload } : b)),
        };
      }
      return {
        ...prev,
        batches: [{ id: `batch-${Date.now()}`, ...payload }, ...prev.batches],
      };
    });
    showToast(editingId ? 'Đã cập nhật đợt đăng ký' : 'Đã tạo đợt đăng ký thực tập mới', 'success');
  };

  const toggleBatchStatus = (batchId) => {
    setState((prev) => ({
      ...prev,
      batches: prev.batches.map((b) => {
        if (b.id !== batchId) return b;
        return { ...b, status: b.status === 'open' ? 'closed' : 'open' };
      }),
    }));
    showToast('Đã cập nhật trạng thái mở/đóng đợt đăng ký', 'info');
  };

  const currentUser = state.currentRole ? ROLE_USERS[state.currentRole] : null;

  const value = {
    ...state,
    currentUser,
    toasts,
    showToast,
    dismissToast,
    loginAs,
    logout,
    resetDemoData,
    registerPosition,
    cancelRegistration,
    submitStudentTask,
    saveCompanyPosition,
    updatePositionStatus,
    updateStudentApproval,
    approveAllPendingForCompany,
    createCompanyTask,
    saveTaskFeedback,
    saveCompanyEvaluation,
    saveLecturerGrade,
    saveBatch,
    toggleBatchStatus,
  };

  return <AppStateContext.Provider value={value}>{children}</AppStateContext.Provider>;
}

export function useAppState() {
  const ctx = useContext(AppStateContext);
  if (!ctx) {
    throw new Error('useAppState phải được dùng bên trong AppStateProvider');
  }
  return ctx;
}
