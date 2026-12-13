import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { positionApi } from '../../api/gimsApi';
import EmptyState from '../../components/EmptyState';
import { CheckCircleIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';
import { formatDateVN } from '../../utils/helpers';

export default function DuyetViTriTuyenDungPage() {
  const { showToast } = useToast();

  const [positions, setPositions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');
  const [activeTab, setActiveTab] = useState('PENDING');
  const [busyId, setBusyId] = useState(null);

  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectReason, setRejectReason] = useState('');

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const list = await positionApi.getForFaculty('ALL');
      setPositions(Array.isArray(list) ? list : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const counts = useMemo(
    () => ({
      PENDING: positions.filter((p) => p.status === 'PENDING').length,
      APPROVED: positions.filter((p) => p.status === 'APPROVED').length,
      REJECTED: positions.filter((p) => p.status === 'REJECTED').length,
      ALL: positions.length,
    }),
    [positions]
  );

  const visiblePositions = useMemo(() => {
    if (activeTab === 'ALL') return positions;
    return positions.filter((p) => p.status === activeTab);
  }, [positions, activeTab]);

  const handleApprove = async (pos) => {
    setBusyId(pos.id);
    try {
      await positionApi.approve(pos.id);
      showToast(`Đã duyệt vị trí "${pos.title}" — hiện đã hiển thị cho sinh viên`, 'success');
      window.dispatchEvent(new Event('gims:refresh-badges'));
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể duyệt vị trí'), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleConfirmReject = async (event) => {
    event.preventDefault();
    if (!rejectTarget) return;
    setBusyId(rejectTarget.id);
    try {
      await positionApi.reject(rejectTarget.id, rejectReason.trim());
      showToast(`Đã từ chối vị trí "${rejectTarget.title}"`, 'warning');
      setRejectTarget(null);
      setRejectReason('');
      window.dispatchEvent(new Event('gims:refresh-badges'));
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể từ chối vị trí'), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const tabs = [
    { key: 'PENDING', label: 'Chờ duyệt', count: counts.PENDING },
    { key: 'APPROVED', label: 'Đã duyệt', count: counts.APPROVED },
    { key: 'REJECTED', label: 'Đã từ chối', count: counts.REJECTED },
    { key: 'ALL', label: 'Tất cả', count: counts.ALL },
  ];

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách vị trí tuyển dụng...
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
          <h1 className="page-title">Duyệt vị trí tuyển dụng</h1>
          <p className="page-subtitle">
            Vị trí do doanh nghiệp đăng chỉ hiển thị cho sinh viên sau khi Khoa duyệt
          </p>
        </div>
      </div>

      <div className="page-tabs" role="tablist" aria-label="Trạng thái duyệt vị trí">
        {tabs.map((tab) => (
          <button
            key={tab.key}
            type="button"
            role="tab"
            aria-selected={activeTab === tab.key}
            className={`page-tab ${activeTab === tab.key ? 'active' : ''}`}
            onClick={() => setActiveTab(tab.key)}
          >
            <span>{tab.label}</span>
            <span className="page-tab-count">{tab.count}</span>
          </button>
        ))}
      </div>

      {visiblePositions.length === 0 ? (
        <EmptyState
          icon={<CheckCircleIcon size={22} />}
          title="Không có vị trí nào trong mục này"
          description="Khi doanh nghiệp gửi vị trí tuyển dụng mới để Khoa phê duyệt, danh sách sẽ hiển thị tại đây."
        />
      ) : (
        <div className="positions-stack">
          {visiblePositions.map((pos) => (
            <article key={pos.id} className="position-card">
              <div className="position-card-top">
                <div>
                  <div className="position-title-row">
                    <h2 className="position-title">{pos.title}</h2>
                    <StatusBadge domain="positionFaculty" status={pos.status} />
                  </div>
                  <p className="position-meta">
                    {pos.companyName} · {pos.location}
                  </p>
                </div>

                <div className="position-actions">
                  {pos.status !== 'APPROVED' && (
                    <button
                      type="button"
                      className="btn btn-success btn-sm"
                      disabled={busyId === pos.id}
                      onClick={() => handleApprove(pos)}
                    >
                      Duyệt
                    </button>
                  )}
                  {pos.status !== 'REJECTED' && (
                    <button
                      type="button"
                      className="btn btn-danger-outline btn-sm"
                      disabled={busyId === pos.id}
                      onClick={() => {
                        setRejectTarget(pos);
                        setRejectReason(pos.rejectionReason || '');
                      }}
                    >
                      Từ chối
                    </button>
                  )}
                </div>
              </div>

              {pos.status === 'REJECTED' && pos.rejectionReason && (
                <div className="eval-form-alert mt-4" style={{ marginBottom: 0 }}>
                  <strong>Lý do từ chối:</strong> {pos.rejectionReason}
                </div>
              )}

              <div className="detail-meta-grid">
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Lĩnh vực</span>
                  <span className="detail-meta-value">{pos.fieldName || 'Công nghệ thông tin'}</span>
                </div>
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Chỉ tiêu</span>
                  <span className="detail-meta-value">{pos.quota}</span>
                </div>
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Thời gian</span>
                  <span className="detail-meta-value">{pos.duration}</span>
                </div>
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Người hướng dẫn</span>
                  <span className="detail-meta-value">{pos.mentorName || '—'}</span>
                </div>
              </div>

              <p className="text-secondary" style={{ fontSize: '13px' }}>
                {pos.description}
              </p>

              <div className="detail-section">
                <div className="detail-section-title">Nhiệm vụ chính</div>
                <ul className="detail-list">
                  {(pos.responsibilities || []).map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              </div>

              <div className="detail-section">
                <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
                <ul className="detail-list">
                  {(pos.requirements || []).map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              </div>

              <div className="position-footer">
                <span className="text-muted" style={{ fontSize: '12px' }}>
                  Doanh nghiệp gửi ngày {formatDateVN(pos.submittedDate)}
                </span>
                <div className="skill-tags">
                  {(pos.skills || []).map((skill) => (
                    <span key={skill} className="skill-tag">
                      {skill}
                    </span>
                  ))}
                </div>
              </div>
            </article>
          ))}
        </div>
      )}

      {/* Modal nhập lý do từ chối */}
      <Modal
        isOpen={Boolean(rejectTarget)}
        onClose={() => setRejectTarget(null)}
        title={`Từ chối vị trí: ${rejectTarget?.title || ''}`}
        size="sm"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setRejectTarget(null)}
            >
              Hủy
            </button>
            <button
              type="submit"
              form="reject-position-form"
              className="btn btn-danger"
              disabled={busyId === rejectTarget?.id}
            >
              Xác nhận từ chối
            </button>
          </>
        }
      >
        <form id="reject-position-form" onSubmit={handleConfirmReject}>
          <div className="form-group">
            <label className="form-label" htmlFor="reject-reason-input">
              Lý do từ chối (gửi tới doanh nghiệp)
            </label>
            <textarea
              id="reject-reason-input"
              className="form-textarea"
              placeholder="Ví dụ: Cần bổ sung rõ mô tả nhiệm vụ và người hướng dẫn..."
              value={rejectReason}
              onChange={(e) => setRejectReason(e.target.value)}
            />
          </div>
        </form>
      </Modal>
    </div>
  );
}
