import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { applicationApi, majorApi, studentApi } from '../../api/gimsApi';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';

export default function DanhSachSinhVienPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [students, setStudents] = useState([]);
  const [majors, setMajors] = useState([]);
  const [lecturers, setLecturers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const [search, setSearch] = useState('');
  const [majorFilter, setMajorFilter] = useState('ALL');
  const [detailStudent, setDetailStudent] = useState(null);
  const [selectedLecturerId, setSelectedLecturerId] = useState('');
  const [selectedInternStatus, setSelectedInternStatus] = useState('');
  const [savingDetail, setSavingDetail] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const [svList, majorList, lecturerList] = await Promise.all([
        studentApi.getAll(),
        majorApi.getAll(),
        studentApi.getLecturers().catch(() => []),
      ]);
      const safeSv = Array.isArray(svList) ? svList : [];
      setStudents(safeSv);
      setMajors(Array.isArray(majorList) ? majorList : []);
      setLecturers(Array.isArray(lecturerList) ? lecturerList : []);
      setDetailStudent((prev) => (prev ? safeSv.find((s) => s.id === prev.id) || null : null));
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  const openDetailModal = (sv) => {
    setDetailStudent(sv);
    setSelectedLecturerId(sv.lecturerId ? String(sv.lecturerId) : '');
    setSelectedInternStatus(sv.internStatus || 'NOT_STARTED');
  };

  const handleSaveAssignment = async () => {
    if (!detailStudent?.applicationId || !selectedLecturerId) return;
    setSavingDetail(true);
    try {
      await applicationApi.assignLecturer(detailStudent.applicationId, Number(selectedLecturerId));
      showToast(`Đã cập nhật giảng viên hướng dẫn cho ${detailStudent.name}`, 'success');
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể phân công giảng viên hướng dẫn'), 'error');
    } finally {
      setSavingDetail(false);
    }
  };

  const handleSaveInternStatus = async () => {
    if (!detailStudent || !selectedInternStatus) return;
    setSavingDetail(true);
    try {
      const updated = await studentApi.updateInternStatus(detailStudent.id, selectedInternStatus);
      setStudents((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
      setDetailStudent(updated);
      showToast(`Đã cập nhật trạng thái thực tập cho ${detailStudent.name}`, 'success');
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể cập nhật trạng thái thực tập'), 'error');
    } finally {
      setSavingDetail(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [loadData]);

  const stats = useMemo(() => {
    const total = students.length;
    const active = students.filter((s) => s.internStatus === 'IN_PROGRESS').length;
    const attention = students.filter((s) => s.internStatus === 'NEEDS_ATTENTION').length;
    const graded = students.filter(
      (s) => s.lecturerScore !== null && s.lecturerScore !== undefined
    ).length;
    return { total, active, attention, graded };
  }, [students]);

  const filteredStudents = useMemo(() => {
    const q = search.trim().toLowerCase();
    return students.filter((sv) => {
      const matchMajor = majorFilter === 'ALL' || String(sv.majorId) === majorFilter;
      const matchSearch =
        !q ||
        (sv.name || '').toLowerCase().includes(q) ||
        (sv.studentCode || '').toLowerCase().includes(q) ||
        (sv.companyShortName || '').toLowerCase().includes(q);
      return matchMajor && matchSearch;
    });
  }, [students, search, majorFilter]);

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách sinh viên...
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

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Danh sách sinh viên</h1>
          <p className="page-subtitle">
            Tổng quan {stats.total} sinh viên thực tập tốt nghiệp
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => navigate('/giangvien/theo-doi-tien-do')}
          >
            Theo dõi tiến độ
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => navigate('/giangvien/cham-diem')}
          >
            Chấm điểm sinh viên
          </button>
        </div>
      </div>

      <div className="metrics-grid">
        <div className="metric-card">
          <div className="metric-label">Tổng sinh viên</div>
          <div className="metric-value">{stats.total}</div>
        </div>
        <div className="metric-card">
          <div className="metric-label">Đang thực tập</div>
          <div className="metric-value text-primary">{stats.active}</div>
        </div>
        <div className="metric-card">
          <div className="metric-label">Cần theo dõi</div>
          <div className="metric-value text-warning">{stats.attention}</div>
        </div>
        <div className="metric-card">
          <div className="metric-label">Đã chấm điểm</div>
          <div className="metric-value text-success">{stats.graded}</div>
        </div>
      </div>

      <div className="filter-bar">
        <div className="search-controls" style={{ width: '100%' }}>
          <div className="search-input-wrap">
            <input
              type="search"
              className="form-input"
              placeholder="Tìm theo tên, MSSV hoặc doanh nghiệp..."
              aria-label="Tìm sinh viên theo tên hoặc MSSV"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <select
            className="form-select"
            style={{ width: '220px' }}
            aria-label="Lọc theo chuyên ngành"
            value={majorFilter}
            onChange={(e) => setMajorFilter(e.target.value)}
          >
            <option value="ALL">Tất cả chuyên ngành</option>
            {majors.map((m) => (
              <option key={m.id} value={String(m.id)}>
                {m.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="table-container">
        <table className="data-table">
          <thead>
            <tr>
              <th scope="col">Sinh viên</th>
              <th scope="col">Chuyên ngành</th>
              <th scope="col">Doanh nghiệp</th>
              <th scope="col">Tiến độ</th>
              <th scope="col">Trạng thái</th>
              <th scope="col">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {filteredStudents.map((sv) => (
              <tr key={sv.id}>
                <td>
                  <div className="font-semibold text-primary">{sv.name}</div>
                  <div className="text-muted" style={{ fontSize: '12px' }}>
                    {sv.studentCode}
                  </div>
                </td>
                <td>{sv.majorName}</td>
                <td>
                  <div className="font-semibold text-primary">
                    {sv.companyShortName || 'Chưa có'}
                  </div>
                  <div className="text-muted" style={{ fontSize: '12px' }}>
                    {sv.positionTitle || 'Chưa đăng ký'}
                  </div>
                </td>
                <td style={{ minWidth: '150px' }}>
                  <div className="bar-stat-head" style={{ fontSize: '12px', marginBottom: '4px' }}>
                    <span className="font-semibold">{sv.progressPercent}%</span>
                  </div>
                  <div className="progress-track">
                    <div
                      className={`progress-fill ${
                        sv.progressPercent < 30
                          ? 'is-low'
                          : sv.progressPercent >= 60
                          ? 'is-high'
                          : ''
                      }`}
                      style={{ width: `${sv.progressPercent}%` }}
                    />
                  </div>
                </td>
                <td>
                  <StatusBadge domain="intern" status={sv.internStatus} />
                </td>
                <td>
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => openDetailModal(sv)}
                  >
                    Chi tiết
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Modal Hồ sơ chi tiết sinh viên cho Giảng viên / Khoa */}
      <Modal
        isOpen={Boolean(detailStudent)}
        onClose={() => setDetailStudent(null)}
        title={`Hồ sơ sinh viên: ${detailStudent?.name || ''}`}
        footer={
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => setDetailStudent(null)}
          >
            Đóng
          </button>
        }
      >
        {detailStudent && (
          <div>
            <div className="detail-meta-grid" style={{ marginTop: 0 }}>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Mã sinh viên</span>
                <span className="detail-meta-value">{detailStudent.studentCode}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Lớp / Chuyên ngành</span>
                <span className="detail-meta-value">
                  {[detailStudent.className, detailStudent.majorName].filter(Boolean).join(' · ')}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Email liên hệ</span>
                <span className="detail-meta-value">{detailStudent.email || '—'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Số điện thoại</span>
                <span className="detail-meta-value">{detailStudent.phone || '—'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">GPA</span>
                <span className="detail-meta-value">
                  {detailStudent.gpa !== null && detailStudent.gpa !== undefined
                    ? `${detailStudent.gpa} / 4.00`
                    : '—'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Đơn vị thực tập</span>
                <span className="detail-meta-value">
                  {detailStudent.companyName || 'Chưa có'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Tiến độ báo cáo</span>
                <span className="detail-meta-value">
                  {detailStudent.progressPercent}% ({detailStudent.submittedTasks}/
                  {detailStudent.totalTasks} nhiệm vụ)
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Điểm DN / GV / Tổng kết</span>
                <span className="detail-meta-value">
                  {detailStudent.companyScore ?? '—'} / {detailStudent.lecturerScore ?? '—'} /{' '}
                  <strong>{detailStudent.finalScore ?? '—'}</strong>
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Giảng viên hướng dẫn</span>
                <span className="detail-meta-value">
                  {detailStudent.lecturerName || 'Chưa phân công'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Trạng thái hồ sơ ĐK</span>
                <span className="detail-meta-value">
                  <StatusBadge domain="application" status={detailStudent.approvalStatus} />
                </span>
              </div>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Điều phối trạng thái &amp; Phân công GVHD</div>
              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label" htmlFor="detail-intern-status">
                    Trạng thái thực tập
                  </label>
                  <div style={{ display: 'flex', gap: '8px' }}>
                    <select
                      id="detail-intern-status"
                      className="form-select"
                      value={selectedInternStatus}
                      onChange={(e) => setSelectedInternStatus(e.target.value)}
                    >
                      <option value="NOT_STARTED">Chưa bắt đầu</option>
                      <option value="IN_PROGRESS">Đang thực tập</option>
                      <option value="NEEDS_ATTENTION">Cần theo dõi</option>
                      <option value="COMPLETED">Hoàn thành</option>
                    </select>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      disabled={
                        savingDetail || selectedInternStatus === detailStudent.internStatus
                      }
                      onClick={handleSaveInternStatus}
                    >
                      Lưu
                    </button>
                  </div>
                </div>

                {detailStudent.applicationId && lecturers.length > 0 && (
                  <div className="form-group">
                    <label className="form-label" htmlFor="detail-lecturer-select">
                      Phân công GVHD
                    </label>
                    <div style={{ display: 'flex', gap: '8px' }}>
                      <select
                        id="detail-lecturer-select"
                        className="form-select"
                        value={selectedLecturerId}
                        onChange={(e) => setSelectedLecturerId(e.target.value)}
                      >
                        <option value="">-- Chọn giảng viên --</option>
                        {lecturers.map((lec) => (
                          <option key={lec.id} value={String(lec.id)}>
                            {lec.fullName} ({lec.lecturerCode})
                          </option>
                        ))}
                      </select>
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={
                          savingDetail ||
                          !selectedLecturerId ||
                          String(detailStudent.lecturerId || '') === selectedLecturerId
                        }
                        onClick={handleSaveAssignment}
                      >
                        Phân công
                      </button>
                    </div>
                  </div>
                )}
              </div>
            </div>

            {detailStudent.lecturerComment && (
              <div className="detail-section">
                <div className="detail-section-title">Nhận xét giảng viên</div>
                <p className="text-secondary">{detailStudent.lecturerComment}</p>
              </div>
            )}

            <div className="detail-section">
              <div className="detail-section-title">Kỹ năng chuyên môn</div>
              {detailStudent.skills && detailStudent.skills.length > 0 ? (
                <div className="skill-tags">
                  {detailStudent.skills.map((skill, idx) => (
                    <span key={`${skill}-${idx}`} className="skill-tag">
                      {skill}
                    </span>
                  ))}
                </div>
              ) : (
                <p className="text-muted">Sinh viên chưa cập nhật kỹ năng trong hồ sơ.</p>
              )}
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Định hướng thực tập</div>
              <p className="text-secondary">
                {detailStudent.bio || 'Sinh viên chưa cập nhật định hướng thực tập.'}
              </p>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
