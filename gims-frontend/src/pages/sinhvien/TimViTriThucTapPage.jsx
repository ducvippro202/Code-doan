import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { applicationApi, batchApi, positionApi } from '../../api/gimsApi';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { SearchIcon } from '../../components/Icons';
import Pagination from '../../components/Pagination';
import StatusBadge from '../../components/StatusBadge';
import { FIELD_OPTIONS } from '../../constants/evaluation';
import { useToast } from '../../context/ToastContext';
import { getSafeHttpUrl } from '../../utils/helpers';

const PAGE_SIZE = 6;

export default function TimViTriThucTapPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [activeBatch, setActiveBatch] = useState(null);
  const [pageData, setPageData] = useState({
    content: [],
    page: 0,
    size: PAGE_SIZE,
    totalElements: 0,
    totalPages: 0,
  });
  const [myApplication, setMyApplication] = useState(null);
  const [initialLoading, setInitialLoading] = useState(true);
  const [listLoading, setListLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [busyId, setBusyId] = useState(null);

  const [selectedField, setSelectedField] = useState('Tất cả lĩnh vực');
  const [keyword, setKeyword] = useState('');
  const [debouncedKeyword, setDebouncedKeyword] = useState('');
  const [page, setPage] = useState(0);
  const [detailPosition, setDetailPosition] = useState(null);
  const [confirmCancelOpen, setConfirmCancelOpen] = useState(false);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedKeyword(keyword.trim());
    }, 250);
    return () => clearTimeout(timer);
  }, [keyword]);

  const loadMeta = useCallback(async () => {
    const [batchData, myApp] = await Promise.all([
      batchApi.getActive().catch(() => null),
      applicationApi.getMy().catch(() => null),
    ]);
    setActiveBatch(batchData);
    setMyApplication(myApp || null);
  }, []);

  const loadPositionsPage = useCallback(async () => {
    setListLoading(true);
    setErrorMsg('');
    try {
      const params = { page, size: PAGE_SIZE };
      if (selectedField && selectedField !== 'Tất cả lĩnh vực') {
        params.field = selectedField;
      }
      if (debouncedKeyword) {
        params.keyword = debouncedKeyword;
      }
      const paged = await positionApi.getApprovedPaged(params);
      const nextContent = Array.isArray(paged?.content) ? paged.content : [];
      setPageData({
        content: nextContent,
        page: paged?.page ?? page,
        size: paged?.size ?? PAGE_SIZE,
        totalElements: paged?.totalElements ?? 0,
        totalPages: paged?.totalPages ?? 0,
      });
      setDetailPosition((prev) => (prev ? nextContent.find((p) => p.id === prev.id) || prev : null));
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setListLoading(false);
      setInitialLoading(false);
    }
  }, [page, selectedField, debouncedKeyword]);

  const loadData = useCallback(async () => {
    setErrorMsg('');
    try {
      await Promise.all([loadMeta(), loadPositionsPage()]);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
      setInitialLoading(false);
    }
  }, [loadMeta, loadPositionsPage]);

  useEffect(() => {
    loadMeta().catch(() => {});
  }, [loadMeta]);

  useEffect(() => {
    loadPositionsPage();
  }, [loadPositionsPage]);

  const registeredId = myApplication?.positionId || null;
  const canCancel =
    Boolean(myApplication) &&
    myApplication.status !== 'APPROVED' &&
    (activeBatch?.status === 'OPEN' || myApplication.status === 'REJECTED');

  const positions = pageData.content;

  const handleRegister = async (pos) => {
    setBusyId(pos.id);
    try {
      await applicationApi.register(pos.id);
      showToast(`Đăng ký thành công vị trí "${pos.title}"`, 'success');
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Đăng ký vị trí thất bại'), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleCancel = async () => {
    try {
      await applicationApi.cancelMy();
      showToast('Đã hủy đăng ký vị trí thực tập', 'warning');
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể hủy đăng ký'), 'error');
    }
  };

  if (initialLoading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách vị trí thực tập từ cơ sở dữ liệu...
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

  // Chế độ xem chi tiết một vị trí
  if (detailPosition) {
    const isThisRegistered = registeredId === detailPosition.id;
    const isOtherRegistered = Boolean(registeredId && !isThisRegistered);

    return (
      <div>
        <div className="mb-4">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => setDetailPosition(null)}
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
                  {detailPosition.majorName} · {detailPosition.fieldName}
                </p>
              </div>
              <div className="position-actions">
                {isThisRegistered ? (
                  <>
                    <StatusBadge domain="application" status={myApplication.status} />
                    <button
                      type="button"
                      className="btn btn-primary"
                      onClick={() => navigate('/sinhvien/ho-so-dang-ky')}
                    >
                      Xem hồ sơ đăng ký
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
                    disabled={activeBatch?.status !== 'OPEN' || busyId === detailPosition.id}
                    onClick={() => handleRegister(detailPosition)}
                  >
                    {busyId === detailPosition.id ? 'Đang đăng ký...' : 'Đăng ký vị trí này'}
                  </button>
                )}
              </div>
            </div>

            <div className="detail-meta-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Doanh nghiệp</span>
                <span className="detail-meta-value">{detailPosition.companyName}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Địa điểm</span>
                <span className="detail-meta-value">{detailPosition.location}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Thời gian</span>
                <span className="detail-meta-value">
                  {detailPosition.duration}
                  {detailPosition.periodText ? ` (${detailPosition.periodText})` : ''}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Người hướng dẫn</span>
                <span className="detail-meta-value">{detailPosition.mentorName || '—'}</span>
              </div>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Mô tả công việc</div>
              <p className="text-secondary">{detailPosition.description}</p>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Nhiệm vụ chính</div>
              <ul className="detail-list">
                {(detailPosition.responsibilities || []).map((item, idx) => (
                  <li key={idx}>{item}</li>
                ))}
              </ul>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
              <ul className="detail-list">
                {(detailPosition.requirements || []).map((item, idx) => (
                  <li key={idx}>{item}</li>
                ))}
              </ul>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Kỹ năng liên quan</div>
              <div className="skill-tags">
                {(detailPosition.skills || []).map((skill) => (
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
                    {detailPosition.companyAddress || detailPosition.location || '—'}
                  </span>
                </div>
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Người đại diện</span>
                  <span className="detail-meta-value">
                    {detailPosition.companyRepresentative || detailPosition.mentorName || '—'}
                  </span>
                </div>
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Email tuyển dụng</span>
                  <span className="detail-meta-value">
                    {detailPosition.companyContactEmail || '—'}
                  </span>
                </div>
                <div className="detail-meta-item">
                  <span className="detail-meta-label">Số điện thoại</span>
                  <span className="detail-meta-value">{detailPosition.companyPhone || '—'}</span>
                </div>
                {getSafeHttpUrl(detailPosition.companyWebsite) && (
                  <div className="detail-meta-item">
                    <span className="detail-meta-label">Trang web doanh nghiệp</span>
                    <span className="detail-meta-value">
                      <a
                        href={getSafeHttpUrl(detailPosition.companyWebsite)}
                        target="_blank"
                        rel="noopener noreferrer"
                      >
                        {detailPosition.companyWebsite}
                      </a>
                    </span>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>

        <ConfirmDialog
          isOpen={confirmCancelOpen}
          onClose={() => setConfirmCancelOpen(false)}
          onConfirm={handleCancel}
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
            Các vị trí tuyển dụng đã được Khoa phê duyệt từ doanh nghiệp liên kết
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
        <div className={`info-banner ${activeBatch.status === 'OPEN' ? '' : 'is-warning'}`}>
          <div className="info-banner-title">
            {activeBatch.name} <StatusBadge domain="batch" status={activeBatch.status} />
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
              onClick={() => {
                setSelectedField(field);
                setPage(0);
              }}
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
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(0);
            }}
          />
          <span className="text-muted font-semibold">{pageData.totalElements} vị trí</span>
        </div>
      </div>

      {positions.length === 0 ? (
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
                setPage(0);
              }}
            >
              Hiển thị tất cả vị trí
            </button>
          }
        />
      ) : (
        <div className={`table-loading-wrap ${listLoading ? 'is-loading' : ''}`}>
          <div className="positions-stack">
            {positions.map((pos) => {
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
                      {isRegistered && (
                        <StatusBadge
                          domain="application"
                          status={myApplication.status}
                          label={
                            myApplication.status === 'APPROVED' ? 'Đã được duyệt' : 'Đã đăng ký'
                          }
                          tone={myApplication.status === 'REJECTED' ? 'error' : 'success'}
                        />
                      )}
                    </div>
                    <p className="position-meta">
                      {pos.companyName} · {pos.location}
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
                        {canCancel && (
                          <button
                            type="button"
                            className="btn btn-danger-outline btn-sm"
                            onClick={() => setConfirmCancelOpen(true)}
                          >
                            Hủy đăng ký
                          </button>
                        )}
                      </>
                    ) : isOtherRegistered ? (
                      <span className="text-muted" style={{ fontSize: '12px' }}>
                        Bạn đã đăng ký vị trí khác. Hủy đăng ký đó nếu muốn đổi.
                      </span>
                    ) : (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={activeBatch?.status !== 'OPEN' || busyId === pos.id}
                        onClick={() => handleRegister(pos)}
                      >
                        {busyId === pos.id ? 'Đang gửi...' : 'Đăng ký'}
                      </button>
                    )}
                  </div>
                </div>

                <div className="skill-tags mt-4">
                  {(pos.skills || []).map((skill) => (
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
                    onClick={() => setDetailPosition(pos)}
                  >
                    Xem chi tiết và yêu cầu →
                  </button>
                </div>
              </article>
            );
          })}
          </div>
          <Pagination
            page={pageData.page}
            size={pageData.size}
            totalElements={pageData.totalElements}
            totalPages={pageData.totalPages}
            onPageChange={setPage}
            itemLabel="vị trí"
            loading={listLoading}
          />
        </div>
      )}

      <ConfirmDialog
        isOpen={confirmCancelOpen}
        onClose={() => setConfirmCancelOpen(false)}
        onConfirm={handleCancel}
        title="Hủy đăng ký vị trí thực tập?"
        description="Sau khi hủy, vị trí hiện tại sẽ được gỡ khỏi hồ sơ đăng ký và bạn có thể chọn đăng ký một vị trí khác."
        confirmLabel="Hủy đăng ký"
      />
    </div>
  );
}
