import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppState } from '../../context/AppStateContext';
import { ROLE_USERS } from '../../data/mockData';

const ROLE_OPTIONS = [
  { key: 'sinhvien', label: 'Sinh viên', defaultUser: '2051060123' },
  { key: 'doanhnghiep', label: 'Doanh nghiệp', defaultUser: 'vienkhthuyloi' },
  { key: 'giangvien', label: 'Giảng viên / Khoa', defaultUser: 'GV102' },
];

export default function DangNhapPage() {
  const { loginAs } = useAppState();
  const navigate = useNavigate();

  const [selectedRole, setSelectedRole] = useState('sinhvien');
  const [username, setUsername] = useState('2051060123');
  const [password, setPassword] = useState('123456');

  const handleSelectRole = (roleOption) => {
    setSelectedRole(roleOption.key);
    setUsername(roleOption.defaultUser);
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    loginAs(selectedRole);
    navigate(ROLE_USERS[selectedRole].homePath);
  };

  return (
    <main className="login-page">
      <section className="login-intro" aria-label="Giới thiệu trường">
        <img className="login-logo" src="/logo.png" alt="Logo Đại học Thủy Lợi" />
        <h1 className="login-university-vi">TRƯỜNG ĐẠI HỌC THỦY LỢI</h1>
        <p className="login-university-en">THUYLOI UNIVERSITY</p>
        <p className="login-tagline">Hệ thống Quản lý Thực tập Tốt nghiệp</p>
      </section>

      <section className="login-panel" aria-label="Đăng nhập">
        <h2 className="login-panel-title">THUY LOI UNIVERSITY</h2>

        <form className="login-form" onSubmit={handleSubmit}>
          <span className="login-field-label">Bạn là:</span>
          <div className="login-role-buttons" role="group" aria-label="Chọn vai trò">
            {ROLE_OPTIONS.map((option) => (
              <button
                key={option.key}
                type="button"
                className={`login-role-btn ${selectedRole === option.key ? 'active' : ''}`}
                aria-pressed={selectedRole === option.key}
                onClick={() => handleSelectRole(option)}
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
            placeholder="Nhập tài khoản"
            autoComplete="username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
          />

          <label className="login-field-label" htmlFor="password">
            Mật khẩu
          </label>
          <input
            id="password"
            name="password"
            type="password"
            className="login-input"
            placeholder="Mật khẩu"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />

          <button type="submit" className="login-submit-btn">
            Đăng nhập
          </button>

          <div className="login-demo-hint">
            <strong>Chế độ demo liên thông:</strong> Chọn vai trò phía trên rồi nhấn{' '}
            <em>Đăng nhập</em>. Dữ liệu thay đổi ở một vai trò (đăng ký, duyệt vị trí, giao nhiệm
            vụ, chấm điểm) sẽ đồng bộ trực tiếp sang các vai trò còn lại.
          </div>
        </form>

        <p className="login-copyright">2025 © Đại học Thủy Lợi</p>
      </section>
    </main>
  );
}
