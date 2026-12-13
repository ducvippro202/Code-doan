import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { getRoleHomePath, ROLE_OPTIONS, ROLES } from '../../constants/roles';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

export default function DangNhapPage() {
  const { currentUser, login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [selectedRole, setSelectedRole] = useState(ROLES.SINHVIEN);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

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

  const usernamePlaceholder =
    selectedRole === ROLES.SINHVIEN
      ? 'Nhập tên đăng nhập sinh viên'
      : selectedRole === ROLES.DOANHNGHIEP
      ? 'Nhập tài khoản doanh nghiệp'
      : 'Nhập mã giảng viên / khoa';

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
        <h2 className="login-panel-title">THUY LOI UNIVERSITY</h2>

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

          {errorMsg && (
            <div className="eval-form-alert" role="alert" style={{ marginBottom: '12px' }}>
              {errorMsg}
            </div>
          )}

          <button type="submit" className="login-submit-btn" disabled={submitting}>
            {submitting ? 'Đang đăng nhập...' : 'Đăng nhập'}
          </button>
        </form>

        <p className="login-copyright">{new Date().getFullYear()} © Đại học Thủy Lợi</p>
      </section>
    </main>
  );
}
