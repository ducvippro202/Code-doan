import React, { useCallback, useEffect, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { applicationApi, batchApi, positionApi } from '../../api/gimsApi';
import EmptyState from '../../components/EmptyState';
import { CheckCircleIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import Pagination from '../../components/Pagination';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';
import { formatDateVN } from '../../utils/helpers';

const PAGE_SIZE = 10;

export default function DuyetDangKyPage() {
  const { showToast } = useToast();

  const [activeBatch, setActiveBatch] = useState(null);
  const [positions, setPositions] = useState([]);
  const [pageData, setPageData] = useState({
    content: [],
    page: 0,
    size: PAGE_SIZE,
    totalElements: 0,
    totalPages: 0,
  });
  const [initialLoading, setInitialLoading] = useState(true);
  const [tableLoading, setTableLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [busyId, setBusyId] = useState(null);

  const [filterPosition, setFilterPosition] = useState('ALL');
  const [filterStatus, setFilterStatus] = useState('ALL');
  const [page, setPage] = useState(0);
  const [detailApp, setDetailApp] = useState(null);

  const loadMeta = useCallback(async () => {
    const [batchData, posList] = await Promise.all([
      batchApi.getActive().catch(() => null),
      positionApi.getMyCompany(),
    ]);
    setActiveBatch(batchData);
    setPositions(Array.isArray(posList) ? posList.filter((p) => p.status === 'APPROVED') : []);
  }, []);

  const loadApplicationsPage = useCallback(async () => {
    setTableLoading(true);
    setErrorMsg('');
    try {
      const params = { page, size: PAGE_SIZE };
      if (filterPosition !== 'ALL') params.positionId = Number(filterPosition);
      if (filterStatus !== 'ALL') params.status = filterStatus;

      const paged = await applicationApi.getCompanyPaged(params);
      setPageData({
        content: Array.isArray(paged?.content) ? paged.content : [],
        page: paged?.page ?? page,
        size: paged?.size ?? PAGE_SIZE,
        totalElements: paged?.totalElements ?? 0,
        totalPages: paged?.totalPages ?? 0,
      });
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setTableLoading(false);
      setInitialLoading(false);
    }
  }, [page, filterPosition, filterStatus]);

  const loadData = useCallback(async () => {
    setErrorMsg('');
    try {
      await Promise.all([loadMeta(), loadApplicationsPage()]);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
      setInitialLoading(false);
    }
  }, [loadMeta, loadApplicationsPage]);

  useEffect(() => {
    loadMeta().catch((error) => setErrorMsg(getApiErrorMessage(error)));
  }, [loadMeta]);

  useEffect(() => {
    loadApplicationsPage();
  }, [loadApplicationsPage]);

  const isRegistrationOpen = activeBatch?.status === 'OPEN';
  const applications = pageData.content;
  const pendingCount = positions.reduce((sum, p) => sum + (Number(p.pendingCount) || 0), 0);

  const handleReview = async (app, approve) => {
    setBusyId(app.id);
    try {
      if (approve) {
        await applicationApi.approve(app.id);
        showToast(`Đã duyệt đăng ký thực tập của ${app.studentName}`, 'success');
      } else {
        await applicationApi.reject(app.id);
        showToast(`Đã từ chối đăng ký của ${app.studentName}`, 'warning');
      }
      window.dispatchEvent(new Event('gims:refresh-badges'));
      setDetailApp(null);
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Thao tác duyệt hồ sơ thất bại'), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleApproveAll = async () => {
    setBusyId('ALL');
    try {
      const res = await applicationApi.approveAllPending();
      showToast(`Đã duyệt ${res?.approvedCount ?? 0} hồ sơ theo chỉ tiêu`, 'success');
      window.dispatchEvent(new Event('gims:refresh-badges'));
      setDetailApp(null);
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể duyệt hàng loạt'), 'error');
    } finally {
      setBusyId(null);
    }
  };

  if (initialLoading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách đăng ký thực tập...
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
          <h1 className="page-title">Duyệt đăng ký thực tập</h1>
          <p className="page-subtitle">
            {activeBatch?.name || 'Đợt thực tập tốt nghiệp hiện hành'}
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-primary"
            disabled={isRegistrationOpen || pendingCount === 0 || busyId === 'ALL'}
            title={
              isRegistrationOpen
                ? 'Chỉ có thể duyệt sau khi Khoa đóng đợt đăng ký'
                : undefined
            }
            onClick={handleApproveAll}
          >
            Duyệt các đăng ký còn chờ theo chỉ tiêu ({pendingCount})
          </button>
        </div>
      </div>

      <div className={`info-banner ${isRegistrationOpen ? 'is-warning' : 'is-success'}`}>
        <div className="info-banner-title">
          {isRegistrationOpen
            ? `Đợt đăng ký đang mở (hạn ${formatDateVN(activeBatch?.regEnd)}) — chưa thể duyệt danh sách`
            : 'Đợt đăng ký đã đóng, có thể duyệt danh sách'}
        </div>
        <p className="info-banner-text">
          {isRegistrationOpen
            ? 'Sinh viên vẫn còn có thể đăng ký, đổi hoặc hủy vị trí. Sau khi Khoa đóng đợt đăng ký, các nút duyệt sẽ tự động mở khóa.'
            : 'Mỗi sinh viên chỉ đăng ký một vị trí. Doanh nghiệp xem hồ sơ và duyệt, không cần phỏng vấn.'}
        </p>
      </div>

      {positions.length > 0 && (
        <div className="card mb-6">
          <div className="card-header">
            <h2 className="card-title" style={{ fontSize: '13px', textTransform: 'uppercase' }}>
              Chỉ tiêu theo vị trí của doanh nghiệp
            </h2>
          </div>
          <div className="table-container" style={{ border: 0, borderRadius: 0 }}>
            <table className="data-table">
              <thead>
                <tr>
                  <th scope="col">Vị trí</th>
                  <th scope="col">Doanh nghiệp</th>
                  <th scope="col" className="text-center">
                    Chỉ tiêu
                  </th>
                  <th scope="col" className="text-center">
                    Đăng ký
                  </th>
                  <th scope="col" className="text-center">
                    Đã duyệt
                  </th>
                </tr>
              </thead>
              <tbody>
                {positions.map((pos) => (
                  <tr key={pos.id}>
                    <td className="font-semibold text-primary">{pos.title}</td>
                    <td>{pos.companyName}</td>
                    <td className="text-center">{pos.quota}</td>
                    <td className="text-center">{pos.registeredCount}</td>
                    <td className="text-center font-semibold text-success">
                      {pos.approvedCount}/{pos.quota}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div className="filter-bar">
        <div className="search-controls">
          <select
            className="form-select"
            style={{ width: '240px' }}
            aria-label="Lọc theo vị trí"
            value={filterPosition}
            onChange={(e) => {
              setFilterPosition(e.target.value);
              setPage(0);
            }}
          >
            <option value="ALL">Tất cả vị trí</option>
            {positions.map((pos) => (
              <option key={pos.id} value={String(pos.id)}>
                {pos.title}
              </option>
            ))}
          </select>

          <select
            className="form-select"
            style={{ width: '180px' }}
            aria-label="Lọc theo trạng thái"
            value={filterStatus}
            onChange={(e) => {
              setFilterStatus(e.target.value);
              setPage(0);
            }}
          >
            <option value="ALL">Mọi trạng thái</option>
            <option value="PENDING">Chờ duyệt</option>
            <option value="APPROVED">Đã duyệt</option>
            <option value="REJECTED">Từ chối</option>
          </select>
        </div>
        <span className="text-muted">{pageData.totalElements} hồ sơ</span>
      </div>

      {applications.length === 0 ? (
        <EmptyState
          icon={<CheckCircleIcon size={22} />}
          title="Chưa có hồ sơ đăng ký nào"
          description="Khi sinh viên đăng ký vào các vị trí của doanh nghiệp, hồ sơ sẽ hiển thị tại đây."
        />
      ) : (
        <div className={`table-loading-wrap ${tableLoading ? 'is-loading' : ''}`}>
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th scope="col">Sinh viên</th>
                  <th scope="col">Vị trí đăng ký</th>
                  <th scope="col">Ngày ĐK</th>
                  <th scope="col">GPA</th>
                  <th scope="col">Trạng thái</th>
                  <th scope="col">Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {applications.map((app) => (
                <tr key={app.id}>
                  <td>
                    <div className="font-semibold text-primary">{app.studentName}</div>
                    <div className="text-muted" style={{ fontSize: '12px' }}>
                      {app.studentCode} · {app.studentMajor}
                    </div>
                  </td>
                  <td>
                    <div className="font-semibold text-primary">{app.positionTitle}</div>
                    <div className="text-muted" style={{ fontSize: '12px' }}>
                      {app.companyName}
                    </div>
                  </td>
                  <td>{formatDateVN(app.registeredDate)}</td>
                  <td className="font-semibold text-primary">{app.studentGpa ?? '—'}</td>
                  <td>
                    <StatusBadge domain="application" status={app.status} />
                  </td>
                  <td>
                    <div className="position-actions">
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => setDetailApp(app)}
                      >
                        Xem hồ sơ
                      </button>
                      <button
                        type="button"
                        className="btn btn-success btn-sm"
                        disabled={
                          isRegistrationOpen || app.status === 'APPROVED' || busyId === app.id
                        }
                        title={
                          isRegistrationOpen
                            ? 'Chờ Khoa đóng đợt đăng ký để mở khóa thao tác duyệt'
                            : undefined
                        }
                        onClick={() => handleReview(app, true)}
                      >
                        Duyệt
                      </button>
                      <button
                        type="button"
                        className="btn btn-danger-outline btn-sm"
                        disabled={
                          isRegistrationOpen || app.status === 'REJECTED' || busyId === app.id
                        }
                        title={
                          isRegistrationOpen
                            ? 'Chờ Khoa đóng đợt đăng ký để mở khóa thao tác từ chối'
                            : undefined
                        }
                        onClick={() => handleReview(app, false)}
                      >
                        Từ chối
                      </button>
                    </div>
                  </td>
                </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination
            page={pageData.page}
            size={pageData.size}
            totalElements={pageData.totalElements}
            totalPages={pageData.totalPages}
            onPageChange={setPage}
            itemLabel="hồ sơ"
            loading={tableLoading}
          />
        </div>
      )}

      {/* Modal Xem hồ sơ chi tiết sinh viên ứng tuyển */}
      <Modal
        isOpen={Boolean(detailApp)}
        onClose={() => setDetailApp(null)}
        title={`Hồ sơ ứng viên: ${detailApp?.studentName || ''}`}
        footer={
          detailApp && (
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setDetailApp(null)}
              >
                Đóng
              </button>
              <button
                type="button"
                className="btn btn-danger-outline"
                disabled={
                  isRegistrationOpen || detailApp.status === 'REJECTED' || busyId === detailApp.id
                }
                title={
                  isRegistrationOpen
                    ? 'Chờ Khoa đóng đợt đăng ký để mở khóa thao tác từ chối'
                    : undefined
                }
                onClick={() => handleReview(detailApp, false)}
              >
                Từ chối
              </button>
              <button
                type="button"
                className="btn btn-success"
                disabled={
                  isRegistrationOpen || detailApp.status === 'APPROVED' || busyId === detailApp.id
                }
                title={
                  isRegistrationOpen
                    ? 'Chờ Khoa đóng đợt đăng ký để mở khóa thao tác duyệt'
                    : undefined
                }
                onClick={() => handleReview(detailApp, true)}
              >
                Duyệt tiếp nhận
              </button>
            </>
          )
        }
      >
        {detailApp && (
          <div>
            <div className="detail-meta-grid" style={{ marginTop: 0 }}>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Mã sinh viên</span>
                <span className="detail-meta-value">{detailApp.studentCode}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Lớp / Chuyên ngành</span>
                <span className="detail-meta-value">
                  {[detailApp.studentClassName, detailApp.studentMajor].filter(Boolean).join(' · ')}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">GPA</span>
                <span className="detail-meta-value">
                  {detailApp.studentGpa !== null && detailApp.studentGpa !== undefined
                    ? `${detailApp.studentGpa} / 4.00`
                    : '—'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Trạng thái hồ sơ</span>
                <span className="detail-meta-value">
                  <StatusBadge domain="application" status={detailApp.status} />
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Email liên hệ</span>
                <span className="detail-meta-value">{detailApp.studentEmail || '—'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Số điện thoại</span>
                <span className="detail-meta-value">{detailApp.studentPhone || '—'}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Vị trí đăng ký</span>
                <span className="detail-meta-value">{detailApp.positionTitle}</span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Ngày đăng ký</span>
                <span className="detail-meta-value">{formatDateVN(detailApp.registeredDate)}</span>
              </div>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Kỹ năng chuyên môn</div>
              {detailApp.studentSkills && detailApp.studentSkills.length > 0 ? (
                <div className="skill-tags">
                  {detailApp.studentSkills.map((skill, idx) => (
                    <span key={`${skill}-${idx}`} className="skill-tag">
                      {skill}
                    </span>
                  ))}
                </div>
              ) : (
                <p className="text-muted">Sinh viên chưa cập nhật kỹ năng trong hồ sơ cá nhân.</p>
              )}
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Định hướng thực tập</div>
              <p className="text-secondary">
                {detailApp.studentBio || 'Sinh viên chưa cập nhật định hướng thực tập.'}
              </p>
            </div>

            {detailApp.note && (
              <div className="detail-section">
                <div className="detail-section-title">Ghi chú kèm đơn đăng ký</div>
                <p className="text-secondary">{detailApp.note}</p>
              </div>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}
