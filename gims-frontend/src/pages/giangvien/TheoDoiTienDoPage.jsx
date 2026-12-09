import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { studentApi } from '../../api/gimsApi';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';

export default function TheoDoiTienDoPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [students, setStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');
  const [updatingId, setUpdatingId] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const list = await studentApi.getAll();
      setStudents(Array.isArray(list) ? list : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleToggleAttention = async (sv) => {
    const nextStatus = sv.internStatus === 'NEEDS_ATTENTION' ? 'IN_PROGRESS' : 'NEEDS_ATTENTION';
    setUpdatingId(sv.id);
    try {
      const updated = await studentApi.updateInternStatus(sv.id, nextStatus);
      setStudents((prev) => prev.map((item) => (item.id === sv.id ? updated : item)));
      showToast(
        nextStatus === 'NEEDS_ATTENTION'
          ? `Đã gắn cờ Cần theo dõi cho ${sv.name}`
          : `Đã bỏ cờ theo dõi cho ${sv.name}`,
        'info'
      );
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể cập nhật trạng thái sinh viên'), 'error');
    } finally {
      setUpdatingId(null);
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải dữ liệu tiến độ thực tập...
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

  const averageProgress = Math.round(
    students.reduce((sum, sv) => sum + (sv.progressPercent || 0), 0) / Math.max(1, students.length)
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
              <div className="avatar-circle">{sv.avatarLetter || sv.name?.charAt(0) || 'S'}</div>
              <div>
                <div className="position-title-row">
                  <span className="font-semibold text-primary">{sv.name}</span>
                  <span className="text-muted" style={{ fontSize: '12px' }}>
                    {sv.studentCode}
                  </span>
                  <StatusBadge domain="intern" status={sv.internStatus} />
                </div>
                <div className="text-muted" style={{ fontSize: '13px', marginTop: '2px' }}>
                  {sv.companyShortName || 'Chưa có'} — {sv.positionTitle || 'Chưa đăng ký'}
                  {sv.lecturerName ? ` · GVHD: ${sv.lecturerName}` : ''}
                </div>
              </div>
            </div>

            <div className="student-row-progress">
              <div className="bar-stat-head" style={{ fontSize: '12px' }}>
                <span className="text-muted">
                  Tiến độ ({sv.submittedTasks}/{sv.totalTasks} nhiệm vụ)
                </span>
                <span className="font-semibold text-primary">{sv.progressPercent}%</span>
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
            </div>

            <div className="student-row-scores">
              <div className="score-mini">
                <div className="score-mini-label">Điểm DN</div>
                <div className="score-mini-val">
                  {sv.companyScore !== null && sv.companyScore !== undefined
                    ? sv.companyScore
                    : '—'}
                </div>
              </div>
              <div className="score-mini">
                <div className="score-mini-label">Điểm GV</div>
                <div className="score-mini-val">
                  {sv.lecturerScore !== null && sv.lecturerScore !== undefined
                    ? sv.lecturerScore
                    : '—'}
                </div>
              </div>
              {sv.internStatus !== 'COMPLETED' && (
                <button
                  type="button"
                  className={`btn btn-sm ${
                    sv.internStatus === 'NEEDS_ATTENTION' ? 'btn-secondary' : 'btn-danger-outline'
                  }`}
                  disabled={updatingId === sv.id}
                  onClick={() => handleToggleAttention(sv)}
                >
                  {sv.internStatus === 'NEEDS_ATTENTION' ? 'Bỏ theo dõi' : 'Cần theo dõi'}
                </button>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
