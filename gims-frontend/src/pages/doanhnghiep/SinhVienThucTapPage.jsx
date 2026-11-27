import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

export default function SinhVienThucTapPage() {
  const { students, positions, showToast } = useAppState();
  const navigate = useNavigate();

  const [detailStudent, setDetailStudent] = useState(null);

  const companyInterns = students.filter(
    (s) => s.company === 'Viện Khoa học Thủy lợi Việt Nam' && s.approvalStatus !== 'rejected'
  );

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Sinh viên thực tập</h1>
          <p className="page-subtitle">
            {companyInterns.length} sinh viên đang thực tập tại doanh nghiệp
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

      <div className="positions-stack">
        {companyInterns.map((sv) => {
          const pos = positions.find((p) => p.id === sv.positionId);
          return (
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
                      <StatusBadge label="Cần chú ý" tone="warning" />
                    )}
                  </div>
                  <div className="text-muted" style={{ fontSize: '13px', marginTop: '2px' }}>
                    {sv.major} — {pos?.title || sv.positionShort}
                  </div>
                </div>
              </div>

              <div className="student-row-progress">
                <div className="bar-stat-head" style={{ fontSize: '12px' }}>
                  <span className="font-semibold text-primary">{sv.progress}%</span>
                  <span className="text-muted">
                    {sv.submittedTasks}/{sv.totalTasks} nhiệm vụ
                  </span>
                </div>
                <div className="progress-track">
                  <div
                    className={`progress-fill ${
                      sv.progress < 30 ? 'is-low' : sv.progress >= 50 ? 'is-high' : ''
                    }`}
                    style={{ width: `${sv.progress}%` }}
                  />
                </div>
              </div>

              <div className="position-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => showToast(`Đã sao chép địa chỉ email: ${sv.email}`, 'info')}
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
          );
        })}
      </div>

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
                <span className="detail-meta-value">{detailStudent.mssv}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Chuyên ngành</span>
                <span className="detail-meta-value">{detailStudent.major}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Email</span>
                <span className="detail-meta-value">{detailStudent.email}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">GPA</span>
                <span className="detail-meta-value">{detailStudent.gpa}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Tiến độ hoàn thành</span>
                <span className="detail-meta-value">
                  {detailStudent.progress}% ({detailStudent.submittedTasks}/
                  {detailStudent.totalTasks} nhiệm vụ)
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Điểm doanh nghiệp</span>
                <span className="detail-meta-value">
                  {detailStudent.companyScore !== null ? `${detailStudent.companyScore}/10` : 'Chưa chấm'}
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
