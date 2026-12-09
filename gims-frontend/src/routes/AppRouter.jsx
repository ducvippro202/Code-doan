import React from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import PortalLayout from '../components/PortalLayout';
import { getRoleHomePath, ROLES } from '../constants/roles';
import { useAuth } from '../context/AuthContext';

// Trang Đăng nhập & Hồ sơ tài khoản chung
import DangNhapPage from '../pages/auth/DangNhapPage';
import HoSoCaNhanPage from '../pages/common/HoSoCaNhanPage';

// Các trang Sinh viên
import HoSoDangKyPage from '../pages/sinhvien/HoSoDangKyPage';
import KetQuaDanhGiaPage from '../pages/sinhvien/KetQuaDanhGiaPage';
import QuaTrinhThucTapPage from '../pages/sinhvien/QuaTrinhThucTapPage';
import TimViTriThucTapPage from '../pages/sinhvien/TimViTriThucTapPage';

// Các trang Doanh nghiệp
import DanhGiaSinhVienPage from '../pages/doanhnghiep/DanhGiaSinhVienPage';
import DuyetDangKyPage from '../pages/doanhnghiep/DuyetDangKyPage';
import GiaoNhiemVuPage from '../pages/doanhnghiep/GiaoNhiemVuPage';
import SinhVienThucTapPage from '../pages/doanhnghiep/SinhVienThucTapPage';
import ViTriTuyenDungPage from '../pages/doanhnghiep/ViTriTuyenDungPage';

// Các trang Giảng viên / Khoa
import ChamDiemPage from '../pages/giangvien/ChamDiemPage';
import DanhSachSinhVienPage from '../pages/giangvien/DanhSachSinhVienPage';
import DotDangKyPage from '../pages/giangvien/DotDangKyPage';
import DuyetViTriTuyenDungPage from '../pages/giangvien/DuyetViTriTuyenDungPage';
import QuanLyTaiKhoanPage from '../pages/giangvien/QuanLyTaiKhoanPage';
import TheoDoiTienDoPage from '../pages/giangvien/TheoDoiTienDoPage';
import ThongKeBaoCaoPage from '../pages/giangvien/ThongKeBaoCaoPage';

function RoleGuard({ allowedRole, children }) {
  const { currentUser, initializing } = useAuth();

  if (initializing) {
    return (
      <div className="page-loading-screen" role="status" aria-live="polite">
        Đang xác thực phiên đăng nhập...
      </div>
    );
  }

  if (!currentUser) {
    return <Navigate to="/dang-nhap" replace />;
  }

  if (currentUser.role !== allowedRole) {
    return <Navigate to={getRoleHomePath(currentUser.role)} replace />;
  }

  return children;
}

export default function AppRouter() {
  const { currentUser } = useAuth();

  return (
    <Routes>
      <Route path="/dang-nhap" element={<DangNhapPage />} />

      {/* Nhóm route Sinh viên */}
      <Route
        path="/sinhvien"
        element={
          <RoleGuard allowedRole={ROLES.SINHVIEN}>
            <PortalLayout />
          </RoleGuard>
        }
      >
        <Route index element={<Navigate to="tim-vi-tri-thuc-tap" replace />} />
        <Route path="tim-vi-tri-thuc-tap" element={<TimViTriThucTapPage />} />
        <Route path="ho-so-dang-ky" element={<HoSoDangKyPage />} />
        <Route path="qua-trinh-thuc-tap" element={<QuaTrinhThucTapPage />} />
        <Route path="ket-qua-danh-gia" element={<KetQuaDanhGiaPage />} />
        <Route path="ho-so-ca-nhan" element={<HoSoCaNhanPage />} />
      </Route>

      {/* Nhóm route Doanh nghiệp */}
      <Route
        path="/doanhnghiep"
        element={
          <RoleGuard allowedRole={ROLES.DOANHNGHIEP}>
            <PortalLayout />
          </RoleGuard>
        }
      >
        <Route index element={<Navigate to="vi-tri-tuyen-dung" replace />} />
        <Route path="vi-tri-tuyen-dung" element={<ViTriTuyenDungPage />} />
        <Route path="duyet-dang-ky" element={<DuyetDangKyPage />} />
        <Route path="sinh-vien-thuc-tap" element={<SinhVienThucTapPage />} />
        <Route path="giao-nhiem-vu" element={<GiaoNhiemVuPage />} />
        <Route path="danh-gia-sinh-vien" element={<DanhGiaSinhVienPage />} />
        <Route path="ho-so-doanh-nghiep" element={<HoSoCaNhanPage />} />
      </Route>

      {/* Nhóm route Giảng viên / Khoa */}
      <Route
        path="/giangvien"
        element={
          <RoleGuard allowedRole={ROLES.GIANGVIEN}>
            <PortalLayout />
          </RoleGuard>
        }
      >
        <Route index element={<Navigate to="duyet-vi-tri-tuyen-dung" replace />} />
        <Route path="duyet-vi-tri-tuyen-dung" element={<DuyetViTriTuyenDungPage />} />
        <Route path="dot-dang-ky" element={<DotDangKyPage />} />
        <Route path="danh-sach-sinh-vien" element={<DanhSachSinhVienPage />} />
        <Route path="theo-doi-tien-do" element={<TheoDoiTienDoPage />} />
        <Route path="cham-diem" element={<ChamDiemPage />} />
        <Route path="thong-ke-bao-cao" element={<ThongKeBaoCaoPage />} />
        <Route path="quan-ly-tai-khoan" element={<QuanLyTaiKhoanPage />} />
        <Route path="ho-so-ca-nhan" element={<HoSoCaNhanPage />} />
      </Route>

      {/* Điều hướng mặc định */}
      <Route
        path="*"
        element={
          <Navigate
            to={currentUser ? getRoleHomePath(currentUser.role) : '/dang-nhap'}
            replace
          />
        }
      />
    </Routes>
  );
}
