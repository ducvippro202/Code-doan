import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { companyApi } from '../../api/gimsApi';
import EmptyState from '../../components/EmptyState';
import { UsersIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';

export default function SinhVienThucTapPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [interns, setInterns] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');
  const [detailStudent, setDetailStudent] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const list = await companyApi.getMyInterns();
      setInterns(Array.isArray(list) ? list : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCopyEmail = async (email) => {
    if (!email) {
      showToast('Sinh viên chưa cập nhật địa chỉ email', 'warning');
      return;
    }
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(email);
      }
      showToast(`Đã sao chép địa chỉ email: ${email}`, 'info');
    } catch {
      showToast(`Email sinh viên: ${email}`, 'info');
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách sinh viên thực tập...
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
          <h1 className="page-title">Sinh viên thực tập</h1>
          <p className="page-subtitle">
            {interns.length} sinh viên đang thực tập tại doanh nghiệp
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => navigate('/doanhnghiep/giao-nhiem-vu')}
          >
            Giao nhiệm vụ
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => navigate('/doanhnghiep/danh-gia-sinh-vien')}
          >
            Đánh giá sinh viên
          </button>
        </div>
      </div>

      {interns.length === 0 ? (
        <EmptyState
          icon={<UsersIcon size={22} />}
          title="Chưa có sinh viên thực tập tại doanh nghiệp"
          description="Danh sách sinh viên đăng ký và được tiếp nhận sẽ tự động hiển thị tại đây."
        />
      ) : (
        <div className="positions-stack">
          {interns.map((sv) => (
            <div key={sv.id} className="student-row-card">
              <div className="student-row-main">
                <div className="avatar-circle">{sv.avatarLetter || sv.name?.charAt(0) || 'S'}</div>
                <div>
                  <div className="position-title-row">
                    <span className="font-semibold text-primary">{sv.name}</span>
                    <span className="text-muted" style={{ fontSize: '12px' }}>
                      {sv.studentCode}
                    </span>
                    {sv.internStatus === 'NEEDS_ATTENTION' && (
                      <StatusBadge domain="intern" status="NEEDS_ATTENTION" label="Cần chú ý" />
                    )}
                  </div>
                  <div className="text-muted" style={{ fontSize: '13px', marginTop: '2px' }}>
                    {sv.majorName} — {sv.positionTitle || 'Chưa phân vị trí'}
                  </div>
                </div>
              </div>

              <div className="student-row-progress">
                <div className="bar-stat-head" style={{ fontSize: '12px' }}>
                  <span className="font-semibold text-primary">{sv.progressPercent}%</span>
                  <span className="text-muted">
                    {sv.submittedTasks}/{sv.totalTasks} nhiệm vụ
                  </span>
                </div>
                <div className="progress-track">
                  <div
                    className={`progress-fill ${
                      sv.progressPercent < 30 ? 'is-low' : sv.progressPercent >= 50 ? 'is-high' : ''
                    }`}
                    style={{ width: `${sv.progressPercent}%` }}
                  />
                </div>
              </div>

              <div className="position-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => handleCopyEmail(sv.email)}
                >
                  Email
                </button>
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => setDetailStudent(sv)}
                >
                  Chi tiết
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal
        isOpen={Boolean(detailStudent)}
        onClose={() => setDetailStudent(null)}
        title={`Hồ sơ sinh viên: ${detailStudent?.name || ''}`}
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setDetailStudent(null)}
            >
              Đóng
            </button>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => {
                setDetailStudent(null);
                navigate('/doanhnghiep/danh-gia-sinh-vien');
              }}
            >
              Chuyển sang chấm điểm
            </button>
          </>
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
                <span className="detail-meta-label">Chuyên ngành</span>
                <span className="detail-meta-value">{detailStudent.majorName}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Email</span>
                <span className="detail-meta-value">{detailStudent.email || '—'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">GPA</span>
                <span className="detail-meta-value">{detailStudent.gpa ?? '—'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Tiến độ hoàn thành</span>
                <span className="detail-meta-value">
                  {detailStudent.progressPercent}% ({detailStudent.submittedTasks}/
                  {detailStudent.totalTasks} nhiệm vụ)
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Điểm doanh nghiệp</span>
                <span className="detail-meta-value">
                  {detailStudent.companyScore !== null && detailStudent.companyScore !== undefined
                    ? `${detailStudent.companyScore}/10`
                    : 'Chưa chấm'}
                </span>
              </div>
            </div>

            {detailStudent.companyComment && (
              <div className="detail-section">
                <div className="detail-section-title">Nhận xét hiện tại</div>
                <p className="text-secondary">{detailStudent.companyComment}</p>
              </div>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}
