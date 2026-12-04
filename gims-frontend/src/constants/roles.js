// Vai trò đồng bộ 100% giữa Backend Java Enum (Role.java), MySQL và Frontend

export const ROLES = {
  SINHVIEN: 'SINHVIEN',
  DOANHNGHIEP: 'DOANHNGHIEP',
  GIANGVIEN: 'GIANGVIEN',
};

export const ROLE_META = {
  [ROLES.SINHVIEN]: {
    label: 'Sinh viên',
    sectionLabel: 'Cổng Sinh viên',
    homePath: '/sinhvien/tim-vi-tri-thuc-tap',
    profilePath: '/sinhvien/ho-so-ca-nhan',
    profileLabel: 'Hồ sơ tài khoản',
    sampleUsername: 'nguyenvanan',
  },
  [ROLES.DOANHNGHIEP]: {
    label: 'Doanh nghiệp',
    sectionLabel: 'Cổng Doanh nghiệp',
    homePath: '/doanhnghiep/vi-tri-tuyen-dung',
    profilePath: '/doanhnghiep/ho-so-doanh-nghiep',
    profileLabel: 'Hồ sơ doanh nghiệp',
    sampleUsername: 'vienkhthuyloi',
  },
  [ROLES.GIANGVIEN]: {
    label: 'Giảng viên / Khoa',
    sectionLabel: 'Cổng Giảng viên / Khoa',
    homePath: '/giangvien/duyet-vi-tri-tuyen-dung',
    profilePath: '/giangvien/ho-so-ca-nhan',
    profileLabel: 'Hồ sơ tài khoản',
    sampleUsername: 'GV102',
  },
};

export const ROLE_OPTIONS = [
  { key: ROLES.SINHVIEN, label: ROLE_META[ROLES.SINHVIEN].label },
  { key: ROLES.DOANHNGHIEP, label: ROLE_META[ROLES.DOANHNGHIEP].label },
  { key: ROLES.GIANGVIEN, label: ROLE_META[ROLES.GIANGVIEN].label },
];

export function getRoleHomePath(role) {
  return ROLE_META[role]?.homePath || '/dang-nhap';
}

export function getRoleProfilePath(role) {
  return ROLE_META[role]?.profilePath || getRoleHomePath(role);
}
