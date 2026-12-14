import React, { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { accountApi, applicationApi, positionApi } from '../api/gimsApi';
import { ROLE_META, ROLES } from '../constants/roles';
import { useAuth } from '../context/AuthContext';
import NotificationBell from './NotificationBell';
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
  SearchIcon,
  StarIcon,
  UserIcon,
  UserPlusIcon,
  UsersIcon,
} from './Icons';

export default function PortalLayout() {
  const { currentUser, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [pendingBadgeCount, setPendingBadgeCount] = useState(0);
  const [pendingLecturerCount, setPendingLecturerCount] = useState(0);

  useEffect(() => {
    if (!currentUser) return undefined;
    let cancelled = false;

    const loadBadgeCount = async () => {
      try {
        if (currentUser.role === ROLES.GIANGVIEN) {
          const [positions, lecturers] = await Promise.all([
            positionApi.getForFaculty('PENDING'),
            accountApi.getAll({ role: ROLES.GIANGVIEN }),
          ]);
          if (!cancelled) {
            setPendingBadgeCount(Array.isArray(positions) ? positions.length : 0);
            const pendingGv = Array.isArray(lecturers)
              ? lecturers.filter((acc) => acc.lecturerApproved === false).length
              : 0;
            setPendingLecturerCount(pendingGv);
          }
        } else if (currentUser.role === ROLES.DOANHNGHIEP) {
          const list = await applicationApi.getCompany({ status: 'PENDING' });
          if (!cancelled) {
            setPendingBadgeCount(Array.isArray(list) ? list.length : 0);
            setPendingLecturerCount(0);
          }
        } else {
          setPendingBadgeCount(0);
          setPendingLecturerCount(0);
        }
      } catch {
        // Bỏ qua lỗi badge để không cản trở trang chính
      }
    };

    loadBadgeCount();
    const handleRefresh = () => loadBadgeCount();
    window.addEventListener('gims:refresh-badges', handleRefresh);
    return () => {
      cancelled = true;
      window.removeEventListener('gims:refresh-badges', handleRefresh);
    };
  }, [currentUser, location.pathname]);

  if (!currentUser) return null;

  const roleInfo = ROLE_META[currentUser.role] || {
    label: currentUser.role,
    sectionLabel: 'Cổng GIMS',
    profilePath: '/dang-nhap',
    profileLabel: 'Hồ sơ tài khoản',
  };

  const menuByRole = {
    [ROLES.SINHVIEN]: [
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
    [ROLES.DOANHNGHIEP]: [
      {
        to: '/doanhnghiep/vi-tri-tuyen-dung',
        label: 'Vị trí tuyển dụng',
        icon: <BriefcaseIcon />,
      },
      {
        to: '/doanhnghiep/duyet-dang-ky',
        label: 'Duyệt đăng ký',
        icon: <CheckCircleIcon />,
        badge: pendingBadgeCount > 0 ? pendingBadgeCount : null,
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
    [ROLES.GIANGVIEN]: [
      {
        to: '/giangvien/duyet-vi-tri-tuyen-dung',
        label: 'Duyệt vị trí tuyển dụng',
        icon: <CheckCircleIcon />,
        badge: pendingBadgeCount > 0 ? pendingBadgeCount : null,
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
      {
        to: '/giangvien/quan-ly-tai-khoan',
        label: 'Tài khoản & Doanh nghiệp',
        icon: <UserPlusIcon />,
        badge: pendingLecturerCount > 0 ? pendingLecturerCount : null,
      },
    ],
  };

  const navItems = menuByRole[currentUser.role] || [];
  const displayName =
    currentUser.role === ROLES.DOANHNGHIEP
      ? currentUser.companyShortName || currentUser.fullName
      : currentUser.code
      ? `${currentUser.fullName} (${currentUser.code})`
      : currentUser.fullName;

  const handleToggleSidebar = () => {
    if (window.innerWidth <= 960) {
      setMobileOpen((prev) => !prev);
    } else {
      setCollapsed((prev) => !prev);
    }
  };

  const handleLogout = async () => {
    await logout();
    navigate('/dang-nhap', { replace: true });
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
          <div className="sidebar-section-label">{roleInfo.sectionLabel}</div>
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
          <NavLink
            to={roleInfo.profilePath}
            title={roleInfo.profileLabel}
            onClick={() => setMobileOpen(false)}
            className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
          >
            <span className="sidebar-link-icon">
              <UserIcon />
            </span>
            <span className="sidebar-link-label">{roleInfo.profileLabel}</span>
          </NavLink>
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
            <NotificationBell />
            <button
              type="button"
              className={`header-profile-btn ${
                location.pathname === roleInfo.profilePath ? 'is-active' : ''
              }`}
              onClick={() => navigate(roleInfo.profilePath)}
              title={`Xem ${roleInfo.profileLabel.toLowerCase()}`}
              aria-label={`Mở ${roleInfo.profileLabel.toLowerCase()} của ${displayName}`}
            >
              <UserIcon size={15} />
              <span className="header-user-name">{displayName}</span>
              <span className="header-role-tag">{roleInfo.label}</span>
            </button>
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
