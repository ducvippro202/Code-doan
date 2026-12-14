import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { accountApi, companyApi } from '../../api/gimsApi';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import {
  AwardIcon,
  BriefcaseIcon,
  DownloadIcon,
  UploadIcon,
  UserPlusIcon,
  UsersIcon,
} from '../../components/Icons';
import Modal from '../../components/Modal';
import Pagination from '../../components/Pagination';
import StatusBadge from '../../components/StatusBadge';
import { ROLES } from '../../constants/roles';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { slugifyUsername } from '../../utils/helpers';

const EMPTY_STUDENT_FORM = {
  fullName: '',
  username: '',
  password: '',
  studentCode: '',
  className: '',
  gpa: '',
  email: '',
  phone: '',
};

const EMPTY_COMPANY_FORM = {
  name: '',
  shortName: '',
  username: '',
  password: '123456',
  representative: '',
  contactEmail: '',
  phone: '',
  address: '',
  website: '',
  approved: true,
};

const EMPTY_LECTURER_FORM = {
  fullName: '',
  username: '',
  password: '123456',
  lecturerCode: '',
  degree: 'ThS.',
  department: 'Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi',
  email: '',
  phone: '',
};

const PAGE_SIZE = 10;

export default function QuanLyTaiKhoanPage() {
  const { currentUser } = useAuth();
  const { showToast } = useToast();

  const [accounts, setAccounts] = useState([]);
  const [accountPageData, setAccountPageData] = useState({
    content: [],
    page: 0,
    size: PAGE_SIZE,
    totalElements: 0,
    totalPages: 0,
  });
  const [companies, setCompanies] = useState([]);
  const [initialLoading, setInitialLoading] = useState(true);
  const [tableLoading, setTableLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const [activeTab, setActiveTab] = useState(ROLES.SINHVIEN);
  const [search, setSearch] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [page, setPage] = useState(0);
  const [busyKey, setBusyKey] = useState(null);

  // Modal Sinh viên (Tạo / Sửa)
  const [studentModalOpen, setStudentModalOpen] = useState(false);
  const [editingStudentUserId, setEditingStudentUserId] = useState(null);
  const [studentForm, setStudentForm] = useState(EMPTY_STUDENT_FORM);
  const [studentUsernameTouched, setStudentUsernameTouched] = useState(false);
  const [studentEmailTouched, setStudentEmailTouched] = useState(false);
  const [studentPasswordTouched, setStudentPasswordTouched] = useState(false);
  const [studentFormError, setStudentFormError] = useState('');
  const [savingStudent, setSavingStudent] = useState(false);

  // Modal Nhập sinh viên hàng loạt từ Excel / CSV
  const [importModalOpen, setImportModalOpen] = useState(false);
  const [importFile, setImportFile] = useState(null);
  const [importFileKey, setImportFileKey] = useState(0);
  const [importPreviewing, setImportPreviewing] = useState(false);
  const [importSubmitting, setImportSubmitting] = useState(false);
  const [downloadingTemplate, setDownloadingTemplate] = useState(false);
  const [exportingResult, setExportingResult] = useState(false);
  const [importError, setImportError] = useState('');
  const [importResult, setImportResult] = useState(null);
  const [importRowFilter, setImportRowFilter] = useState('ALL');

  // Modal Doanh nghiệp liên kết (Tạo / Sửa)
  const [companyModalOpen, setCompanyModalOpen] = useState(false);
  const [editingCompany, setEditingCompany] = useState(null);
  const [companyForm, setCompanyForm] = useState(EMPTY_COMPANY_FORM);
  const [companyUsernameTouched, setCompanyUsernameTouched] = useState(false);
  const [companyFormError, setCompanyFormError] = useState('');
  const [savingCompany, setSavingCompany] = useState(false);

  // Modal Giảng viên (Tạo / Sửa)
  const [lecturerModalOpen, setLecturerModalOpen] = useState(false);
  const [editingLecturerUserId, setEditingLecturerUserId] = useState(null);
  const [lecturerForm, setLecturerForm] = useState(EMPTY_LECTURER_FORM);
  const [lecturerUsernameTouched, setLecturerUsernameTouched] = useState(false);
  const [lecturerFormError, setLecturerFormError] = useState('');
  const [savingLecturer, setSavingLecturer] = useState(false);

  // Xác nhận khóa / đặt lại mật khẩu / duyệt doanh nghiệp / từ chối yêu cầu giảng viên
  const [confirmToggleTarget, setConfirmToggleTarget] = useState(null);
  const [confirmResetTarget, setConfirmResetTarget] = useState(null);
  const [confirmCompanyApprove, setConfirmCompanyApprove] = useState(null);
  const [confirmRejectLecturer, setConfirmRejectLecturer] = useState(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(search.trim());
    }, 250);
    return () => clearTimeout(timer);
  }, [search]);

  const loadReferenceData = useCallback(async () => {
    const [accList, compList] = await Promise.all([
      accountApi.getAll(),
      companyApi.getAll(),
    ]);
    setAccounts(Array.isArray(accList) ? accList : []);
    setCompanies(Array.isArray(compList) ? compList : []);
  }, []);

  const loadAccountPage = useCallback(async () => {
    if (activeTab === ROLES.DOANHNGHIEP) {
      setInitialLoading(false);
      return;
    }
    setTableLoading(true);
    setErrorMsg('');
    try {
      const params = {
        role: activeTab,
        page,
        size: PAGE_SIZE,
      };
      if (debouncedSearch) params.keyword = debouncedSearch;
      const paged = await accountApi.getPaged(params);
      setAccountPageData({
        content: Array.isArray(paged?.content) ? paged.content : [],
        page: paged?.page ?? page,
        size: paged?.size ?? PAGE_SIZE,
        totalElements: paged?.totalElements ?? 0,
        totalPages: paged?.totalPages ?? 0,
      });
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setTableLoading(false);
      setInitialLoading(false);
    }
  }, [activeTab, page, debouncedSearch]);

  const loadData = useCallback(async () => {
    setErrorMsg('');
    try {
      await Promise.all([loadReferenceData(), loadAccountPage()]);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
      setInitialLoading(false);
    }
  }, [loadReferenceData, loadAccountPage]);

  useEffect(() => {
    loadReferenceData().catch((error) => {
      setErrorMsg(getApiErrorMessage(error));
      setInitialLoading(false);
    });
  }, [loadReferenceData]);

  useEffect(() => {
    loadAccountPage();
  }, [loadAccountPage]);

  const counts = useMemo(() => {
    const students = accounts.filter((a) => a.role === ROLES.SINHVIEN);
    const lecturers = accounts.filter((a) => a.role === ROLES.GIANGVIEN);
    const pendingLecturers = lecturers.filter((a) => a.lecturerApproved === false).length;
    const locked = accounts.filter((a) => !a.active && a.lecturerApproved !== false).length;
    const approvedCompanies = companies.filter((c) => c.approved).length;
    return {
      students: students.length,
      companies: companies.length,
      approvedCompanies,
      lecturers: lecturers.length,
      pendingLecturers,
      locked,
    };
  }, [accounts, companies]);

  const visibleStudents = activeTab === ROLES.SINHVIEN ? accountPageData.content : [];

  const visibleCompanies = useMemo(() => {
    const q = search.trim().toLowerCase();
    return companies.filter((c) => {
      if (!q) return true;
      return (
        (c.name || '').toLowerCase().includes(q) ||
        (c.shortName || '').toLowerCase().includes(q) ||
        (c.username || '').toLowerCase().includes(q) ||
        (c.representative || '').toLowerCase().includes(q) ||
        (c.contactEmail || '').toLowerCase().includes(q)
      );
    });
  }, [companies, search]);

  const visibleLecturers = activeTab === ROLES.GIANGVIEN ? accountPageData.content : [];

  // ========== Open Modals ==========
  const openCreateStudent = () => {
    setEditingStudentUserId(null);
    setStudentForm({ ...EMPTY_STUDENT_FORM });
    setStudentUsernameTouched(false);
    setStudentEmailTouched(false);
    setStudentPasswordTouched(false);
    setStudentFormError('');
    setStudentModalOpen(true);
  };

  const openEditStudent = (acc) => {
    setEditingStudentUserId(acc.userId);
    setStudentForm({
      fullName: acc.fullName || '',
      username: acc.username || '',
      password: '',
      studentCode: acc.studentCode || '',
      className: acc.className || '',
      gpa: acc.gpa !== null && acc.gpa !== undefined ? String(acc.gpa) : '',
      email: acc.email || '',
      phone: acc.phone || '',
    });
    setStudentUsernameTouched(true);
    setStudentEmailTouched(true);
    setStudentPasswordTouched(true);
    setStudentFormError('');
    setStudentModalOpen(true);
  };

  const openImportModal = () => {
    setImportFile(null);
    setImportFileKey((prev) => prev + 1);
    setImportError('');
    setImportResult(null);
    setImportRowFilter('ALL');
    setImportModalOpen(true);
  };

  const handleDownloadTemplate = async () => {
    setDownloadingTemplate(true);
    try {
      await accountApi.downloadStudentImportTemplate();
      showToast('Đã tải tệp Excel mẫu danh sách sinh viên', 'info');
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể tải tệp Excel mẫu'), 'error');
    } finally {
      setDownloadingTemplate(false);
    }
  };

  const handleSelectImportFile = (event) => {
    const file = event.target.files?.[0] || null;
    setImportFile(file);
    setImportError('');
    setImportResult(null);
    setImportRowFilter('ALL');
  };

  const handlePreviewImport = async () => {
    if (!importFile) {
      setImportError('Vui lòng chọn tệp Excel (.xlsx) hoặc .csv trước khi kiểm tra.');
      return;
    }
    setImportPreviewing(true);
    setImportError('');
    try {
      const preview = await accountApi.previewStudentImport(importFile);
      setImportResult(preview);
      setImportRowFilter('ALL');
    } catch (error) {
      setImportResult(null);
      setImportError(getApiErrorMessage(error, 'Không thể đọc tệp danh sách sinh viên'));
    } finally {
      setImportPreviewing(false);
    }
  };

  const handleConfirmBulkImport = async () => {
    if (!importFile) {
      setImportError('Vui lòng chọn tệp trước khi tạo tài khoản.');
      return;
    }
    setImportSubmitting(true);
    setImportError('');
    try {
      const res = await accountApi.importStudents(importFile);
      setImportResult(res);
      setImportRowFilter('ALL');
      setActiveTab(ROLES.SINHVIEN);
      setPage(0);
      await loadData();
      showToast(
        `Đã tạo thành công ${res?.createdCount ?? 0}/${res?.totalRows ?? 0} tài khoản sinh viên`,
        res?.createdCount > 0 ? 'success' : 'warning'
      );
    } catch (error) {
      setImportError(getApiErrorMessage(error, 'Không thể nhập danh sách sinh viên'));
    } finally {
      setImportSubmitting(false);
    }
  };

  const handleExportImportResult = async () => {
    const createdRows = (importResult?.rows || []).filter((r) => r.status === 'CREATED');
    if (createdRows.length === 0) return;
    setExportingResult(true);
    try {
      await accountApi.exportStudentImportResult(createdRows);
      showToast(`Đã xuất Excel bàn giao ${createdRows.length} tài khoản sinh viên`, 'success');
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể xuất tệp Excel kết quả'), 'error');
    } finally {
      setExportingResult(false);
    }
  };

  const openCreateCompany = () => {
    setEditingCompany(null);
    setCompanyForm(EMPTY_COMPANY_FORM);
    setCompanyUsernameTouched(false);
    setCompanyFormError('');
    setCompanyModalOpen(true);
  };

  const openEditCompany = (comp) => {
    setEditingCompany(comp);
    setCompanyForm({
      name: comp.name || '',
      shortName: comp.shortName || '',
      username: comp.username || '',
      password: '',
      representative: comp.representative || '',
      contactEmail: comp.contactEmail || '',
      phone: comp.phone || '',
      address: comp.address || '',
      website: comp.website || '',
      approved: Boolean(comp.approved),
    });
    setCompanyUsernameTouched(Boolean(comp.username));
    setCompanyFormError('');
    setCompanyModalOpen(true);
  };

  const openCreateLecturer = () => {
    setEditingLecturerUserId(null);
    setLecturerForm(EMPTY_LECTURER_FORM);
    setLecturerUsernameTouched(false);
    setLecturerFormError('');
    setLecturerModalOpen(true);
  };

  const openEditLecturer = (acc) => {
    setEditingLecturerUserId(acc.userId);
    setLecturerForm({
      fullName: acc.fullName || '',
      username: acc.username || '',
      password: '',
      lecturerCode: acc.lecturerCode || '',
      degree: acc.degree || '',
      department: acc.department || '',
      email: acc.email || '',
      phone: acc.phone || '',
    });
    setLecturerUsernameTouched(true);
    setLecturerFormError('');
    setLecturerModalOpen(true);
  };

  // ========== Submit Handlers ==========
  const handleSaveStudent = async (event) => {
    event.preventDefault();
    setStudentFormError('');

    const fullName = studentForm.fullName.trim();
    const username = studentForm.username.trim().toLowerCase();
    const studentCode = studentForm.studentCode.trim();
    const password = studentForm.password;

    if (!fullName || !studentCode || (!editingStudentUserId && !username)) {
      setStudentFormError('Vui lòng nhập đầy đủ Họ tên, Mã sinh viên và Tên đăng nhập.');
      return;
    }
    if (!editingStudentUserId && !/^[a-zA-Z0-9._@-]{3,64}$/.test(username)) {
      setStudentFormError('Tên đăng nhập gồm 3–64 ký tự (email @e.tlu.edu.vn hoặc chữ không dấu, số).');
      return;
    }
    if (!editingStudentUserId && password && password.length < 6) {
      setStudentFormError('Mật khẩu phải có ít nhất 6 ký tự (hoặc để trống để dùng chính MSSV).');
      return;
    }

    let gpaNum = null;
    if (String(studentForm.gpa).trim() !== '') {
      gpaNum = Number(studentForm.gpa);
      if (Number.isNaN(gpaNum) || gpaNum < 0 || gpaNum > 4) {
        setStudentFormError('Điểm GPA phải nằm trong khoảng từ 0.00 đến 4.00.');
        return;
      }
    }

    setSavingStudent(true);
    try {
      if (editingStudentUserId) {
        await accountApi.updateStudent(editingStudentUserId, {
          fullName,
          studentCode,
          className: studentForm.className.trim(),
          gpa: gpaNum,
          email: studentForm.email.trim(),
          phone: studentForm.phone.trim(),
        });
        showToast(`Đã cập nhật thông tin sinh viên "${fullName}"`, 'success');
      } else {
        const finalPass = password || (studentCode.length >= 6 ? studentCode : 'sinhvien123');
        const created = await accountApi.createStudent({
          fullName,
          username,
          password: finalPass,
          studentCode,
          className: studentForm.className.trim(),
          gpa: gpaNum,
          email: studentForm.email.trim() || (username.includes('@') ? username : ''),
          phone: studentForm.phone.trim(),
        });
        showToast(
          `Đã cấp tài khoản Sinh viên "${created.username}" (mật khẩu: ${finalPass})`,
          'success'
        );
      }
      setStudentModalOpen(false);
      setActiveTab(ROLES.SINHVIEN);
      await loadData();
    } catch (error) {
      setStudentFormError(getApiErrorMessage(error, 'Không thể lưu tài khoản sinh viên'));
    } finally {
      setSavingStudent(false);
    }
  };

  const handleSaveCompany = async (event) => {
    event.preventDefault();
    setCompanyFormError('');

    const name = companyForm.name.trim();
    const shortName = companyForm.shortName.trim();
    const username = companyForm.username.trim().toLowerCase();
    const password = companyForm.password;

    if (!name || !shortName) {
      setCompanyFormError('Vui lòng nhập đầy đủ Tên đầy đủ và Tên viết tắt của doanh nghiệp.');
      return;
    }
    const isAttachingNewAccount = !editingCompany || !editingCompany.userId;
    if (isAttachingNewAccount && username && !/^[a-zA-Z0-9._-]{3,64}$/.test(username)) {
      setCompanyFormError('Tên đăng nhập gồm 3–64 ký tự chữ không dấu, số, dấu chấm hoặc gạch dưới.');
      return;
    }
    if (isAttachingNewAccount && username && password && password.length < 6) {
      setCompanyFormError('Mật khẩu phải có ít nhất 6 ký tự (hoặc để trống để dùng mặc định 123456).');
      return;
    }

    const payload = {
      name,
      shortName,
      representative: companyForm.representative.trim(),
      contactEmail: companyForm.contactEmail.trim(),
      phone: companyForm.phone.trim(),
      address: companyForm.address.trim(),
      website: companyForm.website.trim(),
      approved: companyForm.approved,
      username: isAttachingNewAccount ? username : '',
      password: isAttachingNewAccount && username ? password || '123456' : '',
    };

    setSavingCompany(true);
    try {
      if (editingCompany) {
        await companyApi.update(editingCompany.id, payload);
        showToast(`Đã cập nhật thông tin doanh nghiệp "${shortName}"`, 'success');
      } else {
        const created = await companyApi.create(payload);
        showToast(
          created.username
            ? `Đã thêm doanh nghiệp "${created.shortName}" kèm tài khoản "${created.username}"`
            : `Đã thêm doanh nghiệp liên kết "${created.shortName}"`,
          'success'
        );
      }
      setCompanyModalOpen(false);
      setActiveTab(ROLES.DOANHNGHIEP);
      await loadData();
    } catch (error) {
      setCompanyFormError(getApiErrorMessage(error, 'Không thể lưu thông tin doanh nghiệp'));
    } finally {
      setSavingCompany(false);
    }
  };

  const handleSaveLecturer = async (event) => {
    event.preventDefault();
    setLecturerFormError('');

    const fullName = lecturerForm.fullName.trim();
    const lecturerCode = lecturerForm.lecturerCode.trim().toUpperCase();
    const username = lecturerForm.username.trim();
    const password = lecturerForm.password;

    if (!fullName || !lecturerCode || (!editingLecturerUserId && !username)) {
      setLecturerFormError('Vui lòng nhập đầy đủ Họ tên, Mã giảng viên và Tên đăng nhập.');
      return;
    }
    if (!editingLecturerUserId && !/^[a-zA-Z0-9._@-]{3,64}$/.test(username)) {
      setLecturerFormError('Tên đăng nhập gồm 3–64 ký tự (email @tlu.edu.vn hoặc mã giảng viên không dấu).');
      return;
    }
    if (!editingLecturerUserId && password && password.length < 6) {
      setLecturerFormError('Mật khẩu phải có ít nhất 6 ký tự (hoặc để trống để dùng mặc định 123456).');
      return;
    }

    setSavingLecturer(true);
    try {
      if (editingLecturerUserId) {
        await accountApi.updateLecturer(editingLecturerUserId, {
          fullName,
          lecturerCode,
          degree: lecturerForm.degree.trim(),
          department: lecturerForm.department.trim(),
          email: lecturerForm.email.trim(),
          phone: lecturerForm.phone.trim(),
        });
        showToast(`Đã cập nhật thông tin giảng viên "${fullName}"`, 'success');
      } else {
        const created = await accountApi.createLecturer({
          fullName,
          username,
          password: password || '123456',
          lecturerCode,
          degree: lecturerForm.degree.trim(),
          department: lecturerForm.department.trim(),
          email: lecturerForm.email.trim(),
          phone: lecturerForm.phone.trim(),
        });
        showToast(
          `Đã tạo tài khoản Giảng viên "${created.username}" (mật khẩu: ${password || '123456'})`,
          'success'
        );
      }
      setLecturerModalOpen(false);
      setActiveTab(ROLES.GIANGVIEN);
      await loadData();
    } catch (error) {
      setLecturerFormError(getApiErrorMessage(error, 'Không thể lưu tài khoản giảng viên'));
    } finally {
      setSavingLecturer(false);
    }
  };

  // ========== Action Confirmations ==========
  const handleConfirmToggleActive = async () => {
    if (!confirmToggleTarget) return;
    setBusyKey(`u-${confirmToggleTarget.userId}`);
    try {
      const updated = await accountApi.toggleActive(confirmToggleTarget.userId);
      showToast(
        updated.active
          ? `Đã mở khóa tài khoản "${updated.username}"`
          : `Đã khóa tài khoản "${updated.username}"`,
        updated.active ? 'success' : 'warning'
      );
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể cập nhật trạng thái tài khoản'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  const handleConfirmResetPassword = async () => {
    if (!confirmResetTarget) return;
    setBusyKey(`u-${confirmResetTarget.userId}`);
    try {
      const res = await accountApi.resetPassword(confirmResetTarget.userId);
      showToast(
        `Đã đặt lại mật khẩu tài khoản "${confirmResetTarget.username}" về "${res?.defaultPassword}"`,
        'info'
      );
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể đặt lại mật khẩu'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  const handleConfirmToggleCompanyApproved = async () => {
    if (!confirmCompanyApprove) return;
    setBusyKey(`c-${confirmCompanyApprove.id}`);
    try {
      const updated = await companyApi.toggleApproved(confirmCompanyApprove.id);
      showToast(
        updated.approved
          ? `Đã duyệt hợp tác doanh nghiệp "${updated.shortName}"`
          : `Đã tạm ngưng hợp tác doanh nghiệp "${updated.shortName}"`,
        updated.approved ? 'success' : 'warning'
      );
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể cập nhật trạng thái liên kết'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  const handleApproveLecturer = async (acc) => {
    setBusyKey(`gv-${acc.userId}`);
    try {
      const approved = await accountApi.approveLecturer(acc.userId);
      showToast(
        `Đã phê duyệt tài khoản Giảng viên "${approved.fullName}" (${approved.username})`,
        'success'
      );
      window.dispatchEvent(new Event('gims:refresh-badges'));
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể phê duyệt tài khoản giảng viên'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  const handleConfirmRejectLecturer = async () => {
    if (!confirmRejectLecturer) return;
    setBusyKey(`gv-${confirmRejectLecturer.userId}`);
    try {
      await accountApi.rejectLecturer(confirmRejectLecturer.userId);
      showToast(
        `Đã từ chối và xóa yêu cầu đăng ký của "${confirmRejectLecturer.fullName}"`,
        'warning'
      );
      window.dispatchEvent(new Event('gims:refresh-badges'));
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể từ chối yêu cầu đăng ký'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  if (initialLoading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách tài khoản và doanh nghiệp liên kết...
      </div>
    );
  }

  if (errorMsg) {
    return (
      <div className="eval-form-alert" role="alert">
        {errorMsg}{' '}
        <button type="button" className="btn btn-secondary btn-sm" onClick={loadData}>
          Thử lại
        </button>
      </div>
    );
  }

  const currentCount =
    activeTab === ROLES.DOANHNGHIEP
      ? visibleCompanies.length
      : accountPageData.totalElements;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Quản lý tài khoản &amp; Doanh nghiệp</h1>
          <p className="page-subtitle">
            Thêm, chỉnh sửa, khóa tài khoản Sinh viên, Giảng viên và duyệt Doanh nghiệp liên kết
          </p>
        </div>
        <div className="page-header-actions">
          <button type="button" className="btn btn-secondary" onClick={openCreateLecturer}>
            + Thêm Giảng viên
          </button>
          <button type="button" className="btn btn-secondary" onClick={openCreateCompany}>
            + Thêm Doanh nghiệp
          </button>
          <button type="button" className="btn btn-secondary" onClick={openImportModal}>
            <UploadIcon size={15} />
            <span>Nhập SV từ Excel</span>
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreateStudent}>
            + Tạo SV mới
          </button>
        </div>
      </div>

      {/* 4 thẻ tổng quan */}
      <div className="metrics-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))' }}>
        <div className="metric-card">
          <div className="metric-label">Tài khoản Sinh viên</div>
          <div className="metric-value text-primary">{counts.students}</div>
          <div className="metric-sub">MK mặc định: MSSV</div>
        </div>
        <div className="metric-card">
          <div className="metric-label">Doanh nghiệp liên kết</div>
          <div className="metric-value text-success">{counts.companies}</div>
          <div className="metric-sub">
            {counts.approvedCompanies}/{counts.companies} đang hợp tác
          </div>
        </div>
        <div className="metric-card">
          <div className="metric-label">Giảng viên / Khoa</div>
          <div className="metric-value text-primary">{counts.lecturers}</div>
          <div className="metric-sub">
            {counts.pendingLecturers > 0
              ? `${counts.pendingLecturers} yêu cầu chờ duyệt · MK mặc định: 123456`
              : 'MK mặc định: 123456'}
          </div>
        </div>
        <div className="metric-card">
          <div className="metric-label">Tài khoản đang khóa</div>
          <div className="metric-value text-warning">{counts.locked}</div>
          <div className="metric-sub">
            {counts.locked > 0 ? 'Bị chặn đăng nhập' : 'Tất cả đang hoạt động'}
          </div>
        </div>
      </div>

      {/* Banner nhắc nếu có Giảng viên tự đăng ký đang chờ Khoa phê duyệt */}
      {counts.pendingLecturers > 0 && (
        <div className="pending-approval-banner" role="status">
          <span>
            Có <strong>{counts.pendingLecturers} yêu cầu đăng ký tài khoản Giảng viên</strong> mới
            đang chờ Khoa phê duyệt.
          </span>
          {activeTab !== ROLES.GIANGVIEN && (
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => {
                setActiveTab(ROLES.GIANGVIEN);
                setPage(0);
              }}
            >
              Xem danh sách chờ duyệt
            </button>
          )}
        </div>
      )}

      {/* 3 Tabs */}
      <div className="page-tabs" role="tablist" aria-label="Phân loại quản trị">
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === ROLES.SINHVIEN}
          className={`page-tab ${activeTab === ROLES.SINHVIEN ? 'active' : ''}`}
          onClick={() => {
            setActiveTab(ROLES.SINHVIEN);
            setPage(0);
          }}
        >
          <UsersIcon size={15} />
          <span>Sinh viên</span>
          <span className="page-tab-count">{counts.students}</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === ROLES.DOANHNGHIEP}
          className={`page-tab ${activeTab === ROLES.DOANHNGHIEP ? 'active' : ''}`}
          onClick={() => {
            setActiveTab(ROLES.DOANHNGHIEP);
            setPage(0);
          }}
        >
          <BriefcaseIcon size={15} />
          <span>Doanh nghiệp liên kết</span>
          <span className="page-tab-count">{counts.companies}</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === ROLES.GIANGVIEN}
          className={`page-tab ${activeTab === ROLES.GIANGVIEN ? 'active' : ''}`}
          onClick={() => {
            setActiveTab(ROLES.GIANGVIEN);
            setPage(0);
          }}
        >
          <AwardIcon size={15} />
          <span>Giảng viên / Khoa</span>
          <span className="page-tab-count">{counts.lecturers}</span>
        </button>
      </div>

      {/* Thanh tìm kiếm */}
      <div className="filter-bar">
        <div className="search-controls" style={{ flex: 1 }}>
          <div className="search-input-wrap">
            <input
              type="search"
              className="form-input"
              placeholder={
                activeTab === ROLES.SINHVIEN
                  ? 'Tìm theo họ tên, MSSV, lớp hoặc tên đăng nhập...'
                  : activeTab === ROLES.DOANHNGHIEP
                  ? 'Tìm theo tên doanh nghiệp, người đại diện hoặc tên đăng nhập...'
                  : 'Tìm theo họ tên, mã giảng viên, bộ môn hoặc tên đăng nhập...'
              }
              aria-label="Tìm kiếm tài khoản hoặc doanh nghiệp"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>
        </div>
        <span className="text-muted">{currentCount} bản ghi</span>
      </div>

      {/* TAB 1: SINH VIÊN */}
      {activeTab === ROLES.SINHVIEN &&
        (visibleStudents.length === 0 ? (
          <EmptyState
            icon={<UserPlusIcon size={22} />}
            title="Không tìm thấy tài khoản sinh viên nào"
            description="Nhập nhanh hàng loạt từ danh sách Excel của Khoa hoặc tạo lẻ từng sinh viên."
            action={
              <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', justifyContent: 'center' }}>
                <button type="button" className="btn btn-secondary" onClick={openImportModal}>
                  <UploadIcon size={15} />
                  <span>Nhập SV từ Excel</span>
                </button>
                <button type="button" className="btn btn-primary" onClick={openCreateStudent}>
                  + Tạo tài khoản Sinh viên
                </button>
              </div>
            }
          />
        ) : (
          <div className={`table-loading-wrap ${tableLoading ? 'is-loading' : ''}`}>
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th scope="col">Sinh viên</th>
                  <th scope="col">Tên đăng nhập</th>
                  <th scope="col">Lớp</th>
                  <th scope="col">Liên hệ</th>
                  <th scope="col" className="text-center">
                    Trạng thái
                  </th>
                  <th scope="col">Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {visibleStudents.map((acc) => (
                  <tr key={acc.userId}>
                    <td>
                      <div className="font-semibold text-primary">{acc.fullName}</div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {acc.studentCode || '—'}
                        {acc.gpa !== null && acc.gpa !== undefined ? ` · GPA ${acc.gpa}` : ''}
                      </div>
                    </td>
                    <td>
                      <code>{acc.username}</code>
                    </td>
                    <td>
                      <div className="font-semibold text-primary">
                        {acc.className || 'Chưa cập nhật lớp'}
                      </div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {acc.majorName || 'Công nghệ thông tin'}
                      </div>
                    </td>
                    <td>
                      <div>{acc.email || '—'}</div>
                      {acc.phone && (
                        <div className="text-muted" style={{ fontSize: '12px' }}>
                          {acc.phone}
                        </div>
                      )}
                    </td>
                    <td className="text-center">
                      <StatusBadge
                        label={acc.active ? 'Hoạt động' : 'Đã khóa'}
                        tone={acc.active ? 'success' : 'error'}
                      />
                    </td>
                    <td>
                      <div className="position-actions">
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEditStudent(acc)}
                        >
                          Sửa
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          disabled={busyKey === `u-${acc.userId}`}
                          onClick={() => setConfirmResetTarget(acc)}
                        >
                          Đặt lại MK
                        </button>
                        <button
                          type="button"
                          className={`btn btn-sm ${
                            acc.active ? 'btn-danger-outline' : 'btn-success'
                          }`}
                          disabled={busyKey === `u-${acc.userId}`}
                          onClick={() => setConfirmToggleTarget(acc)}
                        >
                          {acc.active ? 'Khóa' : 'Mở khóa'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination
            page={accountPageData.page}
            size={accountPageData.size}
            totalElements={accountPageData.totalElements}
            totalPages={accountPageData.totalPages}
            onPageChange={setPage}
            itemLabel="tài khoản sinh viên"
            loading={tableLoading}
          />
          </div>
        ))}

      {/* TAB 2: DOANH NGHIỆP LIÊN KẾT */}
      {activeTab === ROLES.DOANHNGHIEP &&
        (visibleCompanies.length === 0 ? (
          <EmptyState
            icon={<BriefcaseIcon size={22} />}
            title="Không tìm thấy doanh nghiệp liên kết nào"
            description="Thêm doanh nghiệp đối tác để tham gia tuyển dụng thực tập sinh."
            action={
              <button type="button" className="btn btn-primary" onClick={openCreateCompany}>
                + Thêm Doanh nghiệp
              </button>
            }
          />
        ) : (
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th scope="col">Doanh nghiệp</th>
                  <th scope="col">Tài khoản ĐN</th>
                  <th scope="col">Người đại diện &amp; Liên hệ</th>
                  <th scope="col" className="text-center">
                    Hợp tác
                  </th>
                  <th scope="col">Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {visibleCompanies.map((comp) => (
                  <tr key={comp.id}>
                    <td>
                      <div className="font-semibold text-primary">{comp.name}</div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {comp.shortName}
                        {comp.address ? ` · ${comp.address}` : ''}
                      </div>
                    </td>
                    <td>
                      {comp.username ? (
                        <div>
                          <code>{comp.username}</code>
                          <div style={{ marginTop: '4px' }}>
                            <StatusBadge
                              label={comp.active ? 'TK hoạt động' : 'TK đã khóa'}
                              tone={comp.active ? 'info' : 'error'}
                            />
                          </div>
                        </div>
                      ) : (
                        <span className="text-muted" style={{ fontSize: '12px' }}>
                          Chưa cấp tài khoản
                        </span>
                      )}
                    </td>
                    <td>
                      <div>{comp.representative || '—'}</div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {[comp.contactEmail, comp.phone].filter(Boolean).join(' · ') || '—'}
                      </div>
                    </td>
                    <td className="text-center">
                      <StatusBadge
                        label={comp.approved ? 'Đã duyệt' : 'Tạm ngưng'}
                        tone={comp.approved ? 'success' : 'warning'}
                      />
                    </td>
                    <td>
                      <div className="position-actions">
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEditCompany(comp)}
                        >
                          Sửa
                        </button>
                        <button
                          type="button"
                          className={`btn btn-sm ${
                            comp.approved ? 'btn-secondary' : 'btn-success'
                          }`}
                          disabled={busyKey === `c-${comp.id}`}
                          onClick={() => setConfirmCompanyApprove(comp)}
                        >
                          {comp.approved ? 'Tạm ngưng' : 'Duyệt HT'}
                        </button>
                        {comp.userId && (
                          <>
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              disabled={busyKey === `u-${comp.userId}`}
                              onClick={() =>
                                setConfirmResetTarget({
                                  userId: comp.userId,
                                  username: comp.username,
                                  role: ROLES.DOANHNGHIEP,
                                })
                              }
                            >
                              Đặt lại MK
                            </button>
                            <button
                              type="button"
                              className={`btn btn-sm ${
                                comp.active ? 'btn-danger-outline' : 'btn-success'
                              }`}
                              disabled={busyKey === `u-${comp.userId}`}
                              onClick={() =>
                                setConfirmToggleTarget({
                                  userId: comp.userId,
                                  username: comp.username,
                                  active: comp.active,
                                })
                              }
                            >
                              {comp.active ? 'Khóa TK' : 'Mở khóa'}
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ))}

      {/* TAB 3: GIẢNG VIÊN / KHOA */}
      {activeTab === ROLES.GIANGVIEN &&
        (visibleLecturers.length === 0 ? (
          <EmptyState
            icon={<AwardIcon size={22} />}
            title="Không tìm thấy tài khoản giảng viên nào"
            description="Thêm tài khoản giảng viên hướng dẫn hoặc quản trị Khoa mới."
            action={
              <button type="button" className="btn btn-primary" onClick={openCreateLecturer}>
                + Thêm Giảng viên
              </button>
            }
          />
        ) : (
          <div className={`table-loading-wrap ${tableLoading ? 'is-loading' : ''}`}>
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th scope="col">Giảng viên</th>
                  <th scope="col">Tên đăng nhập</th>
                  <th scope="col">Khoa / Bộ môn</th>
                  <th scope="col">Liên hệ</th>
                  <th scope="col" className="text-center">
                    Trạng thái
                  </th>
                  <th scope="col">Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {visibleLecturers.map((acc) => {
                  const isSelf = currentUser && Number(currentUser.id) === Number(acc.userId);
                  const isPendingApproval = acc.lecturerApproved === false;
                  return (
                    <tr key={acc.userId}>
                      <td>
                        <div className="font-semibold text-primary">
                          {acc.fullName}
                          {isSelf && (
                            <span className="text-muted" style={{ fontSize: '12px', fontWeight: 400 }}>
                              {' '}
                              (Bạn)
                            </span>
                          )}
                        </div>
                        <div className="text-muted" style={{ fontSize: '12px' }}>
                          {acc.lecturerCode || '—'}
                          {acc.degree ? ` · ${acc.degree}` : ''}
                        </div>
                      </td>
                      <td>
                        <code>{acc.username}</code>
                      </td>
                      <td>{acc.department || '—'}</td>
                      <td>
                        <div>{acc.email || '—'}</div>
                        {acc.phone && (
                          <div className="text-muted" style={{ fontSize: '12px' }}>
                            {acc.phone}
                          </div>
                        )}
                      </td>
                      <td className="text-center">
                        {isPendingApproval ? (
                          <StatusBadge label="Chờ duyệt" tone="warning" />
                        ) : (
                          <StatusBadge
                            label={acc.active ? 'Hoạt động' : 'Đã khóa'}
                            tone={acc.active ? 'success' : 'error'}
                          />
                        )}
                      </td>
                      <td>
                        <div className="position-actions">
                          {isPendingApproval ? (
                            <>
                              <button
                                type="button"
                                className="btn btn-success btn-sm"
                                disabled={busyKey === `gv-${acc.userId}`}
                                onClick={() => handleApproveLecturer(acc)}
                              >
                                Duyệt
                              </button>
                              <button
                                type="button"
                                className="btn btn-danger-outline btn-sm"
                                disabled={busyKey === `gv-${acc.userId}`}
                                onClick={() => setConfirmRejectLecturer(acc)}
                              >
                                Từ chối
                              </button>
                            </>
                          ) : (
                            <>
                              <button
                                type="button"
                                className="btn btn-secondary btn-sm"
                                onClick={() => openEditLecturer(acc)}
                              >
                                Sửa
                              </button>
                              <button
                                type="button"
                                className="btn btn-secondary btn-sm"
                                disabled={busyKey === `u-${acc.userId}`}
                                onClick={() => setConfirmResetTarget(acc)}
                              >
                                Đặt lại MK
                              </button>
                              <button
                                type="button"
                                className={`btn btn-sm ${
                                  acc.active ? 'btn-danger-outline' : 'btn-success'
                                }`}
                                disabled={isSelf || busyKey === `u-${acc.userId}`}
                                title={isSelf ? 'Không thể tự khóa tài khoản đang đăng nhập' : undefined}
                                onClick={() => setConfirmToggleTarget(acc)}
                              >
                                {acc.active ? 'Khóa' : 'Mở khóa'}
                              </button>
                            </>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <Pagination
            page={accountPageData.page}
            size={accountPageData.size}
            totalElements={accountPageData.totalElements}
            totalPages={accountPageData.totalPages}
            onPageChange={setPage}
            itemLabel="tài khoản giảng viên"
            loading={tableLoading}
          />
          </div>
        ))}

      {/* Modal 1: Tạo / Sửa Sinh viên */}
      <Modal
        isOpen={studentModalOpen}
        onClose={() => setStudentModalOpen(false)}
        title={editingStudentUserId ? 'Chỉnh sửa thông tin Sinh viên' : 'Tạo tài khoản Sinh viên mới'}
        size="lg"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setStudentModalOpen(false)}
            >
              Hủy
            </button>
            <button
              type="submit"
              form="student-account-form"
              className="btn btn-primary"
              disabled={savingStudent}
            >
              {savingStudent
                ? 'Đang lưu...'
                : editingStudentUserId
                ? 'Lưu thay đổi'
                : 'Tạo tài khoản Sinh viên'}
            </button>
          </>
        }
      >
        <form
          id="student-account-form"
          onSubmit={handleSaveStudent}
          className="form-grid"
          noValidate
        >
          {studentFormError && (
            <div className="form-group full-width">
              <div className="eval-form-alert" role="alert" style={{ marginBottom: 0 }}>
                {studentFormError}
              </div>
            </div>
          )}

          <div className="form-group">
            <label className="form-label" htmlFor="sv-fullname">
              Họ và tên sinh viên <span className="form-required">*</span>
            </label>
            <input
              id="sv-fullname"
              className="form-input"
              placeholder="VD: Nguyễn Thị Thanh Huyền"
              value={studentForm.fullName}
              aria-required="true"
              required
              onChange={(e) => {
                setStudentForm((prev) => ({
                  ...prev,
                  fullName: e.target.value,
                }));
                if (studentFormError) setStudentFormError('');
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="sv-code">
              Mã số sinh viên <span className="form-required">*</span>
            </label>
            <input
              id="sv-code"
              className="form-input"
              placeholder="VD: 2251172379"
              value={studentForm.studentCode}
              aria-required="true"
              required
              onChange={(e) => {
                const code = e.target.value.trim();
                const autoEmail = code ? `${code.toLowerCase()}@e.tlu.edu.vn` : '';
                setStudentForm((prev) => ({
                  ...prev,
                  studentCode: e.target.value,
                  username:
                    editingStudentUserId || studentUsernameTouched ? prev.username : autoEmail,
                  email: editingStudentUserId || studentEmailTouched ? prev.email : autoEmail,
                  password:
                    editingStudentUserId || studentPasswordTouched ? prev.password : code,
                }));
                if (studentFormError) setStudentFormError('');
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="sv-username">
              Tên đăng nhập (Email SV){' '}
              {!editingStudentUserId && <span className="form-required">*</span>}
            </label>
            <input
              id="sv-username"
              className="form-input"
              placeholder="VD: 2251172379@e.tlu.edu.vn"
              value={studentForm.username}
              disabled={Boolean(editingStudentUserId)}
              onChange={(e) => {
                setStudentUsernameTouched(true);
                setStudentForm({ ...studentForm, username: e.target.value });
              }}
            />
          </div>

          {!editingStudentUserId && (
            <div className="form-group">
              <label className="form-label" htmlFor="sv-password">
                Mật khẩu khởi tạo
              </label>
              <input
                id="sv-password"
                type="text"
                className="form-input"
                placeholder="Mặc định: chính MSSV"
                value={studentForm.password}
                onChange={(e) => {
                  setStudentPasswordTouched(true);
                  setStudentForm({ ...studentForm, password: e.target.value });
                }}
              />
            </div>
          )}

          <div className="form-group">
            <label className="form-label" htmlFor="sv-class">
              Lớp quản lý
            </label>
            <input
              id="sv-class"
              className="form-input"
              placeholder="VD: 64CNTT1"
              value={studentForm.className}
              onChange={(e) => setStudentForm({ ...studentForm, className: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="sv-gpa">
              Điểm GPA (thang 4.0)
            </label>
            <input
              id="sv-gpa"
              type="number"
              step="0.01"
              min="0"
              max="4"
              className="form-input"
              placeholder="VD: 3.25"
              value={studentForm.gpa}
              onChange={(e) => setStudentForm({ ...studentForm, gpa: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="sv-phone">
              Số điện thoại
            </label>
            <input
              id="sv-phone"
              type="tel"
              className="form-input"
              placeholder="VD: 0981234567"
              value={studentForm.phone}
              onChange={(e) => setStudentForm({ ...studentForm, phone: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="sv-email">
              Email sinh viên
            </label>
            <input
              id="sv-email"
              type="email"
              className="form-input"
              placeholder="VD: 2251172379@e.tlu.edu.vn"
              value={studentForm.email}
              onChange={(e) => {
                setStudentEmailTouched(true);
                setStudentForm({ ...studentForm, email: e.target.value });
              }}
            />
          </div>
        </form>
      </Modal>

      {/* Modal 2: Thêm / Sửa Doanh nghiệp liên kết */}
      <Modal
        isOpen={companyModalOpen}
        onClose={() => setCompanyModalOpen(false)}
        title={
          editingCompany
            ? `Chỉnh sửa doanh nghiệp: ${editingCompany.shortName}`
            : 'Thêm Doanh nghiệp liên kết mới'
        }
        size="lg"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setCompanyModalOpen(false)}
            >
              Hủy
            </button>
            <button
              type="submit"
              form="company-upsert-form"
              className="btn btn-primary"
              disabled={savingCompany}
            >
              {savingCompany
                ? 'Đang lưu...'
                : editingCompany
                ? 'Lưu thay đổi'
                : 'Thêm Doanh nghiệp'}
            </button>
          </>
        }
      >
        <form
          id="company-upsert-form"
          onSubmit={handleSaveCompany}
          className="form-grid"
          noValidate
        >
          {companyFormError && (
            <div className="form-group full-width">
              <div className="eval-form-alert" role="alert" style={{ marginBottom: 0 }}>
                {companyFormError}
              </div>
            </div>
          )}

          <div className="form-group full-width">
            <label className="form-label" htmlFor="dn-name">
              Tên đầy đủ doanh nghiệp <span className="form-required">*</span>
            </label>
            <input
              id="dn-name"
              className="form-input"
              placeholder="VD: Công ty TNHH Phần mềm FPT"
              value={companyForm.name}
              aria-required="true"
              required
              onChange={(e) => setCompanyForm({ ...companyForm, name: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="dn-shortname">
              Tên viết tắt <span className="form-required">*</span>
            </label>
            <input
              id="dn-shortname"
              className="form-input"
              placeholder="VD: FPT Software"
              value={companyForm.shortName}
              aria-required="true"
              required
              onChange={(e) => {
                const value = e.target.value;
                setCompanyForm((prev) => ({
                  ...prev,
                  shortName: value,
                  username:
                    (editingCompany && editingCompany.userId) || companyUsernameTouched
                      ? prev.username
                      : slugifyUsername(value),
                }));
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="dn-rep">
              Người đại diện / Phụ trách thực tập
            </label>
            <input
              id="dn-rep"
              className="form-input"
              placeholder="VD: ThS. Nguyễn Hoàng Long"
              value={companyForm.representative}
              onChange={(e) => setCompanyForm({ ...companyForm, representative: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="dn-username">
              Tên đăng nhập (để trống nếu chưa cần cấp TK)
            </label>
            <input
              id="dn-username"
              className="form-input"
              placeholder="VD: tuvantlhanoi"
              value={companyForm.username}
              disabled={Boolean(editingCompany && editingCompany.userId)}
              onChange={(e) => {
                setCompanyUsernameTouched(true);
                setCompanyForm({ ...companyForm, username: e.target.value });
              }}
            />
          </div>

          {(!editingCompany || !editingCompany.userId) && (
            <div className="form-group">
              <label className="form-label" htmlFor="dn-password">
                Mật khẩu khởi tạo (nếu cấp TK)
              </label>
              <input
                id="dn-password"
                type="text"
                className="form-input"
                placeholder="Mặc định: 123456"
                value={companyForm.password}
                onChange={(e) => setCompanyForm({ ...companyForm, password: e.target.value })}
              />
            </div>
          )}

          <div className="form-group">
            <label className="form-label" htmlFor="dn-email">
              Email liên hệ
            </label>
            <input
              id="dn-email"
              type="email"
              className="form-input"
              placeholder="VD: hr@company.vn"
              value={companyForm.contactEmail}
              onChange={(e) => setCompanyForm({ ...companyForm, contactEmail: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="dn-phone">
              Số điện thoại
            </label>
            <input
              id="dn-phone"
              type="tel"
              className="form-input"
              placeholder="VD: 02438522201"
              value={companyForm.phone}
              onChange={(e) => setCompanyForm({ ...companyForm, phone: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="dn-website">
              Website doanh nghiệp
            </label>
            <input
              id="dn-website"
              className="form-input"
              placeholder="VD: https://vawr.org.vn"
              value={companyForm.website}
              onChange={(e) => setCompanyForm({ ...companyForm, website: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="dn-approved">
              Trạng thái hợp tác với Khoa
            </label>
            <select
              id="dn-approved"
              className="form-select"
              value={companyForm.approved ? 'true' : 'false'}
              onChange={(e) =>
                setCompanyForm({ ...companyForm, approved: e.target.value === 'true' })
              }
            >
              <option value="true">Đã duyệt hợp tác (được đăng tuyển)</option>
              <option value="false">Tạm ngưng hợp tác</option>
            </select>
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="dn-address">
              Địa chỉ trụ sở
            </label>
            <input
              id="dn-address"
              className="form-input"
              placeholder="VD: 171 Tây Sơn, Đống Đa, Hà Nội"
              value={companyForm.address}
              onChange={(e) => setCompanyForm({ ...companyForm, address: e.target.value })}
            />
          </div>
        </form>
      </Modal>

      {/* Modal 3: Tạo / Sửa Giảng viên */}
      <Modal
        isOpen={lecturerModalOpen}
        onClose={() => setLecturerModalOpen(false)}
        title={
          editingLecturerUserId
            ? 'Chỉnh sửa thông tin Giảng viên'
            : 'Tạo tài khoản Giảng viên / Khoa mới'
        }
        size="lg"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setLecturerModalOpen(false)}
            >
              Hủy
            </button>
            <button
              type="submit"
              form="lecturer-account-form"
              className="btn btn-primary"
              disabled={savingLecturer}
            >
              {savingLecturer
                ? 'Đang lưu...'
                : editingLecturerUserId
                ? 'Lưu thay đổi'
                : 'Tạo tài khoản Giảng viên'}
            </button>
          </>
        }
      >
        <form
          id="lecturer-account-form"
          onSubmit={handleSaveLecturer}
          className="form-grid"
          noValidate
        >
          {lecturerFormError && (
            <div className="form-group full-width">
              <div className="eval-form-alert" role="alert" style={{ marginBottom: 0 }}>
                {lecturerFormError}
              </div>
            </div>
          )}

          <div className="form-group">
            <label className="form-label" htmlFor="gv-fullname">
              Họ và tên giảng viên <span className="form-required">*</span>
            </label>
            <input
              id="gv-fullname"
              className="form-input"
              placeholder="VD: TS. Nguyễn Văn Dũng"
              value={lecturerForm.fullName}
              aria-required="true"
              required
              onChange={(e) => setLecturerForm({ ...lecturerForm, fullName: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="gv-code">
              Mã giảng viên <span className="form-required">*</span>
            </label>
            <input
              id="gv-code"
              className="form-input"
              placeholder="VD: GV209"
              value={lecturerForm.lecturerCode}
              aria-required="true"
              required
              onChange={(e) => {
                const code = e.target.value.toUpperCase();
                setLecturerForm((prev) => ({
                  ...prev,
                  lecturerCode: code,
                }));
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="gv-email">
              Email trường (@tlu.edu.vn)
            </label>
            <input
              id="gv-email"
              type="email"
              className="form-input"
              placeholder="VD: dungnv@tlu.edu.vn"
              value={lecturerForm.email}
              onChange={(e) => {
                const emailVal = e.target.value;
                setLecturerForm((prev) => ({
                  ...prev,
                  email: emailVal,
                  username:
                    editingLecturerUserId || lecturerUsernameTouched
                      ? prev.username
                      : emailVal.trim().toLowerCase(),
                }));
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="gv-username">
              Tên đăng nhập {!editingLecturerUserId && <span className="form-required">*</span>}
            </label>
            <input
              id="gv-username"
              className="form-input"
              placeholder="VD: dungnv@tlu.edu.vn"
              value={lecturerForm.username}
              disabled={Boolean(editingLecturerUserId)}
              onChange={(e) => {
                setLecturerUsernameTouched(true);
                setLecturerForm({ ...lecturerForm, username: e.target.value });
              }}
            />
          </div>

          {!editingLecturerUserId && (
            <div className="form-group">
              <label className="form-label" htmlFor="gv-password">
                Mật khẩu khởi tạo
              </label>
              <input
                id="gv-password"
                type="text"
                className="form-input"
                placeholder="Mặc định: 123456"
                value={lecturerForm.password}
                onChange={(e) => setLecturerForm({ ...lecturerForm, password: e.target.value })}
              />
            </div>
          )}

          <div className="form-group">
            <label className="form-label" htmlFor="gv-degree">
              Học vị / Học hàm
            </label>
            <input
              id="gv-degree"
              className="form-input"
              placeholder="VD: TS., ThS., PGS.TS."
              value={lecturerForm.degree}
              onChange={(e) => setLecturerForm({ ...lecturerForm, degree: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="gv-phone">
              Số điện thoại
            </label>
            <input
              id="gv-phone"
              type="tel"
              className="form-input"
              placeholder="VD: 0912345108"
              value={lecturerForm.phone}
              onChange={(e) => setLecturerForm({ ...lecturerForm, phone: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="gv-dept">
              Khoa / Bộ môn
            </label>
            <input
              id="gv-dept"
              className="form-input"
              placeholder="VD: Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi"
              value={lecturerForm.department}
              onChange={(e) => setLecturerForm({ ...lecturerForm, department: e.target.value })}
            />
          </div>
        </form>
      </Modal>

      {/* Dialogs xác nhận */}
      <ConfirmDialog
        isOpen={Boolean(confirmToggleTarget)}
        onClose={() => setConfirmToggleTarget(null)}
        onConfirm={handleConfirmToggleActive}
        title={
          confirmToggleTarget?.active
            ? `Khóa tài khoản "${confirmToggleTarget?.username}"?`
            : `Mở khóa tài khoản "${confirmToggleTarget?.username}"?`
        }
        description={
          confirmToggleTarget?.active
            ? 'Người dùng sẽ không thể đăng nhập cho đến khi Khoa mở khóa lại.'
            : 'Người dùng có thể đăng nhập lại hệ thống ngay lập tức.'
        }
        confirmLabel={confirmToggleTarget?.active ? 'Khóa tài khoản' : 'Mở khóa'}
        danger={confirmToggleTarget?.active}
      />

      <ConfirmDialog
        isOpen={Boolean(confirmResetTarget)}
        onClose={() => setConfirmResetTarget(null)}
        onConfirm={handleConfirmResetPassword}
        title={`Đặt lại mật khẩu "${confirmResetTarget?.username}"?`}
        description={
          confirmResetTarget?.role === ROLES.SINHVIEN
            ? `Mật khẩu sẽ được đặt lại về chính MSSV "${
                confirmResetTarget?.studentCode || 'sinhvien123'
              }" của sinh viên này.`
            : 'Mật khẩu sẽ được đặt lại về mặc định "123456".'
        }
        confirmLabel="Đặt lại mật khẩu"
      />

      <ConfirmDialog
        isOpen={Boolean(confirmCompanyApprove)}
        onClose={() => setConfirmCompanyApprove(null)}
        onConfirm={handleConfirmToggleCompanyApproved}
        title={
          confirmCompanyApprove?.approved
            ? `Tạm ngưng hợp tác với "${confirmCompanyApprove?.shortName}"?`
            : `Duyệt hợp tác với "${confirmCompanyApprove?.shortName}"?`
        }
        description={
          confirmCompanyApprove?.approved
            ? 'Doanh nghiệp sẽ tạm thời không thể đăng hoặc gửi duyệt vị trí tuyển dụng mới cho đến khi Khoa duyệt lại.'
            : 'Doanh nghiệp sẽ được phép đăng và gửi duyệt vị trí thực tập.'
        }
        confirmLabel={confirmCompanyApprove?.approved ? 'Tạm ngưng' : 'Duyệt hợp tác'}
        danger={confirmCompanyApprove?.approved}
      />

      <ConfirmDialog
        isOpen={Boolean(confirmRejectLecturer)}
        onClose={() => setConfirmRejectLecturer(null)}
        onConfirm={handleConfirmRejectLecturer}
        title={`Từ chối yêu cầu đăng ký "${confirmRejectLecturer?.fullName}"?`}
        description={`Yêu cầu đăng ký với email "${confirmRejectLecturer?.username}" sẽ bị xóa khỏi hệ thống. Người đăng ký sẽ không thể truy cập và email này có thể đăng ký lại nếu cần.`}
        confirmLabel="Từ chối và xóa"
        danger
      />

      {/* Modal 4: Nhập hàng loạt Sinh viên từ Excel / CSV */}
      <Modal
        isOpen={importModalOpen}
        onClose={() => {
          if (!importSubmitting) setImportModalOpen(false);
        }}
        title="Nhập danh sách sinh viên hàng loạt từ Excel / CSV"
        size="xl"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={importSubmitting}
              onClick={() => setImportModalOpen(false)}
            >
              Đóng
            </button>
            {importResult && !importResult.dryRun && importResult.createdCount > 0 && (
              <button
                type="button"
                className="btn btn-success"
                disabled={exportingResult}
                onClick={handleExportImportResult}
              >
                <DownloadIcon size={15} />
                <span>
                  {exportingResult
                    ? 'Đang xuất Excel...'
                    : `Tải Excel bàn giao (${importResult.createdCount} tài khoản)`}
                </span>
              </button>
            )}
            {importResult && importResult.dryRun && (
              <button
                type="button"
                className="btn btn-primary"
                disabled={importSubmitting || importResult.validCount === 0}
                onClick={handleConfirmBulkImport}
              >
                {importSubmitting
                  ? `Đang tạo ${importResult.validCount} tài khoản...`
                  : `Xác nhận tạo ${importResult.validCount} tài khoản hợp lệ`}
              </button>
            )}
          </>
        }
      >
        <div className="import-guide-box">
          <div className="import-guide-header">
            <h4 className="import-guide-title">Hướng dẫn chuẩn bị tệp danh sách sinh viên</h4>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              disabled={downloadingTemplate}
              onClick={handleDownloadTemplate}
            >
              <DownloadIcon size={14} />
              <span>{downloadingTemplate ? 'Đang tải mẫu...' : 'Tải file Excel mẫu (.xlsx)'}</span>
            </button>
          </div>
          <ul className="import-guide-list">
            <li>
              <strong>Định dạng hỗ trợ:</strong> Excel (<code>.xlsx</code>) hoặc <code>.csv</code>{' '}
              (tối đa 500 sinh viên/lần, dung lượng tối đa 5MB).
            </li>
            <li>
              <strong>Cột bắt buộc:</strong> <code>MSSV</code> (6–30 ký tự) và{' '}
              <code>Họ và tên</code> (hệ thống cũng tự ghép nếu tệp tách riêng 2 cột{' '}
              <code>Họ đệm</code> + <code>Tên</code>). Cột tùy chọn: <code>Lớp</code>,{' '}
              <code>GPA</code>, <code>Email</code>, <code>Số điện thoại</code>.
            </li>
            <li>
              <strong>Quy tắc tự động cấp tài khoản:</strong> Tên đăng nhập lấy theo cột Email (nếu
              để trống tự sinh <code>&lt;MSSV&gt;@e.tlu.edu.vn</code>); Mật khẩu khởi tạo là chính{' '}
              <strong>MSSV</strong> để sinh viên tự đổi sau khi đăng nhập.
            </li>
          </ul>
        </div>

        <div className="import-file-bar">
          <input
            key={importFileKey}
            id="student-import-file"
            type="file"
            accept=".xlsx,.csv"
            aria-label="Chọn tệp danh sách sinh viên Excel hoặc CSV"
            className="import-file-input"
            disabled={importPreviewing || importSubmitting}
            onChange={handleSelectImportFile}
          />
          <button
            type="button"
            className="btn btn-primary btn-sm"
            disabled={!importFile || importPreviewing || importSubmitting}
            onClick={handlePreviewImport}
          >
            {importPreviewing ? 'Đang kiểm tra tệp...' : 'Kiểm tra & Xem trước'}
          </button>
        </div>

        {importError && (
          <div className="eval-form-alert" role="alert" style={{ marginBottom: '12px' }}>
            {importError}
          </div>
        )}

        {importResult && (
          <div>
            {!importResult.dryRun && (
              <div className="login-success-alert" role="status">
                Hoàn tất nhập dữ liệu từ <strong>{importResult.fileName}</strong>: đã tạo thành công{' '}
                <strong>{importResult.createdCount}</strong> tài khoản sinh viên mới
                {importResult.duplicateCount + importResult.invalidCount > 0
                  ? ` (bỏ qua ${importResult.duplicateCount} dòng trùng và ${importResult.invalidCount} dòng lỗi).`
                  : '.'}{' '}
                Bạn có thể bấm nút <strong>Tải Excel bàn giao</strong> bên dưới để gửi tài khoản cho
                lớp trưởng / sinh viên.
              </div>
            )}

            <div className="import-summary-grid">
              <div className="import-summary-item">
                <div className="import-summary-label">Tổng số dòng đọc được</div>
                <div className="import-summary-value">{importResult.totalRows}</div>
              </div>
              <div className="import-summary-item">
                <div className="import-summary-label">
                  {importResult.dryRun ? 'Hợp lệ (sẵn sàng tạo)' : 'Đã tạo thành công'}
                </div>
                <div className="import-summary-value text-success">
                  {importResult.dryRun ? importResult.validCount : importResult.createdCount}
                </div>
              </div>
              <div className="import-summary-item">
                <div className="import-summary-label">Trùng (sẽ bỏ qua)</div>
                <div className="import-summary-value text-warning">
                  {importResult.duplicateCount}
                </div>
              </div>
              <div className="import-summary-item">
                <div className="import-summary-label">Lỗi dữ liệu</div>
                <div className="import-summary-value text-danger">
                  {importResult.invalidCount}
                </div>
              </div>
            </div>

            <div className="import-filter-pills" role="group" aria-label="Lọc dòng xem trước">
              <button
                type="button"
                className={`btn btn-sm ${
                  importRowFilter === 'ALL' ? 'btn-primary' : 'btn-secondary'
                }`}
                onClick={() => setImportRowFilter('ALL')}
              >
                Tất cả ({importResult.totalRows})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${
                  importRowFilter === 'OK' ? 'btn-primary' : 'btn-secondary'
                }`}
                onClick={() => setImportRowFilter('OK')}
              >
                {importResult.dryRun ? 'Hợp lệ' : 'Đã tạo'} (
                {importResult.dryRun ? importResult.validCount : importResult.createdCount})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${
                  importRowFilter === 'ISSUES' ? 'btn-primary' : 'btn-secondary'
                }`}
                onClick={() => setImportRowFilter('ISSUES')}
              >
                Trùng &amp; Lỗi ({importResult.duplicateCount + importResult.invalidCount})
              </button>
            </div>

            <div className="import-preview-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th scope="col" className="text-center">
                      Dòng
                    </th>
                    <th scope="col">MSSV</th>
                    <th scope="col">Họ và tên</th>
                    <th scope="col">Lớp</th>
                    <th scope="col">Tên đăng nhập (Email)</th>
                    <th scope="col">MK khởi tạo</th>
                    <th scope="col">Trạng thái</th>
                  </tr>
                </thead>
                <tbody>
                  {(importResult.rows || [])
                    .filter((r) => {
                      if (importRowFilter === 'OK') {
                        return r.status === 'VALID' || r.status === 'CREATED';
                      }
                      if (importRowFilter === 'ISSUES') {
                        return r.status === 'DUPLICATE' || r.status === 'INVALID';
                      }
                      return true;
                    })
                    .map((row) => (
                      <tr key={`${row.rowNumber}-${row.studentCode}-${row.username || ''}`}>
                        <td className="text-center">{row.rowNumber}</td>
                        <td>
                          <code>{row.studentCode || '—'}</code>
                        </td>
                        <td>
                          <div className="font-semibold text-primary">{row.fullName || '—'}</div>
                          {row.gpa !== null && row.gpa !== undefined && (
                            <div className="text-muted" style={{ fontSize: '11px' }}>
                              GPA {row.gpa}
                            </div>
                          )}
                        </td>
                        <td>{row.className || '—'}</td>
                        <td>
                          <code>{row.username || '—'}</code>
                        </td>
                        <td>
                          <code>{row.initialPassword || '—'}</code>
                        </td>
                        <td>
                          <StatusBadge
                            label={
                              row.status === 'CREATED'
                                ? 'Đã tạo'
                                : row.status === 'VALID'
                                ? 'Hợp lệ'
                                : row.status === 'DUPLICATE'
                                ? 'Trùng lặp'
                                : 'Lỗi'
                            }
                            tone={
                              row.status === 'CREATED' || row.status === 'VALID'
                                ? 'success'
                                : row.status === 'DUPLICATE'
                                ? 'warning'
                                : 'error'
                            }
                          />
                          {row.reason && (
                            <div className="text-muted" style={{ fontSize: '12px', marginTop: '4px' }}>
                              {row.reason}
                            </div>
                          )}
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
