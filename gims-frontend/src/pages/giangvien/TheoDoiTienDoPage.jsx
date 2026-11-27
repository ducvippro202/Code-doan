import React from 'react';
import { useNavigate } from 'react-router-dom';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

export default function TheoDoiTienDoPage() {
  const { students } = useAppState();
  const navigate = useNavigate();

  const averageProgress = Math.round(
    students.reduce((sum, sv) => sum + sv.progress, 0) / Math.max(1, students.length)
  );

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Theo dõi tiến độ</h1>
          <p className="page-subtitle">
            Giám sát quá trình thực tập của toàn bộ sinh viên
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => navigate('/giangvien/cham-diem')}
          >
            Đi tới Chấm điểm →
          </button>
        </div>
      </div>

      <div className="card mb-6">
        <div className="card-body">
          <div className="bar-stat-head mb-4" style={{ marginBottom: '8px' }}>
            <span className="font-semibold text-primary">Tiến độ trung bình toàn khóa</span>
            <span className="font-semibold text-primary" style={{ fontSize: '18px' }}>
              {averageProgress}%
            </span>
          </div>
          <div className="progress-track" style={{ height: '10px' }}>
            <div className="progress-fill" style={{ width: `${averageProgress}%` }} />
          </div>
        </div>
      </div>

      <div className="positions-stack">
        {students.map((sv) => (
          <div key={sv.id} className="student-row-card">
            <div className="student-row-main">
              <div className="avatar-circle">{sv.avatar}</div>
              <div>
                <div className="position-title-row">
                  <span className="font-semibold text-primary">{sv.name}</span>
                  <span className="text-muted" style={{ fontSize: '12px' }}>
                    {sv.mssv}
                  </span>
                  {sv.internStatus === 'Cần theo dõi' && (
                    <StatusBadge label="Chú ý" tone="warning" />
                  )}
                </div>
                <div className="text-muted" style={{ fontSize: '13px', marginTop: '2px' }}>
                  {sv.companyShort || 'Chưa có'} — {sv.positionShort}
                </div>
              </div>
            </div>

            <div className="student-row-progress">
              <div className="bar-stat-head" style={{ fontSize: '12px' }}>
                <span className="text-muted">Tiến độ</span>
                <span className="font-semibold text-primary">{sv.progress}%</span>
              </div>
              <div className="progress-track">
                <div
                  className={`progress-fill ${
                    sv.progress < 30 ? 'is-low' : sv.progress >= 60 ? 'is-high' : ''
                  }`}
                  style={{ width: `${sv.progress}%` }}
                />
              </div>
            </div>

            <div className="student-row-scores">
              <div className="score-mini">
                <div className="score-mini-label">Điểm DN</div>
                <div className="score-mini-val">
                  {sv.companyScore !== null ? sv.companyScore : '—'}
                </div>
              </div>
              <div className="score-mini">
                <div className="score-mini-label">Điểm GV</div>
                <div className="score-mini-val">
                  {sv.lecturerScore !== null ? sv.lecturerScore : '—'}
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
