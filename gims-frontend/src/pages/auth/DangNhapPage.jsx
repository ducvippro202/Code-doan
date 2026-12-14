import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { authApi } from '../../api/gimsApi';
import Modal from '../../components/Modal';
import { getRoleHomePath, ROLE_OPTIONS, ROLES } from '../../constants/roles';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

const EMPTY_REGISTER_FORM = {
  fullName: '',
  email: '',
  password: '',
  confirmPassword: '',
  degree: 'TS.',
  lecturerCode: '',
  phone: '',
  department: 'Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi',
};

const TLU_EMAIL_REGEX = /^[a-zA-Z0-9._%+-]+@tlu\.edu\.vn$/i;

export default function DangNhapPage() {
  const { currentUser, login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [selectedRole, setSelectedRole] = useState(ROLES.SINHVIEN);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [registerSuccessMsg, setRegisterSuccessMsg] = useState('');

  // Modal tự đăng ký tài khoản Giảng viên (chờ Khoa duyệt)
  const [registerOpen, setRegisterOpen] = useState(false);
  const [registerForm, setRegisterForm] = useState(EMPTY_REGISTER_FORM);
  const [registerError, setRegisterError] = useState('');
  const [registering, setRegistering] = useState(false);

  useEffect(() => {
    if (currentUser) {
      navigate(getRoleHomePath(currentUser.role), { replace: true });
    }
  }, [currentUser, navigate]);

  const handleSelectRole = (roleKey) => {
    setSelectedRole(roleKey);
    setErrorMsg('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const trimmedUser = username.trim();
    if (!trimmedUser || !password) {
      setErrorMsg('Vui lòng nhập đầy đủ tài khoản và mật khẩu.');
      return;
    }

    setSubmitting(true);
    setErrorMsg('');
    try {
      const profile = await login({
        username: trimmedUser,
        password,
        role: selectedRole,
      });
      showToast(`Chào mừng ${profile.fullName} đăng nhập hệ thống GIMS`, 'success');
      navigate(getRoleHomePath(profile.role), { replace: true });
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error, 'Đăng nhập thất bại, vui lòng kiểm tra lại'));
    } finally {
      setSubmitting(false);
    }
  };

  const openRegisterModal = () => {
    setRegisterForm(EMPTY_REGISTER_FORM);
    setRegisterError('');
    setRegisterOpen(true);
  };

  const handleRegisterLecturer = async (event) => {
    event.preventDefault();
    setRegisterError('');

    const fullName = registerForm.fullName.trim();
    const email = registerForm.email.trim().toLowerCase();
    const rawPassword = registerForm.password;
    const confirmPassword = registerForm.confirmPassword;
    const lecturerCode = registerForm.lecturerCode.trim().toUpperCase();

    if (!fullName || !email || !rawPassword) {
      setRegisterError('Vui lòng nhập đầy đủ Họ tên, Email trường (@tlu.edu.vn) và Mật khẩu.');
      return;
    }
    if (!TLU_EMAIL_REGEX.test(email)) {
      setRegisterError('Vui lòng sử dụng email trường Đại học Thủy Lợi có đuôi @tlu.edu.vn.');
      return;
    }
    if (rawPassword.length < 6) {
      setRegisterError('Mật khẩu phải có ít nhất 6 ký tự.');
      return;
    }
    if (rawPassword !== confirmPassword) {
      setRegisterError('Mật khẩu xác nhận không khớp. Vui lòng nhập lại.');
      return;
    }
    if (lecturerCode && !/^[a-zA-Z0-9._-]{2,30}$/.test(lecturerCode)) {
      setRegisterError('Mã giảng viên chỉ gồm chữ không dấu, số, dấu chấm hoặc gạch ngang (2–30 ký tự).');
      return;
    }

    setRegistering(true);
    try {
      const result = await authApi.registerLecturer({
        fullName,
        email,
        password: rawPassword,
        lecturerCode: lecturerCode || '',
        degree: registerForm.degree.trim(),
        department: registerForm.department.trim(),
        phone: registerForm.phone.trim(),
      });
      setRegisterOpen(false);
      setSelectedRole(ROLES.GIANGVIEN);
      setUsername(result?.username || email);
      setPassword('');
      setErrorMsg('');
      setRegisterSuccessMsg(
        `Đã gửi yêu cầu đăng ký tài khoản Giảng viên (${result?.username || email}). Vui lòng chờ Khoa phê duyệt trước khi đăng nhập.`
      );
      showToast('Đã gửi yêu cầu đăng ký Giảng viên thành công', 'success');
    } catch (error) {
      setRegisterError(getApiErrorMessage(error, 'Không thể gửi yêu cầu đăng ký giảng viên'));
    } finally {
      setRegistering(false);
    }
  };

  const usernamePlaceholder =
    selectedRole === ROLES.SINHVIEN
      ? 'Nhập email sinh viên (@e.tlu.edu.vn) hoặc tên đăng nhập'
      : selectedRole === ROLES.DOANHNGHIEP
      ? 'Nhập tài khoản doanh nghiệp'
      : 'Nhập email trường (@tlu.edu.vn) hoặc mã GV';

  return (
    <main className="login-page">
      <section className="login-intro" aria-label="Giới thiệu trường">
        <img className="login-logo" src="/logo.png" alt="Logo Đại học Thủy Lợi" />
        <h1 className="login-university-vi">TRƯỜNG ĐẠI HỌC THỦY LỢI</h1>
        <p className="login-university-en">THUYLOI UNIVERSITY</p>
        <p className="login-tagline">
          Hệ thống Quản lý Thực tập Tốt nghiệp — Khoa Công nghệ thông tin
        </p>
      </section>

      <section className="login-panel" aria-label="Đăng nhập">
        <h2 className="login-panel-title">THUYLOI UNIVERSITY</h2>

        <form className="login-form" onSubmit={handleSubmit} noValidate>
          <span className="login-field-label">Bạn là:</span>
          <div className="login-role-buttons" role="group" aria-label="Chọn vai trò">
            {ROLE_OPTIONS.map((option) => (
              <button
                key={option.key}
                type="button"
                className={`login-role-btn ${selectedRole === option.key ? 'active' : ''}`}
                aria-pressed={selectedRole === option.key}
                onClick={() => handleSelectRole(option.key)}
              >
                {option.label}
              </button>
            ))}
          </div>

          <label className="login-field-label" htmlFor="username">
            Tài khoản
          </label>
          <input
            id="username"
            name="username"
            type="text"
            className="login-input"
            placeholder={usernamePlaceholder}
            autoComplete="username"
            value={username}
            onChange={(e) => {
              setUsername(e.target.value);
              if (errorMsg) setErrorMsg('');
            }}
            required
          />

          <label className="login-field-label" htmlFor="password">
            Mật khẩu
          </label>
          <input
            id="password"
            name="password"
            type="password"
            className="login-input"
            placeholder="Nhập mật khẩu"
            autoComplete="current-password"
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              if (errorMsg) setErrorMsg('');
            }}
            required
          />

          {registerSuccessMsg && (
            <div className="login-success-alert" role="status">
              {registerSuccessMsg}
            </div>
          )}

          {errorMsg && (
            <div className="eval-form-alert" role="alert" style={{ marginBottom: '12px' }}>
              {errorMsg}
            </div>
          )}

          <button type="submit" className="login-submit-btn" disabled={submitting}>
            {submitting ? 'Đang đăng nhập...' : 'Đăng nhập'}
          </button>

          <div className="login-register-row">
            <span>Giảng viên mới?</span>
            <button
              type="button"
              className="login-register-link"
              onClick={openRegisterModal}
            >
              Đăng ký tài khoản (@tlu.edu.vn)
            </button>
          </div>
        </form>

        <p className="login-copyright">{new Date().getFullYear()} © Đại học Thủy Lợi</p>
      </section>

      <Modal
        isOpen={registerOpen}
        onClose={() => setRegisterOpen(false)}
        title="Đăng ký tài khoản Giảng viên"
        size="lg"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setRegisterOpen(false)}
            >
              Hủy
            </button>
            <button
              type="submit"
              form="register-lecturer-form"
              className="btn btn-primary"
              disabled={registering}
            >
              {registering ? 'Đang gửi đăng ký...' : 'Gửi yêu cầu đăng ký'}
            </button>
          </>
        }
      >
        <form
          id="register-lecturer-form"
          onSubmit={handleRegisterLecturer}
          className="form-grid"
          noValidate
        >
          <div className="form-group full-width">
            <div className="register-info-note">
              Sử dụng email trường <strong>@tlu.edu.vn</strong> làm tên đăng nhập. Sau khi gửi yêu
              cầu, tài khoản sẽ ở trạng thái <strong>Chờ Khoa phê duyệt</strong> trước khi có thể
              đăng nhập vào hệ thống.
            </div>
          </div>

          {registerError && (
            <div className="form-group full-width">
              <div className="eval-form-alert" role="alert" style={{ marginBottom: 0 }}>
                {registerError}
              </div>
            </div>
          )}

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-fullname">
              Họ và tên giảng viên <span className="form-required">*</span>
            </label>
            <input
              id="reg-gv-fullname"
              className="form-input"
              placeholder="VD: TS. Nguyễn Văn Minh"
              value={registerForm.fullName}
              aria-required="true"
              required
              onChange={(e) => {
                setRegisterForm({ ...registerForm, fullName: e.target.value });
                if (registerError) setRegisterError('');
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-email">
              Email trường (Tên đăng nhập) <span className="form-required">*</span>
            </label>
            <input
              id="reg-gv-email"
              type="email"
              className="form-input"
              placeholder="VD: minhnv@tlu.edu.vn"
              value={registerForm.email}
              aria-required="true"
              required
              onChange={(e) => {
                setRegisterForm({ ...registerForm, email: e.target.value });
                if (registerError) setRegisterError('');
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-password">
              Mật khẩu <span className="form-required">*</span>
            </label>
            <input
              id="reg-gv-password"
              type="password"
              className="form-input"
              placeholder="Tối thiểu 6 ký tự"
              autoComplete="new-password"
              value={registerForm.password}
              aria-required="true"
              required
              onChange={(e) => {
                setRegisterForm({ ...registerForm, password: e.target.value });
                if (registerError) setRegisterError('');
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-confirm">
              Nhập lại mật khẩu <span className="form-required">*</span>
            </label>
            <input
              id="reg-gv-confirm"
              type="password"
              className="form-input"
              placeholder="Nhập lại mật khẩu"
              autoComplete="new-password"
              value={registerForm.confirmPassword}
              aria-required="true"
              required
              onChange={(e) => {
                setRegisterForm({ ...registerForm, confirmPassword: e.target.value });
                if (registerError) setRegisterError('');
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-degree">
              Học vị / Học hàm
            </label>
            <input
              id="reg-gv-degree"
              className="form-input"
              placeholder="VD: PGS.TS., TS., ThS."
              value={registerForm.degree}
              onChange={(e) => setRegisterForm({ ...registerForm, degree: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-code">
              Mã giảng viên (tùy chọn)
            </label>
            <input
              id="reg-gv-code"
              className="form-input"
              placeholder="Để trống hệ thống tự cấp mã"
              value={registerForm.lecturerCode}
              onChange={(e) =>
                setRegisterForm({ ...registerForm, lecturerCode: e.target.value.toUpperCase() })
              }
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-phone">
              Số điện thoại
            </label>
            <input
              id="reg-gv-phone"
              type="tel"
              className="form-input"
              placeholder="VD: 0912345678"
              value={registerForm.phone}
              onChange={(e) => setRegisterForm({ ...registerForm, phone: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="reg-gv-dept">
              Khoa / Bộ môn
            </label>
            <input
              id="reg-gv-dept"
              className="form-input"
              placeholder="Khoa Công nghệ thông tin – Trường Đại học Thủy Lợi"
              value={registerForm.department}
              onChange={(e) => setRegisterForm({ ...registerForm, department: e.target.value })}
            />
          </div>
        </form>
      </Modal>
    </main>
  );
}
