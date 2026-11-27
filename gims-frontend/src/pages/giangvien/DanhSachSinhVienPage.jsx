import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';
import { MAJOR_OPTIONS } from '../../data/mockData';

export default function DanhSachSinhVienPage() {
  const { students } = useAppState();
  const navigate = useNavigate();

  const [search, setSearch] = useState('');
  const [majorFilter, setMajorFilter] = useState('Tất cả chuyên ngành');

  const stats = useMemo(() => {
    const total = students.length;
    const active = students.filter((s) => s.internStatus === 'Đang thực tập').length;
    const attention = students.filter((s) => s.internStatus === 'Cần theo dõi').length;
    const graded = students.filter((s) => s.lecturerScore !== null).length;
    return { total, active, attention, graded };
  }, [students]);

  const filteredStudents = useMemo(() => {
    const q = search.trim().toLowerCase();
    return students.filter((sv) => {
      const matchMajor =
        majorFilter === 'Tất cả chuyên ngành' || sv.major === majorFilter;
      const matchSearch =
        !q ||
        sv.name.toLowerCase().includes(q) ||
        sv.mssv.toLowerCase().includes(q) ||
        (sv.companyShort || '').toLowerCase().includes(q);
      return matchMajor && matchSearch;
    });
  }, [students, search, majorFilter]);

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
              placeholder="Tìm theo tên hoặc MSSV..."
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
            {MAJOR_OPTIONS.map((m) => (
              <option key={m} value={m}>
                {m}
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
                    {sv.mssv}
                  </div>
                </td>
                <td>{sv.major}</td>
                <td>
                  <div className="font-semibold text-primary">
                    {sv.companyShort || 'Chưa có'}
                  </div>
                  <div className="text-muted" style={{ fontSize: '12px' }}>
                    {sv.positionShort}
                  </div>
                </td>
                <td style={{ minWidth: '150px' }}>
                  <div className="bar-stat-head" style={{ fontSize: '12px', marginBottom: '4px' }}>
                    <span className="font-semibold">{sv.progress}%</span>
                  </div>
                  <div className="progress-track">
                    <div
                      className={`progress-fill ${
                        sv.progress < 30 ? 'is-low' : sv.progress >= 60 ? 'is-high' : ''
                      }`}
                      style={{ width: `${sv.progress}%` }}
                    />
                  </div>
                </td>
                <td>
                  <StatusBadge status={sv.internStatus} />
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
