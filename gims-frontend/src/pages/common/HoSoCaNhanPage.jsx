import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { authApi, profileApi } from '../../api/gimsApi';
import { LockIcon, UserIcon } from '../../components/Icons';
import StatusBadge from '../../components/StatusBadge';
import { ROLE_META, ROLES } from '../../constants/roles';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

function buildFormFromProfile(data) {
  if (!data) return {};
  return {
    fullName: data.fullName || '',
    email: data.email || '',
    phone: data.phone || '',
    skillsText: data.skillsText || '',
    bio: data.bio || '',
    companyName: data.companyName || data.fullName || '',
    companyShortName: data.companyShortName || '',
    representative: data.representative || '',
    contactEmail: data.contactEmail || data.email || '',
    address: data.address || '',
    website: data.website || '',
  };
}

export default function HoSoCaNhanPage() {
  const { currentUser, refreshProfile } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [activeTab, setActiveTab] = useState('profile');
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({});
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  });
  const [passwordError, setPasswordError] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const data = await profileApi.getMe();
      setProfile(data);
      setForm(buildFormFromProfile(data));
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const role = profile?.role || currentUser?.role;
  const roleMeta = ROLE_META[role] || { label: role || 'Tài khoản' };

  const skillTags = useMemo(() => {
    return String(form.skillsText || '')
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
  }, [form.skillsText]);

  const handleFieldChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (formError) setFormError('');
  };

  const handleSaveProfile = async (event) => {
    event.preventDefault();
    setFormError('');

    const phoneVal = (form.phone || '').trim();
    if (phoneVal && !/^[0-9+\-\s().]{8,20}$/.test(phoneVal)) {
      setFormError('Số điện thoại phải gồm 8–20 ký tự số hợp lệ.');
      return;
    }

    let payload = {};
    if (role === ROLES.SINHVIEN) {
      payload = {
        email: (form.email || '').trim(),
        phone: phoneVal,
        skillsText: (form.skillsText || '').trim(),
        bio: (form.bio || '').trim(),
      };
    } else if (role === ROLES.DOANHNGHIEP) {
      if (!(form.companyName || '').trim()) {
        setFormError('Tên đầy đủ doanh nghiệp không được để trống.');
        return;
      }
      if (!(form.companyShortName || '').trim()) {
        setFormError('Tên viết tắt doanh nghiệp không được để trống.');
        return;
      }
      payload = {
        companyName: form.companyName.trim(),
        companyShortName: form.companyShortName.trim(),
        representative: (form.representative || '').trim(),
        contactEmail: (form.contactEmail || '').trim(),
        phone: phoneVal,
        address: (form.address || '').trim(),
        website: (form.website || '').trim(),
      };
    } else if (role === ROLES.GIANGVIEN) {
      if (!(form.fullName || '').trim()) {
        setFormError('Họ và tên giảng viên không được để trống.');
        return;
      }
      payload = {
        fullName: form.fullName.trim(),
        email: (form.email || '').trim(),
        phone: phoneVal,
      };
    }

    setSaving(true);
    try {
      const updated = await profileApi.updateMe(payload);
      setProfile(updated);
      setForm(buildFormFromProfile(updated));
      await refreshProfile().catch(() => null);
      showToast('Đã lưu thay đổi hồ sơ tài khoản', 'success');
    } catch (error) {
      setFormError(getApiErrorMessage(error, 'Không thể cập nhật hồ sơ'));
    } finally {
      setSaving(false);
    }
  };

  const handleResetProfileForm = () => {
    setForm(buildFormFromProfile(profile));
    setFormError('');
  };

  const handleChangePassword = async (event) => {
    event.preventDefault();
    setPasswordError('');

    const { currentPassword, newPassword, confirmPassword } = passwordForm;
    if (!currentPassword || !newPassword || !confirmPassword) {
      setPasswordError('Vui lòng nhập đầy đủ cả 3 trường mật khẩu.');
      return;
    }
    if (newPassword.length < 6) {
      setPasswordError('Mật khẩu mới phải có ít nhất 6 ký tự.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setPasswordError('Mật khẩu xác nhận không khớp với mật khẩu mới.');
      return;
    }

    setSavingPassword(true);
    try {
      await authApi.changePassword({ currentPassword, newPassword });
      setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      showToast('Đổi mật khẩu thành công', 'success');
    } catch (error) {
      setPasswordError(getApiErrorMessage(error, 'Không thể đổi mật khẩu'));
    } finally {
      setSavingPassword(false);
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải thông tin hồ sơ tài khoản...
      </div>
    );
  }

  if (errorMsg || !profile) {
    return (
      <div className="eval-form-alert" role="alert">
        {errorMsg || 'Không thể tải thông tin hồ sơ'}{' '}
        <button type="button" className="btn btn-secondary btn-sm" onClick={loadData}>
          Thử lại
        </button>
      </div>
    );
  }

  const avatarChar =
    profile.avatarLetter ||
    (role === ROLES.DOANHNGHIEP
      ? (profile.companyShortName || profile.companyName || 'D').charAt(0)
      : (profile.fullName || 'U').charAt(0)
    ).toUpperCase();

  const pageTitle =
    role === ROLES.DOANHNGHIEP ? 'Hồ sơ doanh nghiệp' : 'Hồ sơ tài khoản';
  const pageSubtitle =
    role === ROLES.SINHVIEN
      ? 'Thông tin sinh viên, kỹ năng phục vụ thực tập tốt nghiệp và bảo mật tài khoản'
      : role === ROLES.DOANHNGHIEP
      ? 'Thông tin đơn vị tiếp nhận thực tập hiển thị cho Khoa và sinh viên'
      : 'Thông tin giảng viên hướng dẫn / cán bộ phụ trách thực tập tốt nghiệp';

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">{pageTitle}</h1>
          <p className="page-subtitle">{pageSubtitle}</p>
        </div>
      </div>

      {/* Thẻ tổng quan tài khoản */}
      <section className="card mb-6" aria-label="Tổng quan tài khoản">
        <div className="card-body">
          <div className="profile-hero-top">
            <div className="profile-identity">
              <div className="avatar-circle profile-avatar-lg" aria-hidden="true">
                {avatarChar}
              </div>
              <div>
                <div className="position-title-row">
                  <h2 className="profile-hero-name">
                    {role === ROLES.DOANHNGHIEP ? profile.companyName : profile.fullName}
                  </h2>
                  <StatusBadge label={roleMeta.label} tone="info" />
                  {role === ROLES.SINHVIEN && profile.internStatus && (
                    <StatusBadge domain="intern" status={profile.internStatus} />
                  )}
                  {role === ROLES.DOANHNGHIEP && (
                    <StatusBadge
                      label={profile.companyApproved ? 'Đã liên kết Khoa' : 'Chờ xác thực'}
                      tone={profile.companyApproved ? 'success' : 'warning'}
                    />
                  )}
                </div>
                <p className="position-meta" style={{ marginTop: '4px' }}>
                  Tên đăng nhập: <strong>{profile.username}</strong>
                  {role === ROLES.SINHVIEN && profile.studentCode && (
                    <> · MSV: <strong>{profile.studentCode}</strong> · Lớp {profile.className || '—'}</>
                  )}
                  {role === ROLES.DOANHNGHIEP && profile.companyShortName && (
                    <> · Tên gọn: <strong>{profile.companyShortName}</strong></>
                  )}
                  {role === ROLES.GIANGVIEN && profile.lecturerCode && (
                    <> · Mã GV: <strong>{profile.lecturerCode}</strong> · {profile.department || '—'}</>
                  )}
                </p>
              </div>
            </div>

            {role === ROLES.SINHVIEN && (
              <div className="page-header-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() =>
                    navigate(
                      profile.currentPositionTitle
                        ? '/sinhvien/ho-so-dang-ky'
                        : '/sinhvien/tim-vi-tri-thuc-tap'
                    )
                  }
                >
                  {profile.currentPositionTitle ? 'Xem hồ sơ đăng ký →' : 'Tìm vị trí thực tập →'}
                </button>
              </div>
            )}
          </div>

          {/* Tóm tắt nhanh thực tập tốt nghiệp theo vai trò */}
          {role === ROLES.SINHVIEN && (
            <div className="summary-info-grid profile-summary-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Đợt thực tập hiện hành</span>
                <span className="detail-meta-value">
                  {profile.currentBatchShortName || 'Chưa có đợt mở'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Vị trí / Doanh nghiệp đăng ký</span>
                <span className="detail-meta-value">
                  {profile.currentPositionTitle ? (
                    <>
                      {profile.currentPositionTitle}
                      {profile.currentCompanyName ? ` — ${profile.currentCompanyName}` : ''}
                    </>
                  ) : (
                    'Chưa đăng ký vị trí'
                  )}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Trạng thái nguyện vọng &amp; GVHD</span>
                <span className="detail-meta-value profile-inline-status">
                  <StatusBadge
                    domain="application"
                    status={profile.currentApplicationStatus || 'NONE'}
                  />
                  {profile.assignedLecturerName && (
                    <span className="text-muted" style={{ fontSize: '12px' }}>
                      · GVHD: {profile.assignedLecturerName}
                    </span>
                  )}
                </span>
              </div>
            </div>
          )}

          {role === ROLES.DOANHNGHIEP && (
            <div className="summary-info-grid profile-summary-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Đợt thực tập hiện hành</span>
                <span className="detail-meta-value">
                  {profile.currentBatchShortName || '—'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Vị trí đang tuyển (đã duyệt)</span>
                <span className="detail-meta-value">
                  {profile.activePositionsCount ?? 0} vị trí
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Sinh viên đã duyệt thực tập (đợt hiện hành)</span>
                <span className="detail-meta-value">
                  {profile.currentInternsCount ?? 0} sinh viên
                </span>
              </div>
            </div>
          )}

          {role === ROLES.GIANGVIEN && (
            <div className="summary-info-grid profile-summary-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Đợt thực tập đang quản lý</span>
                <span className="detail-meta-value">
                  {profile.currentBatchShortName || '—'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Vị trí tuyển dụng chờ duyệt</span>
                <span className="detail-meta-value">
                  {profile.pendingPositionsCount ?? 0} vị trí
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Tổng sinh viên toàn khóa</span>
                <span className="detail-meta-value">
                  {profile.totalStudentsCount ?? 0} sinh viên
                </span>
              </div>
            </div>
          )}
        </div>
      </section>

      {/* Tabs chuyển đổi Hồ sơ & Đổi mật khẩu */}
      <div className="page-tabs" role="tablist" aria-label="Mục hồ sơ tài khoản">
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'profile'}
          className={`page-tab ${activeTab === 'profile' ? 'active' : ''}`}
          onClick={() => setActiveTab('profile')}
        >
          <UserIcon size={15} />
          <span>Thông tin hồ sơ</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'security'}
          className={`page-tab ${activeTab === 'security' ? 'active' : ''}`}
          onClick={() => setActiveTab('security')}
        >
          <LockIcon size={15} />
          <span>Bảo mật &amp; Đổi mật khẩu</span>
        </button>
      </div>

      {/* TAB 1: THÔNG TIN HỒ SƠ */}
      {activeTab === 'profile' && (
        <div className="positions-stack">
          {/* Phần chỉ xem đối với Sinh viên & Giảng viên */}
          {role === ROLES.SINHVIEN && (
            <section className="card" aria-labelledby="sv-academic-heading">
              <div className="card-header">
                <h2 id="sv-academic-heading" className="card-title">
                  Thông tin đào tạo
                </h2>
                <span className="text-muted" style={{ fontSize: '12px' }}>
                  Do Khoa / Phòng Đào tạo quản lý (chỉ xem)
                </span>
              </div>
              <div className="card-body">
                <div className="detail-meta-grid" style={{ marginTop: 0 }}>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Họ và tên</span>
                    <span className="detail-meta-value">{profile.fullName}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Mã số sinh viên</span>
                    <span className="detail-meta-value">{profile.studentCode || '—'}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Lớp quản lý</span>
                    <span className="detail-meta-value">{profile.className || '—'}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Chuyên ngành</span>
                    <span className="detail-meta-value">{profile.majorName || '—'}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Điểm tích lũy (GPA)</span>
                    <span className="detail-meta-value">
                      {profile.gpa !== null && profile.gpa !== undefined ? `${profile.gpa} / 4.00` : '—'}
                    </span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Tên đăng nhập</span>
                    <span className="detail-meta-value">{profile.username}</span>
                  </div>
                </div>
              </div>
            </section>
          )}

          {role === ROLES.GIANGVIEN && (
            <section className="card" aria-labelledby="gv-work-heading">
              <div className="card-header">
                <h2 id="gv-work-heading" className="card-title">
                  Thông tin công tác
                </h2>
                <span className="text-muted" style={{ fontSize: '12px' }}>
                  Do Nhà trường quản lý (chỉ xem)
                </span>
              </div>
              <div className="card-body">
                <div className="detail-meta-grid" style={{ marginTop: 0 }}>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Mã giảng viên</span>
                    <span className="detail-meta-value">{profile.lecturerCode || '—'}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Học hàm / Học vị</span>
                    <span className="detail-meta-value">{profile.degree || '—'}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Khoa / Bộ môn</span>
                    <span className="detail-meta-value">{profile.department || '—'}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Vai trò hệ thống</span>
                    <span className="detail-meta-value">Giảng viên hướng dẫn &amp; Phụ trách Khoa</span>
                  </div>
                </div>
              </div>
            </section>
          )}

          {/* Form cập nhật theo vai trò */}
          <section className="card" aria-labelledby="profile-edit-heading">
            <div className="card-header">
              <h2 id="profile-edit-heading" className="card-title">
                {role === ROLES.SINHVIEN
                  ? 'Thông tin liên hệ & hồ sơ thực tập'
                  : role === ROLES.DOANHNGHIEP
                  ? 'Thông tin đơn vị tiếp nhận thực tập'
                  : 'Thông tin liên hệ giảng viên'}
              </h2>
              <span className="text-muted" style={{ fontSize: '12px' }}>
                Lưu trực tiếp vào cơ sở dữ liệu
              </span>
            </div>

            <div className="card-body">
              <form onSubmit={handleSaveProfile} className="form-grid" noValidate>
                {formError && (
                  <div className="form-group full-width">
                    <div className="eval-form-alert" role="alert" style={{ marginBottom: 0 }}>
                      {formError}
                    </div>
                  </div>
                )}

                {/* Trường chỉnh sửa cho SINH VIÊN */}
                {role === ROLES.SINHVIEN && (
                  <>
                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-sv-email">
                        Email liên hệ
                      </label>
                      <input
                        id="profile-sv-email"
                        type="email"
                        className="form-input"
                        placeholder="VD: an.nv2051060123@e.tlu.edu.vn"
                        value={form.email || ''}
                        onChange={(e) => handleFieldChange('email', e.target.value)}
                      />
                      <span className="form-help">
                        Doanh nghiệp và giảng viên dùng để liên hệ trong kỳ thực tập.
                      </span>
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-sv-phone">
                        Số điện thoại
                      </label>
                      <input
                        id="profile-sv-phone"
                        type="tel"
                        className="form-input"
                        placeholder="VD: 0981123123"
                        value={form.phone || ''}
                        onChange={(e) => handleFieldChange('phone', e.target.value)}
                      />
                      <span className="form-help">
                        Thuận tiện trao đổi công việc với người hướng dẫn doanh nghiệp.
                      </span>
                    </div>

                    <div className="form-group full-width">
                      <label className="form-label" htmlFor="profile-sv-skills">
                        Kỹ năng chuyên môn (phân cách bằng dấu phẩy)
                      </label>
                      <input
                        id="profile-sv-skills"
                        type="text"
                        className="form-input"
                        placeholder="VD: AutoCAD, HEC-RAS, GIS, MS Project"
                        value={form.skillsText || ''}
                        maxLength={500}
                        onChange={(e) => handleFieldChange('skillsText', e.target.value)}
                      />
                      {skillTags.length > 0 && (
                        <div className="skill-tags mt-2" aria-label="Xem trước kỹ năng">
                          {skillTags.map((tag, idx) => (
                            <span key={`${tag}-${idx}`} className="skill-tag">
                              {tag}
                            </span>
                          ))}
                        </div>
                      )}
                    </div>

                    <div className="form-group full-width">
                      <label className="form-label" htmlFor="profile-sv-bio">
                        Định hướng thực tập ngắn
                      </label>
                      <textarea
                        id="profile-sv-bio"
                        className="form-textarea"
                        placeholder="Mô tả ngắn vị trí hoặc lĩnh vực bạn mong muốn thực tập..."
                        value={form.bio || ''}
                        maxLength={500}
                        onChange={(e) => handleFieldChange('bio', e.target.value)}
                      />
                      <span className="form-help">
                        {(form.bio || '').length}/500 ký tự — giúp doanh nghiệp nắm rõ mục tiêu của bạn.
                      </span>
                    </div>
                  </>
                )}

                {/* Trường chỉnh sửa cho DOANH NGHIỆP */}
                {role === ROLES.DOANHNGHIEP && (
                  <>
                    <div className="form-group full-width">
                      <label className="form-label" htmlFor="profile-dn-name">
                        Tên đầy đủ doanh nghiệp <span className="form-required">*</span>
                      </label>
                      <input
                        id="profile-dn-name"
                        type="text"
                        className="form-input"
                        placeholder="VD: Viện Khoa học Thủy lợi Việt Nam"
                        value={form.companyName || ''}
                        aria-required="true"
                        required
                        onChange={(e) => handleFieldChange('companyName', e.target.value)}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-dn-short">
                        Tên viết tắt <span className="form-required">*</span>
                      </label>
                      <input
                        id="profile-dn-short"
                        type="text"
                        className="form-input"
                        placeholder="VD: Viện KH Thủy lợi VN"
                        value={form.companyShortName || ''}
                        aria-required="true"
                        required
                        onChange={(e) => handleFieldChange('companyShortName', e.target.value)}
                      />
                      <span className="form-help">Hiển thị gọn trên bảng điểm và thanh tiêu đề.</span>
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-dn-rep">
                        Người đại diện / Phụ trách tiếp nhận thực tập
                      </label>
                      <input
                        id="profile-dn-rep"
                        type="text"
                        className="form-input"
                        placeholder="VD: ThS. Nguyễn Hoàng Long"
                        value={form.representative || ''}
                        onChange={(e) => handleFieldChange('representative', e.target.value)}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-dn-email">
                        Email tuyển dụng / liên hệ
                      </label>
                      <input
                        id="profile-dn-email"
                        type="email"
                        className="form-input"
                        placeholder="VD: tuyendung@vawr.org.vn"
                        value={form.contactEmail || ''}
                        onChange={(e) => handleFieldChange('contactEmail', e.target.value)}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-dn-phone">
                        Số điện thoại liên hệ
                      </label>
                      <input
                        id="profile-dn-phone"
                        type="tel"
                        className="form-input"
                        placeholder="VD: 02438522201"
                        value={form.phone || ''}
                        onChange={(e) => handleFieldChange('phone', e.target.value)}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-dn-address">
                        Địa chỉ nơi thực tập
                      </label>
                      <input
                        id="profile-dn-address"
                        type="text"
                        className="form-input"
                        placeholder="VD: 171 Tây Sơn, Đống Đa, Hà Nội"
                        value={form.address || ''}
                        onChange={(e) => handleFieldChange('address', e.target.value)}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-dn-website">
                        Trang web đơn vị
                      </label>
                      <input
                        id="profile-dn-website"
                        type="url"
                        className="form-input"
                        placeholder="VD: https://vawr.org.vn"
                        value={form.website || ''}
                        onChange={(e) => handleFieldChange('website', e.target.value)}
                      />
                    </div>
                  </>
                )}

                {/* Trường chỉnh sửa cho GIẢNG VIÊN / KHOA */}
                {role === ROLES.GIANGVIEN && (
                  <>
                    <div className="form-group full-width">
                      <label className="form-label" htmlFor="profile-gv-name">
                        Họ và tên hiển thị <span className="form-required">*</span>
                      </label>
                      <input
                        id="profile-gv-name"
                        type="text"
                        className="form-input"
                        placeholder="VD: TS. Trần Thị Bình"
                        value={form.fullName || ''}
                        aria-required="true"
                        required
                        onChange={(e) => handleFieldChange('fullName', e.target.value)}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-gv-email">
                        Email công tác
                      </label>
                      <input
                        id="profile-gv-email"
                        type="email"
                        className="form-input"
                        placeholder="VD: binh.tt@tlu.edu.vn"
                        value={form.email || ''}
                        onChange={(e) => handleFieldChange('email', e.target.value)}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="profile-gv-phone">
                        Số điện thoại liên hệ
                      </label>
                      <input
                        id="profile-gv-phone"
                        type="tel"
                        className="form-input"
                        placeholder="VD: 0912345102"
                        value={form.phone || ''}
                        onChange={(e) => handleFieldChange('phone', e.target.value)}
                      />
                    </div>
                  </>
                )}

                <div className="form-group full-width profile-form-actions">
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={saving}
                    onClick={handleResetProfileForm}
                  >
                    Khôi phục thay đổi
                  </button>
                  <button type="submit" className="btn btn-primary" disabled={saving}>
                    {saving ? 'Đang lưu...' : 'Lưu thay đổi'}
                  </button>
                </div>
              </form>
            </div>
          </section>
        </div>
      )}

      {/* TAB 2: BẢO MẬT & ĐỔI MẬT KHẨU */}
      {activeTab === 'security' && (
        <section className="card" aria-labelledby="change-password-heading">
          <div className="card-header">
            <h2 id="change-password-heading" className="card-title">
              Đổi mật khẩu đăng nhập
            </h2>
            <span className="text-muted" style={{ fontSize: '12px' }}>
              Mật khẩu được mã hóa BCrypt trên máy chủ
            </span>
          </div>
          <div className="card-body">
            <form onSubmit={handleChangePassword} className="profile-password-form" noValidate>
              {passwordError && (
                <div className="eval-form-alert" role="alert">
                  {passwordError}
                </div>
              )}

              <div className="form-group mb-4">
                <label className="form-label" htmlFor="pw-current">
                  Mật khẩu hiện tại <span className="form-required">*</span>
                </label>
                <input
                  id="pw-current"
                  type="password"
                  className="form-input"
                  autoComplete="current-password"
                  placeholder="Nhập mật khẩu đang dùng"
                  value={passwordForm.currentPassword}
                  aria-required="true"
                  required
                  onChange={(e) => {
                    setPasswordForm((prev) => ({ ...prev, currentPassword: e.target.value }));
                    if (passwordError) setPasswordError('');
                  }}
                />
              </div>

              <div className="form-group mb-4">
                <label className="form-label" htmlFor="pw-new">
                  Mật khẩu mới <span className="form-required">*</span>
                </label>
                <input
                  id="pw-new"
                  type="password"
                  className="form-input"
                  autoComplete="new-password"
                  placeholder="Tối thiểu 6 ký tự, khác mật khẩu hiện tại"
                  value={passwordForm.newPassword}
                  aria-required="true"
                  required
                  onChange={(e) => {
                    setPasswordForm((prev) => ({ ...prev, newPassword: e.target.value }));
                    if (passwordError) setPasswordError('');
                  }}
                />
              </div>

              <div className="form-group mb-4">
                <label className="form-label" htmlFor="pw-confirm">
                  Xác nhận mật khẩu mới <span className="form-required">*</span>
                </label>
                <input
                  id="pw-confirm"
                  type="password"
                  className="form-input"
                  autoComplete="new-password"
                  placeholder="Nhập lại mật khẩu mới"
                  value={passwordForm.confirmPassword}
                  aria-required="true"
                  required
                  onChange={(e) => {
                    setPasswordForm((prev) => ({ ...prev, confirmPassword: e.target.value }));
                    if (passwordError) setPasswordError('');
                  }}
                />
              </div>

              <div className="profile-form-actions" style={{ justifyContent: 'flex-start' }}>
                <button type="submit" className="btn btn-primary" disabled={savingPassword}>
                  {savingPassword ? 'Đang cập nhật...' : 'Cập nhật mật khẩu'}
                </button>
              </div>
            </form>
          </div>
        </section>
      )}
    </div>
  );
}
