import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { SearchIcon } from '../../components/Icons';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';
import { FIELD_OPTIONS } from '../../data/mockData';

export default function TimViTriThucTapPage() {
  const { batches, positions, students, registerPosition, cancelRegistration } = useAppState();
  const navigate = useNavigate();

  const [selectedField, setSelectedField] = useState('Tất cả lĩnh vực');
  const [keyword, setKeyword] = useState('');
  const [detailPositionId, setDetailPositionId] = useState(null);
  const [confirmCancelOpen, setConfirmCancelOpen] = useState(false);

  const activeBatch = batches[0];
  const me = students.find((s) => s.id === 'sv-1');
  const registeredId = me?.positionId || null;

  const approvedPositions = useMemo(
    () => positions.filter((p) => p.status === 'approved'),
    [positions]
  );

  const filteredPositions = useMemo(() => {
    const q = keyword.trim().toLowerCase();
    return approvedPositions.filter((pos) => {
      const matchField = selectedField === 'Tất cả lĩnh vực' || pos.field === selectedField;
      const matchQuery =
        !q ||
        pos.title.toLowerCase().includes(q) ||
        pos.company.toLowerCase().includes(q) ||
        pos.skills.some((s) => s.toLowerCase().includes(q));
      return matchField && matchQuery;
    });
  }, [approvedPositions, selectedField, keyword]);

  const detailPosition = detailPositionId
    ? approvedPositions.find((p) => p.id === detailPositionId)
    : null;

  // Chế độ xem chi tiết một vị trí
  if (detailPosition) {
    const isThisRegistered = registeredId === detailPosition.id;
    const isOtherRegistered = registeredId && !isThisRegistered;

    return (
      <div>
        <div className="mb-4">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => setDetailPositionId(null)}
          >
            ← Quay lại danh sách
          </button>
        </div>

        <div className="card">
          <div className="card-body">
            <div className="position-card-top">
              <div>
                <h1 className="page-title" style={{ fontSize: '20px' }}>
                  {detailPosition.title}
                </h1>
                <p className="page-subtitle">
                  {detailPosition.major} · {detailPosition.field}
                </p>
              </div>
              <div className="position-actions">
                {isThisRegistered ? (
                  <>
                    <StatusBadge status="approved" label="Đã đăng ký" tone="success" />
                    <button
                      type="button"
                      className="btn btn-primary"
                      onClick={() => navigate('/sinhvien/ho-so-dang-ky')}
                    >
                      Xem hồ sơ đăng ký
                    </button>
                    <button
                      type="button"
                      className="btn btn-danger-outline"
                      onClick={() => setConfirmCancelOpen(true)}
                    >
                      Hủy đăng ký
                    </button>
                  </>
                ) : isOtherRegistered ? (
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={() => navigate('/sinhvien/ho-so-dang-ky')}
                  >
                    Đang đăng ký vị trí khác — Xem hồ sơ
                  </button>
                ) : (
                  <button
                    type="button"
                    className="btn btn-primary"
                    disabled={activeBatch?.status !== 'open'}
                    onClick={() => registerPosition(detailPosition.id)}
                  >
                    Đăng ký vị trí này
                  </button>
                )}
              </div>
            </div>

            <div className="detail-meta-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Doanh nghiệp</span>
                <span className="detail-meta-value">{detailPosition.company}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Địa điểm</span>
                <span className="detail-meta-value">{detailPosition.location}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Thời gian</span>
                <span className="detail-meta-value">
                  {detailPosition.duration} ({detailPosition.period})
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Người hướng dẫn</span>
                <span className="detail-meta-value">{detailPosition.mentor}</span>
              </div>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Mô tả công việc</div>
              <p className="text-secondary">{detailPosition.description}</p>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Nhiệm vụ chính</div>
              <ul className="detail-list">
                {detailPosition.responsibilities.map((item, idx) => (
                  <li key={idx}>{item}</li>
                ))}
              </ul>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
              <ul className="detail-list">
                {detailPosition.requirements.map((item, idx) => (
                  <li key={idx}>{item}</li>
                ))}
              </ul>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Kỹ năng liên quan</div>
              <div className="skill-tags">
                {detailPosition.skills.map((skill) => (
                  <span key={skill} className="skill-tag">
                    {skill}
                  </span>
                ))}
              </div>
            </div>
          </div>
        </div>

        <ConfirmDialog
          isOpen={confirmCancelOpen}
          onClose={() => setConfirmCancelOpen(false)}
          onConfirm={cancelRegistration}
          title="Hủy đăng ký vị trí thực tập?"
          description={`Bạn có chắc chắn muốn hủy đăng ký vị trí "${detailPosition.title}"? Sau khi hủy, bạn có thể chọn đăng ký một vị trí khác trước hạn.`}
          confirmLabel="Hủy đăng ký"
        />
      </div>
    );
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Tìm kiếm vị trí thực tập</h1>
          <p className="page-subtitle">
            Các vị trí tuyển dụng từ doanh nghiệp liên kết với nhà trường
          </p>
        </div>
        {registeredId && (
          <div className="page-header-actions">
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => navigate('/sinhvien/ho-so-dang-ky')}
            >
              Xem hồ sơ đã đăng ký →
            </button>
          </div>
        )}
      </div>

      {activeBatch && (
        <div className={`info-banner ${activeBatch.status === 'open' ? '' : 'is-warning'}`}>
          <div className="info-banner-title">
            {activeBatch.name}{' '}
            <StatusBadge
              status={activeBatch.status}
              label={activeBatch.status === 'open' ? 'Đang mở đăng ký' : 'Đã đóng đăng ký'}
            />
          </div>
          <p className="info-banner-text">{activeBatch.note}</p>
        </div>
      )}

      <div className="filter-bar">
        <div className="filter-pills" role="tablist" aria-label="Lọc theo lĩnh vực">
          {FIELD_OPTIONS.map((field) => (
            <button
              key={field}
              type="button"
              role="tab"
              aria-selected={selectedField === field}
              className={`filter-pill ${selectedField === field ? 'active' : ''}`}
              onClick={() => setSelectedField(field)}
            >
              {field}
            </button>
          ))}
        </div>

        <div className="search-controls">
          <input
            type="search"
            className="form-input"
            style={{ width: '240px' }}
            placeholder="Tìm vị trí, doanh nghiệp, kỹ năng..."
            aria-label="Tìm kiếm vị trí thực tập"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />
          <span className="text-muted font-semibold">{filteredPositions.length} vị trí</span>
        </div>
      </div>

      {filteredPositions.length === 0 ? (
        <EmptyState
          icon={<SearchIcon size={22} />}
          title="Không tìm thấy vị trí phù hợp"
          description="Thử bỏ chọn bộ lọc lĩnh vực hoặc nhập từ khóa khác để xem thêm vị trí đang tuyển."
          action={
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setSelectedField('Tất cả lĩnh vực');
                setKeyword('');
              }}
            >
              Hiển thị tất cả vị trí
            </button>
          }
        />
      ) : (
        <div className="positions-stack">
          {filteredPositions.map((pos) => {
            const isRegistered = registeredId === pos.id;
            const isOtherRegistered = Boolean(registeredId && !isRegistered);

            return (
              <article
                key={pos.id}
                className={`position-card ${isRegistered ? 'is-registered' : ''}`}
              >
                <div className="position-card-top">
                  <div>
                    <div className="position-title-row">
                      <h2 className="position-title">{pos.title}</h2>
                      {isRegistered && <StatusBadge label="Đã đăng ký" tone="success" />}
                    </div>
                    <p className="position-meta">
                      {pos.company} · {pos.location}
                    </p>
                  </div>

                  <div className="position-actions">
                    {isRegistered ? (
                      <>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => navigate('/sinhvien/ho-so-dang-ky')}
                        >
                          Hồ sơ đăng ký
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-sm"
                          onClick={() => setConfirmCancelOpen(true)}
                        >
                          Hủy đăng ký
                        </button>
                      </>
                    ) : isOtherRegistered ? (
                      <span className="text-muted" style={{ fontSize: '12px' }}>
                        Bạn đã đăng ký vị trí khác. Hủy đăng ký đó nếu muốn đổi.
                      </span>
                    ) : (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={activeBatch?.status !== 'open'}
                        onClick={() => registerPosition(pos.id)}
                      >
                        Đăng ký
                      </button>
                    )}
                  </div>
                </div>

                <div className="skill-tags mt-4">
                  {pos.skills.map((skill) => (
                    <span key={skill} className="skill-tag">
                      {skill}
                    </span>
                  ))}
                </div>

                <div className="position-footer">
                  <span className="text-muted" style={{ fontSize: '13px' }}>
                    Thời gian {pos.duration} · Chỉ tiêu {pos.quota} · Đã đăng ký{' '}
                    {pos.registeredCount}
                  </span>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    onClick={() => setDetailPositionId(pos.id)}
                  >
                    Xem chi tiết và yêu cầu →
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}

      <ConfirmDialog
        isOpen={confirmCancelOpen}
        onClose={() => setConfirmCancelOpen(false)}
        onConfirm={cancelRegistration}
        title="Hủy đăng ký vị trí thực tập?"
        description="Sau khi hủy, vị trí hiện tại sẽ được gỡ khỏi hồ sơ đăng ký và bạn có thể chọn đăng ký một vị trí khác."
        confirmLabel="Hủy đăng ký"
      />
    </div>
  );
}
