import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAppState } from '../context/AppStateContext';
import {
  ActivityIcon,
  AwardIcon,
  BarChartIcon,
  BriefcaseIcon,
  CalendarIcon,
  CheckCircleIcon,
  ClipboardCheckIcon,
  FileTextIcon,
  LogOutIcon,
  MenuIcon,
  RotateCcwIcon,
  SearchIcon,
  StarIcon,
  UsersIcon,
} from './Icons';

export default function PortalLayout() {
  const { currentUser, logout, resetDemoData, positions, students } = useAppState();
  const navigate = useNavigate();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  if (!currentUser) return null;

  const pendingPositionsCount = positions.filter((p) => p.status === 'pending').length;
  const pendingCompanyApprovals = students.filter(
    (s) => s.company === 'Viện Khoa học Thủy lợi Việt Nam' && s.approvalStatus === 'pending'
  ).length;

  const menuByRole = {
    sinhvien: [
      {
        to: '/sinhvien/tim-vi-tri-thuc-tap',
        label: 'Tìm vị trí thực tập',
        icon: <SearchIcon />,
      },
      {
        to: '/sinhvien/ho-so-dang-ky',
        label: 'Hồ sơ đăng ký',
        icon: <FileTextIcon />,
      },
      {
        to: '/sinhvien/qua-trinh-thuc-tap',
        label: 'Quá trình thực tập',
        icon: <ClipboardCheckIcon />,
      },
      {
        to: '/sinhvien/ket-qua-danh-gia',
        label: 'Kết quả đánh giá',
        icon: <AwardIcon />,
      },
    ],
    doanhnghiep: [
      {
        to: '/doanhnghiep/vi-tri-tuyen-dung',
        label: 'Vị trí tuyển dụng',
        icon: <BriefcaseIcon />,
      },
      {
        to: '/doanhnghiep/duyet-dang-ky',
        label: 'Duyệt đăng ký',
        icon: <CheckCircleIcon />,
        badge: pendingCompanyApprovals > 0 ? pendingCompanyApprovals : null,
      },
      {
        to: '/doanhnghiep/sinh-vien-thuc-tap',
        label: 'Sinh viên thực tập',
        icon: <UsersIcon />,
      },
      {
        to: '/doanhnghiep/giao-nhiem-vu',
        label: 'Giao nhiệm vụ',
        icon: <ClipboardCheckIcon />,
      },
      {
        to: '/doanhnghiep/danh-gia-sinh-vien',
        label: 'Đánh giá sinh viên',
        icon: <StarIcon />,
      },
    ],
    giangvien: [
      {
        to: '/giangvien/duyet-vi-tri-tuyen-dung',
        label: 'Duyệt vị trí tuyển dụng',
        icon: <CheckCircleIcon />,
        badge: pendingPositionsCount > 0 ? pendingPositionsCount : null,
      },
      {
        to: '/giangvien/dot-dang-ky',
        label: 'Đợt đăng ký',
        icon: <CalendarIcon />,
      },
      {
        to: '/giangvien/danh-sach-sinh-vien',
        label: 'Danh sách sinh viên',
        icon: <UsersIcon />,
      },
      {
        to: '/giangvien/theo-doi-tien-do',
        label: 'Theo dõi tiến độ',
        icon: <ActivityIcon />,
      },
      {
        to: '/giangvien/cham-diem',
        label: 'Chấm điểm',
        icon: <AwardIcon />,
      },
      {
        to: '/giangvien/thong-ke-bao-cao',
        label: 'Thống kê & Báo cáo',
        icon: <BarChartIcon />,
      },
    ],
  };

  const roleSectionLabel = {
    sinhvien: 'Cổng Sinh viên',
    doanhnghiep: 'Cổng Doanh nghiệp',
    giangvien: 'Cổng Giảng viên / Khoa',
  };

  const navItems = menuByRole[currentUser.role] || [];

  const handleToggleSidebar = () => {
    if (window.innerWidth <= 960) {
      setMobileOpen((prev) => !prev);
    } else {
      setCollapsed((prev) => !prev);
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/dang-nhap');
  };

  return (
    <div
      className={`portal-shell ${collapsed ? 'is-collapsed' : ''} ${
        mobileOpen ? 'is-mobile-open' : ''
      }`}
    >
      <a href="#main-content" className="skip-link">
        Chuyển tới nội dung chính
      </a>

      <div
        className="sidebar-backdrop"
        onClick={() => setMobileOpen(false)}
        aria-hidden="true"
      />

      <aside className="portal-sidebar" aria-label="Điều hướng chính">
        <div className="sidebar-brand">
          <img className="sidebar-logo" src="/logo.png" alt="Logo Đại học Thủy Lợi" />
          <div className="sidebar-brand-text">
            <span className="sidebar-brand-vi">ĐẠI HỌC THỦY LỢI</span>
            <span className="sidebar-brand-en">THUYLOI UNIVERSITY</span>
          </div>
        </div>

        <nav className="sidebar-nav">
          <div className="sidebar-section-label">{roleSectionLabel[currentUser.role]}</div>
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              title={item.label}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
            >
              <span className="sidebar-link-icon">{item.icon}</span>
              <span className="sidebar-link-label">{item.label}</span>
              {item.badge !== null && item.badge !== undefined && (
                <span className="sidebar-link-badge">{item.badge}</span>
              )}
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <button
            type="button"
            className="sidebar-footer-btn"
            onClick={resetDemoData}
            title="Khôi phục dữ liệu mẫu ban đầu"
          >
            <RotateCcwIcon size={16} />
            <span>Khôi phục dữ liệu mẫu</span>
          </button>
        </div>
      </aside>

      <div className="portal-main-wrapper">
        <header className="portal-header">
          <div className="header-left">
            <button
              type="button"
              className="header-menu-btn"
              onClick={handleToggleSidebar}
              aria-label="Thu gọn hoặc mở rộng menu"
            >
              <MenuIcon size={20} />
            </button>
            <span className="header-context-title">
              Hệ thống Quản lý Thực tập Tốt nghiệp (GIMS)
            </span>
          </div>

          <div className="header-right">
            <div className="header-user-info">
              <span>{currentUser.displayName}</span>
              <span className="header-role-tag">{currentUser.roleLabel}</span>
            </div>
            <button
              type="button"
              className="header-logout-btn"
              onClick={handleLogout}
              aria-label="Đăng xuất khỏi hệ thống"
            >
              <LogOutIcon size={15} />
              <span>Đăng xuất</span>
            </button>
          </div>
        </header>

        <main id="main-content" className="portal-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
