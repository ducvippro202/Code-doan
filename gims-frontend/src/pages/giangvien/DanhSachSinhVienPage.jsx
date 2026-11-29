import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { majorApi, studentApi } from '../../api/gimsApi';
import StatusBadge from '../../components/StatusBadge';

export default function DanhSachSinhVienPage() {
  const navigate = useNavigate();

  const [students, setStudents] = useState([]);
  const [majors, setMajors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const [search, setSearch] = useState('');
  const [majorFilter, setMajorFilter] = useState('ALL');

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const [svList, majorList] = await Promise.all([
        studentApi.getAll(),
        majorApi.getAll(),
      ]);
      setStudents(Array.isArray(svList) ? svList : []);
      setMajors(Array.isArray(majorList) ? majorList : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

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
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
