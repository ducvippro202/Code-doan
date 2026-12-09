import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { applicationApi, batchApi, positionApi } from '../../api/gimsApi';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { FileTextIcon } from '../../components/Icons';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';
import { formatDateVN, getSafeHttpUrl } from '../../utils/helpers';

export default function HoSoDangKyPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [activeBatch, setActiveBatch] = useState(null);
  const [application, setApplication] = useState(null);
  const [positionDetail, setPositionDetail] = useState(null);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');
  const [showRequirements, setShowRequirements] = useState(false);
  const [confirmCancelOpen, setConfirmCancelOpen] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const [batchData, myApp] = await Promise.all([
        batchApi.getActive().catch(() => null),
        applicationApi.getMy(),
      ]);
      setActiveBatch(batchData);
      setApplication(myApp || null);
      if (myApp?.positionId) {
        const pos = await positionApi.getById(myApp.positionId).catch(() => null);
        setPositionDetail(pos);
      } else {
        setPositionDetail(null);
      }
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCancel = async () => {
    try {
      await applicationApi.cancelMy();
      showToast('Đã hủy đăng ký vị trí thực tập', 'warning');
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể hủy đăng ký'), 'error');
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải hồ sơ đăng ký thực tập...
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

  const canCancel =
    Boolean(application) &&
    application.status !== 'APPROVED' &&
    (activeBatch?.status === 'OPEN' || application.status === 'REJECTED');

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

      {!application ? (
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
                  {application.positionTitle}
                </h2>
                <p className="position-meta">
                  {application.companyName} · {application.location}
                </p>
              </div>
              <StatusBadge
                domain="application"
                status={application.status}
                label={
                  application.status === 'PENDING'
                    ? 'Đã đăng ký (Chờ duyệt)'
                    : application.status === 'APPROVED'
                    ? 'Đã được doanh nghiệp duyệt'
                    : 'Bị từ chối — Chọn vị trí khác'
                }
              />
            </div>

            <div className="summary-info-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Đợt thực tập</span>
                <span className="detail-meta-value">
                  {application.batchShortName || activeBatch?.shortName || '—'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Hạn đăng ký</span>
                <span className="detail-meta-value">
                  {formatDateVN(application.batchRegEnd || activeBatch?.regEnd)}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Thời gian thực tập</span>
                <span className="detail-meta-value">{application.periodText || '—'}</span>
              </div>
            </div>

            <div className={`info-banner ${application.status === 'APPROVED' ? 'is-success' : ''}`} style={{ marginBottom: '16px' }}>
              <p className="info-banner-text">
                {application.status === 'APPROVED'
                  ? 'Hồ sơ của bạn đã được doanh nghiệp duyệt tiếp nhận. Bạn có thể chuyển sang mục Quá trình thực tập để xem nhiệm vụ được giao.'
                  : activeBatch?.status === 'OPEN'
                  ? `Bạn có thể hủy hoặc đổi vị trí đến hết ${formatDateVN(application.batchRegEnd || activeBatch?.regEnd)}. Sau khi Khoa đóng đợt, Doanh nghiệp sẽ duyệt danh sách sinh viên.`
                  : 'Đợt đăng ký đã đóng và đang chờ doanh nghiệp phê duyệt danh sách.'}
              </p>
            </div>

            <div className="position-actions">
              {positionDetail && (
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setShowRequirements((prev) => !prev)}
                >
                  {showRequirements ? 'Ẩn yêu cầu vị trí' : 'Xem yêu cầu vị trí'}
                </button>
              )}
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => navigate('/sinhvien/qua-trinh-thuc-tap')}
              >
                Sang quá trình thực tập →
              </button>
              {canCancel && (
                <button
                  type="button"
                  className="btn btn-danger-outline"
                  onClick={() => setConfirmCancelOpen(true)}
                >
                  Hủy đăng ký
                </button>
              )}
            </div>

            {showRequirements && positionDetail && (
              <div className="mt-6">
                <div className="detail-meta-grid">
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Doanh nghiệp</span>
                    <span className="detail-meta-value">{positionDetail.companyName}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Địa điểm</span>
                    <span className="detail-meta-value">{positionDetail.location}</span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Thời gian</span>
                    <span className="detail-meta-value">
                      {positionDetail.duration}
                      {positionDetail.periodText ? ` (${positionDetail.periodText})` : ''}
                    </span>
                  </div>
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Người hướng dẫn</span>
                    <span className="detail-meta-value">{positionDetail.mentorName || '—'}</span>
                  </div>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Mô tả công việc</div>
                  <p className="text-secondary">{positionDetail.description}</p>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Nhiệm vụ chính</div>
                  <ul className="detail-list">
                    {(positionDetail.responsibilities || []).map((item, idx) => (
                      <li key={idx}>{item}</li>
                    ))}
                  </ul>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
                  <ul className="detail-list">
                    {(positionDetail.requirements || []).map((item, idx) => (
                      <li key={idx}>{item}</li>
                    ))}
                  </ul>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Kỹ năng liên quan</div>
                  <div className="skill-tags">
                    {(positionDetail.skills || []).map((skill) => (
                      <span key={skill} className="skill-tag">
                        {skill}
                      </span>
                    ))}
                  </div>
                </div>

                <div className="detail-section">
                  <div className="detail-section-title">Thông tin liên hệ doanh nghiệp</div>
                  <div className="detail-meta-grid" style={{ marginTop: 0 }}>
                    <div className="detail-meta-item">
                      <span className="detail-meta-label">Địa chỉ đơn vị</span>
                      <span className="detail-meta-value">
                        {positionDetail.companyAddress || positionDetail.location || '—'}
                      </span>
                    </div>
                    <div className="detail-meta-item">
                      <span className="detail-meta-label">Người đại diện</span>
                      <span className="detail-meta-value">
                        {positionDetail.companyRepresentative || positionDetail.mentorName || '—'}
                      </span>
                    </div>
                    <div className="detail-meta-item">
                      <span className="detail-meta-label">Email tuyển dụng</span>
                      <span className="detail-meta-value">
                        {positionDetail.companyContactEmail || '—'}
                      </span>
                    </div>
                    <div className="detail-meta-item">
                      <span className="detail-meta-label">Số điện thoại</span>
                      <span className="detail-meta-value">
                        {positionDetail.companyPhone || '—'}
                      </span>
                    </div>
                    {getSafeHttpUrl(positionDetail.companyWebsite) && (
                      <div className="detail-meta-item">
                        <span className="detail-meta-label">Trang web doanh nghiệp</span>
                        <span className="detail-meta-value">
                          <a
                            href={getSafeHttpUrl(positionDetail.companyWebsite)}
                            target="_blank"
                            rel="noopener noreferrer"
                          >
                            {positionDetail.companyWebsite}
                          </a>
                        </span>
                      </div>
                    )}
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
        onConfirm={handleCancel}
        title="Hủy đăng ký vị trí thực tập?"
        description="Bạn có chắc muốn hủy đăng ký vị trí hiện tại? Bạn có thể chọn đăng ký vị trí khác tại trang Tìm vị trí thực tập."
        confirmLabel="Xác nhận hủy"
      />
    </div>
  );
}
