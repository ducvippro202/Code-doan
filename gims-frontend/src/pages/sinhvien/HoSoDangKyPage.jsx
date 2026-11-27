import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { FileTextIcon } from '../../components/Icons';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

export default function HoSoDangKyPage() {
  const { batches, positions, students, cancelRegistration } = useAppState();
  const navigate = useNavigate();

  const [showRequirements, setShowRequirements] = useState(false);
  const [confirmCancelOpen, setConfirmCancelOpen] = useState(false);

  const activeBatch = batches[0];
  const me = students.find((s) => s.id === 'sv-1');
  const registeredPos = me?.positionId
    ? positions.find((p) => p.id === me.positionId)
    : null;

  const approvalBadgeMap = {
    pending: { label: 'Đã đăng ký (Chờ duyệt)', tone: 'info' },
    approved: { label: 'Đã được doanh nghiệp duyệt', tone: 'success' },
    rejected: { label: 'Bị từ chối — Chọn vị trí khác', tone: 'error' },
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Hồ sơ đăng ký</h1>
          <p className="page-subtitle">
            Mỗi sinh viên chỉ được đăng ký một vị trí thực tập trong mỗi đợt
          </p>
        </div>
      </div>

      {!registeredPos ? (
        <EmptyState
          icon={<FileTextIcon size={22} />}
          title="Bạn chưa đăng ký vị trí thực tập nào"
          description="Hãy vào danh sách vị trí tuyển dụng để tìm kiếm và đăng ký vị trí phù hợp với chuyên ngành của bạn."
          action={
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => navigate('/sinhvien/tim-vi-tri-thuc-tap')}
            >
              Tìm vị trí thực tập
            </button>
          }
        />
      ) : (
        <div className="card">
          <div className="card-body">
            <div className="position-card-top">
              <div>
                <h2 className="position-title" style={{ fontSize: '18px' }}>
                  {registeredPos.title}
                </h2>
                <p className="position-meta">
                  {registeredPos.company} · {registeredPos.location}
                </p>
              </div>
              <StatusBadge
                label={approvalBadgeMap[me.approvalStatus]?.label || 'Đã đăng ký'}
                tone={approvalBadgeMap[me.approvalStatus]?.tone || 'success'}
              />
            </div>

            <div className="summary-info-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Đợt thực tập</span>
                <span className="detail-meta-value">{activeBatch?.shortName || 'HK II, 2025–2026'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Hạn đăng ký</span>
                <span className="detail-meta-value">{activeBatch?.regEnd || '15/01/2026'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Thời gian thực tập</span>
                <span className="detail-meta-value">{registeredPos.period}</span>
              </div>
            </div>

            <div className="info-banner" style={{ marginBottom: '16px' }}>
              <p className="info-banner-text">
                Bạn có thể hủy hoặc đổi vị trí đến hết{' '}
                <strong>{activeBatch?.regEnd || '15/01/2026'}</strong>. Sau hạn này Khoa và Doanh
                nghiệp sẽ duyệt danh sách sinh viên thực tập.
              </p>
            </div>

            <div className="position-actions">
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setShowRequirements((prev) => !prev)}
              >
                {showRequirements ? 'Ẩn yêu cầu vị trí' : 'Xem yêu cầu vị trí'}
              </button>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => navigate('/sinhvien/tim-vi-tri-thuc-tap')}
              >
                Đổi vị trí
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => navigate('/sinhvien/qua-trinh-thuc-tap')}
              >
                Sang quá trình thực tập →
              </button>
              <button
                type="button"
                className="btn btn-danger-outline"
                onClick={() => setConfirmCancelOpen(true)}
              >
                Hủy đăng ký
              </button>
            </div>

            {showRequirements && (
              <div className="mt-6">
                <div className="detail-meta-grid">
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Doanh nghiệp</span>
                    <span className="detail-meta-value">{registeredPos.company}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Địa điểm</span>
                    <span className="detail-meta-value">{registeredPos.location}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Thời gian</span>
                    <span className="detail-meta-value">
                      {registeredPos.duration} ({registeredPos.period})
                    </span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Người hướng dẫn</span>
                    <span className="detail-meta-value">{registeredPos.mentor}</span>
                  </div>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Mô tả công việc</div>
                  <p className="text-secondary">{registeredPos.description}</p>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Nhiệm vụ chính</div>
                  <ul className="detail-list">
                    {registeredPos.responsibilities.map((item, idx) => (
                      <li key={idx}>{item}</li>
                    ))}
                  </ul>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
                  <ul className="detail-list">
                    {registeredPos.requirements.map((item, idx) => (
                      <li key={idx}>{item}</li>
                    ))}
                  </ul>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Kỹ năng liên quan</div>
                  <div className="skill-tags">
                    {registeredPos.skills.map((skill) => (
                      <span key={skill} className="skill-tag">
                        {skill}
                      </span>
                    ))}
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={confirmCancelOpen}
        onClose={() => setConfirmCancelOpen(false)}
        onConfirm={cancelRegistration}
        title="Hủy đăng ký vị trí thực tập?"
        description="Bạn có chắc muốn hủy đăng ký vị trí hiện tại? Bạn có thể chọn đăng ký vị trí khác tại trang Tìm vị trí thực tập."
        confirmLabel="Xác nhận hủy"
      />
    </div>
  );
}
