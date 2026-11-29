import React, { useMemo, useState } from 'react';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

export default function DuyetDangKyPage() {
  const {
    batches,
    positions,
    students,
    updateStudentApproval,
    approveAllPendingForCompany,
  } = useAppState();

  const [filterPosition, setFilterPosition] = useState('all');
  const [filterStatus, setFilterStatus] = useState('all');

  const activeBatch = batches[0];
  const isRegistrationOpen = activeBatch?.status === 'open';
  const companyPositions = positions.filter(
    (p) => p.company === 'Viện Khoa học Thủy lợi Việt Nam' && p.status === 'approved'
  );

  const companyApplicants = useMemo(
    () =>
      students.filter(
        (s) => s.company === 'Viện Khoa học Thủy lợi Việt Nam' && s.positionId
      ),
    [students]
  );

  const filteredApplicants = useMemo(() => {
    return companyApplicants.filter((sv) => {
      const matchPos = filterPosition === 'all' || sv.positionId === filterPosition;
      const matchStatus = filterStatus === 'all' || sv.approvalStatus === filterStatus;
      return matchPos && matchStatus;
    });
  }, [companyApplicants, filterPosition, filterStatus]);

  const pendingCount = companyApplicants.filter((s) => s.approvalStatus === 'pending').length;

  const statusBadge = (status) => {
    if (status === 'approved') return <StatusBadge label="Đã duyệt" tone="success" />;
    if (status === 'rejected') return <StatusBadge label="Từ chối" tone="error" />;
    return <StatusBadge label="Chờ duyệt" tone="warning" />;
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Duyệt đăng ký thực tập</h1>
          <p className="page-subtitle">
            {activeBatch?.name || 'Đợt thực tập tốt nghiệp Học kỳ II, 2025–2026'}
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-primary"
            disabled={isRegistrationOpen || pendingCount === 0}
            title={
              isRegistrationOpen
                ? 'Chỉ có thể duyệt sau khi Khoa đóng đợt đăng ký'
                : undefined
            }
            onClick={approveAllPendingForCompany}
          >
            Duyệt các đăng ký còn chờ theo chỉ tiêu ({pendingCount})
          </button>
        </div>
      </div>

      <div className={`info-banner ${isRegistrationOpen ? 'is-warning' : 'is-success'}`}>
        <div className="info-banner-title">
          {isRegistrationOpen
            ? `Đợt đăng ký đang mở (hạn ${activeBatch?.regEnd || '15/01/2026'}) — chưa thể duyệt danh sách`
            : 'Đợt đăng ký đã đóng, có thể duyệt danh sách'}
        </div>
        <p className="info-banner-text">
          {isRegistrationOpen
            ? 'Sinh viên vẫn còn có thể đăng ký, đổi hoặc hủy vị trí. Sau khi Khoa đóng đợt đăng ký, các nút duyệt sẽ tự động mở khóa.'
            : 'Mỗi sinh viên chỉ đăng ký một vị trí. Doanh nghiệp xem hồ sơ và duyệt, không cần phỏng vấn.'}
        </p>
      </div>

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
                <th scope="col">Chỉ tiêu</th>
                <th scope="col">Đăng ký</th>
                <th scope="col">Đã duyệt</th>
              </tr>
            </thead>
            <tbody>
              {companyPositions.map((pos) => {
                const regCount = companyApplicants.filter((s) => s.positionId === pos.id).length;
                const appCount = companyApplicants.filter(
                  (s) => s.positionId === pos.id && s.approvalStatus === 'approved'
                ).length;
                return (
                  <tr key={pos.id}>
                    <td className="font-semibold text-primary">{pos.title}</td>
                    <td>{pos.company}</td>
                    <td>{pos.quota}</td>
                    <td>{regCount}</td>
                    <td className="font-semibold text-primary">
                      {appCount}/{pos.quota}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      <div className="filter-bar">
        <div className="search-controls">
          <select
            className="form-select"
            style={{ width: '240px' }}
            aria-label="Lọc theo vị trí"
            value={filterPosition}
            onChange={(e) => setFilterPosition(e.target.value)}
          >
            <option value="all">Tất cả vị trí</option>
            {companyPositions.map((pos) => (
              <option key={pos.id} value={pos.id}>
                {pos.title}
              </option>
            ))}
          </select>

          <select
            className="form-select"
            style={{ width: '180px' }}
            aria-label="Lọc theo trạng thái"
            value={filterStatus}
            onChange={(e) => setFilterStatus(e.target.value)}
          >
            <option value="all">Mọi trạng thái</option>
            <option value="pending">Chờ duyệt</option>
            <option value="approved">Đã duyệt</option>
            <option value="rejected">Từ chối</option>
          </select>
        </div>
        <span className="text-muted">{filteredApplicants.length} hồ sơ</span>
      </div>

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
            {filteredApplicants.map((sv) => {
              const pos = positions.find((p) => p.id === sv.positionId);
              return (
                <tr key={sv.id}>
                  <td>
                    <div className="font-semibold text-primary">{sv.name}</div>
                    <div className="text-muted" style={{ fontSize: '12px' }}>
                      {sv.mssv} · {sv.major}
                    </div>
                  </td>
                  <td>
                    <div className="font-semibold text-primary">
                      {pos?.title || sv.positionShort}
                    </div>
                    <div className="text-muted" style={{ fontSize: '12px' }}>
                      {sv.company}
                    </div>
                  </td>
                  <td>{sv.registeredDate}</td>
                  <td className="font-semibold text-primary">{sv.gpa}</td>
                  <td>{statusBadge(sv.approvalStatus)}</td>
                  <td>
                    <div className="position-actions">
                      <button
                        type="button"
                        className="btn btn-success btn-sm"
                        disabled={isRegistrationOpen || sv.approvalStatus === 'approved'}
                        title={
                          isRegistrationOpen
                            ? 'Chờ Khoa đóng đợt đăng ký để mở khóa thao tác duyệt'
                            : undefined
                        }
                        onClick={() => updateStudentApproval(sv.id, 'approved')}
                      >
                        Duyệt
                      </button>
                      <button
                        type="button"
                        className="btn btn-danger-outline btn-sm"
                        disabled={isRegistrationOpen || sv.approvalStatus === 'rejected'}
                        title={
                          isRegistrationOpen
                            ? 'Chờ Khoa đóng đợt đăng ký để mở khóa thao tác từ chối'
                            : undefined
                        }
                        onClick={() => updateStudentApproval(sv.id, 'rejected')}
                      >
                        Từ chối
                      </button>
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
