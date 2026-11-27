import React, { useMemo, useState } from 'react';
import EmptyState from '../../components/EmptyState';
import { CheckCircleIcon } from '../../components/Icons';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

export default function DuyetViTriTuyenDungPage() {
  const { positions, updatePositionStatus } = useAppState();
  const [activeTab, setActiveTab] = useState('pending');

  // Loại bỏ bản nháp nội bộ của DN (chỉ hiện các vị trí DN đã gửi Khoa)
  const submittedPositions = useMemo(
    () => positions.filter((p) => p.status !== 'draft'),
    [positions]
  );

  const counts = useMemo(
    () => ({
      pending: submittedPositions.filter((p) => p.status === 'pending').length,
      approved: submittedPositions.filter((p) => p.status === 'approved').length,
      rejected: submittedPositions.filter((p) => p.status === 'rejected').length,
      all: submittedPositions.length,
    }),
    [submittedPositions]
  );

  const visiblePositions = useMemo(() => {
    if (activeTab === 'all') return submittedPositions;
    return submittedPositions.filter((p) => p.status === activeTab);
  }, [submittedPositions, activeTab]);

  const tabs = [
    { key: 'pending', label: 'Chờ duyệt', count: counts.pending },
    { key: 'approved', label: 'Đã duyệt', count: counts.approved },
    { key: 'rejected', label: 'Đã từ chối', count: counts.rejected },
    { key: 'all', label: 'Tất cả', count: counts.all },
  ];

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
                    <StatusBadge
                      status={pos.status}
                      label={
                        pos.status === 'approved'
                          ? 'Đã duyệt'
                          : pos.status === 'pending'
                          ? 'Chờ duyệt'
                          : pos.status === 'rejected'
                          ? 'Đã từ chối'
                          : 'Đã đóng'
                      }
                    />
                  </div>
                  <p className="position-meta">
                    {pos.company} · {pos.location}
                  </p>
                </div>

                <div className="position-actions">
                  {pos.status !== 'approved' && (
                    <button
                      type="button"
                      className="btn btn-success btn-sm"
                      onClick={() =>
                        updatePositionStatus(
                          pos.id,
                          'approved',
                          `Đã duyệt vị trí "${pos.title}" — hiện đã hiển thị cho sinh viên`
                        )
                      }
                    >
                      Duyệt
                    </button>
                  )}
                  {pos.status !== 'rejected' && (
                    <button
                      type="button"
                      className="btn btn-danger-outline btn-sm"
                      onClick={() =>
                        updatePositionStatus(
                          pos.id,
                          'rejected',
                          `Đã từ chối vị trí "${pos.title}"`
                        )
                      }
                    >
                      Từ chối
                    </button>
                  )}
                </div>
              </div>

              <div className="detail-meta-grid">
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Lĩnh vực</span>
                  <span className="detail-meta-value">{pos.major}</span>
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
                  <span className="detail-meta-value">{pos.mentor}</span>
                </div>
              </div>

              <p className="text-secondary" style={{ fontSize: '13px' }}>
                {pos.description}
              </p>

              <div className="detail-section">
                <div className="detail-section-title">Nhiệm vụ chính</div>
                <ul className="detail-list">
                  {pos.responsibilities.map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              </div>

              <div className="detail-section">
                <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
                <ul className="detail-list">
                  {pos.requirements.map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              </div>

              <div className="position-footer">
                <span className="text-muted" style={{ fontSize: '12px' }}>
                  Doanh nghiệp gửi ngày {pos.submittedDate}
                </span>
                <div className="skill-tags">
                  {pos.skills.map((skill) => (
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
    </div>
  );
}
