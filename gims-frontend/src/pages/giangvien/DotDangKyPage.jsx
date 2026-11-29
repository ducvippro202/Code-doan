import React, { useMemo, useState } from 'react';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { CalendarIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

const EMPTY_BATCH = {
  name: '',
  shortName: '',
  regStart: '01/12/2025',
  regEnd: '15/01/2026',
  internStart: '20/01/2026',
  internEnd: '20/05/2026',
  status: 'open',
  note: '',
};

const BATCH_STATUS_META = {
  open: { label: 'Đang mở đăng ký', tone: 'success' },
  closed: { label: 'Đã đóng đăng ký', tone: 'warning' },
  completed: { label: 'Đã kết thúc', tone: 'neutral' },
};

export default function DotDangKyPage() {
  const { batches, positions, students, saveBatch, toggleBatchStatus } = useAppState();

  const [selectedBatchId, setSelectedBatchId] = useState(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_BATCH);
  const [formError, setFormError] = useState('');
  const [confirmToggleBatch, setConfirmToggleBatch] = useState(null);

  const activeBatch = useMemo(() => {
    if (selectedBatchId) {
      const found = batches.find((b) => b.id === selectedBatchId);
      if (found) return found;
    }
    return batches[0] || null;
  }, [batches, selectedBatchId]);

  const otherBatches = useMemo(() => {
    if (!activeBatch) return [];
    return batches.filter((b) => b.id !== activeBatch.id);
  }, [batches, activeBatch]);

  // Thống kê tình hình đăng ký và duyệt theo từng vị trí đã được Khoa phê duyệt
  const positionRows = useMemo(() => {
    const approvedPositions = positions.filter((p) => p.status === 'approved');
    return approvedPositions.map((pos) => {
      const applicants = students.filter((sv) => sv.positionId === pos.id);
      const approvedCount = applicants.filter((sv) => sv.approvalStatus === 'approved').length;
      const pendingCount = applicants.filter((sv) => sv.approvalStatus === 'pending').length;
      const registeredCount = applicants.length;
      return {
        id: pos.id,
        title: pos.title,
        company: pos.company,
        quota: pos.quota,
        registeredCount,
        approvedCount,
        pendingCount,
      };
    });
  }, [positions, students]);

  const totals = useMemo(() => {
    return positionRows.reduce(
      (acc, row) => ({
        quota: acc.quota + row.quota,
        registeredCount: acc.registeredCount + row.registeredCount,
        approvedCount: acc.approvedCount + row.approvedCount,
        pendingCount: acc.pendingCount + row.pendingCount,
      }),
      { quota: 0, registeredCount: 0, approvedCount: 0, pendingCount: 0 }
    );
  }, [positionRows]);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_BATCH);
    setFormError('');
    setModalOpen(true);
  };

  const openEdit = (batch) => {
    setEditingId(batch.id);
    setForm({
      name: batch.name,
      shortName: batch.shortName,
      regStart: batch.regStart,
      regEnd: batch.regEnd,
      internStart: batch.internStart,
      internEnd: batch.internEnd,
      status: batch.status,
      note: batch.note || '',
    });
    setFormError('');
    setModalOpen(true);
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    if (!form.name.trim()) {
      setFormError('Vui lòng nhập tên đợt thực tập.');
      return;
    }
    saveBatch(
      {
        ...form,
        name: form.name.trim(),
        shortName: form.shortName.trim() || form.name.trim(),
      },
      editingId
    );
    setModalOpen(false);
  };

  const getStatusCopy = (batch) => {
    if (!batch) return { title: '', desc: '' };
    if (batch.status === 'open') {
      return {
        title: `Đang trong thời gian đăng ký, hạn ${batch.regEnd}`,
        desc: 'Sinh viên còn có thể đăng ký, đổi hoặc hủy. Sau khi đóng, doanh nghiệp mới duyệt được.',
      };
    }
    if (batch.status === 'closed') {
      return {
        title: `Đợt đăng ký đã đóng (hạn ${batch.regEnd})`,
        desc: 'Sinh viên không thể đăng ký, đổi hoặc hủy thêm. Doanh nghiệp đã có thể duyệt danh sách đăng ký.',
      };
    }
    return {
      title: `Đợt thực tập đã kết thúc (${batch.internStart} – ${batch.internEnd})`,
      desc: 'Đợt thực tập đã hoàn tất chấm điểm và tổng kết kết quả.',
    };
  };

  const statusCopy = getStatusCopy(activeBatch);
  const activeStatusMeta = activeBatch
    ? BATCH_STATUS_META[activeBatch.status] || BATCH_STATUS_META.closed
    : null;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Đợt đăng ký thực tập</h1>
          <p className="page-subtitle">
            {activeBatch?.name || 'Quản lý thời gian mở đăng ký và tình hình đăng ký theo vị trí'}
          </p>
        </div>
        <div className="page-header-actions">
          {activeBatch && (
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => openEdit(activeBatch)}
            >
              Chỉnh sửa đợt
            </button>
          )}
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            + Tạo đợt đăng ký mới
          </button>
        </div>
      </div>

      {!activeBatch ? (
        <EmptyState
          icon={<CalendarIcon size={22} />}
          title="Chưa có đợt đăng ký thực tập nào"
          description="Tạo đợt đăng ký mới để thiết lập thời gian mở đăng ký và theo dõi chỉ tiêu vị trí thực tập."
          action={
            <button type="button" className="btn btn-primary" onClick={openCreate}>
              + Tạo đợt đăng ký mới
            </button>
          }
        />
      ) : (
        <>
          {/* Thẻ trạng thái & điều khiển đóng/mở đợt đăng ký */}
          <section className="batch-status-card" aria-label="Trạng thái đợt đăng ký hiện hành">
            <div className="batch-status-info">
              <div className="position-title-row">
                <h2 className="batch-status-title">{statusCopy.title}</h2>
                {activeStatusMeta && (
                  <StatusBadge
                    status={activeBatch.status}
                    label={activeStatusMeta.label}
                    tone={activeStatusMeta.tone}
                  />
                )}
              </div>
              <p className="batch-status-desc">{statusCopy.desc}</p>
              <div className="batch-status-meta">
                <span>
                  Đăng ký: <strong>{activeBatch.regStart} – {activeBatch.regEnd}</strong>
                </span>
                <span aria-hidden="true">·</span>
                <span>
                  Thực tập: <strong>{activeBatch.internStart} – {activeBatch.internEnd}</strong>
                </span>
              </div>
            </div>

            {activeBatch.status !== 'completed' && (
              <div className="batch-status-action">
                <button
                  type="button"
                  className={`btn ${
                    activeBatch.status === 'open' ? 'btn-outline-navy' : 'btn-primary'
                  }`}
                  onClick={() => setConfirmToggleBatch(activeBatch)}
                >
                  {activeBatch.status === 'open' ? 'Đóng đợt đăng ký' : 'Mở lại đợt đăng ký'}
                </button>
                <p className="batch-status-hint">
                  Hệ thống tự đóng vào hạn; dùng để đóng sớm hoặc thử luồng duyệt
                </p>
              </div>
            )}
          </section>

          {/* Bảng tình hình đăng ký và duyệt theo vị trí */}
          <section className="card mb-6" aria-labelledby="batch-positions-table-heading">
            <div className="card-header batch-table-header">
              <h2 id="batch-positions-table-heading" className="batch-table-title">
                Tình hình đăng ký và duyệt theo vị trí
              </h2>
              <span className="text-muted" style={{ fontSize: '12px' }}>
                {positionRows.length} vị trí đang tuyển · {totals.registeredCount}/{totals.quota}{' '}
                lượt đăng ký
              </span>
            </div>

            {positionRows.length === 0 ? (
              <div className="card-body">
                <EmptyState
                  icon={<CalendarIcon size={22} />}
                  title="Chưa có vị trí tuyển dụng nào được duyệt"
                  description="Các vị trí do doanh nghiệp đăng sẽ xuất hiện tại đây sau khi Khoa phê duyệt."
                />
              </div>
            ) : (
              <div className="table-container batch-table-wrap">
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
                      <th scope="col" className="text-center">
                        Chờ duyệt
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    {positionRows.map((row) => (
                      <tr key={row.id}>
                        <td className="font-semibold text-primary">{row.title}</td>
                        <td className="text-muted">{row.company}</td>
                        <td className="text-center text-primary">{row.quota}</td>
                        <td className="text-center text-primary">{row.registeredCount}</td>
                        <td className="text-center font-semibold text-success">
                          {row.approvedCount}/{row.quota}
                        </td>
                        <td className="text-center font-semibold text-warning">
                          {row.pendingCount}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                  <tfoot>
                    <tr className="batch-table-total-row">
                      <td colSpan={2} className="font-semibold text-primary">
                        Tổng cộng ({positionRows.length} vị trí)
                      </td>
                      <td className="text-center font-semibold text-primary">{totals.quota}</td>
                      <td className="text-center font-semibold text-primary">
                        {totals.registeredCount}
                      </td>
                      <td className="text-center font-semibold text-success">
                        {totals.approvedCount}/{totals.quota}
                      </td>
                      <td className="text-center font-semibold text-warning">
                        {totals.pendingCount}
                      </td>
                    </tr>
                  </tfoot>
                </table>
              </div>
            )}
          </section>

          {/* Danh sách các đợt đăng ký khác */}
          {otherBatches.length > 0 && (
            <section aria-labelledby="other-batches-heading">
              <h2 id="other-batches-heading" className="batch-section-heading">
                Các đợt đăng ký khác
              </h2>
              <div className="positions-stack">
                {otherBatches.map((batch) => {
                  const meta = BATCH_STATUS_META[batch.status] || BATCH_STATUS_META.closed;
                  return (
                    <article key={batch.id} className="position-card">
                      <div className="position-card-top">
                        <div>
                          <div className="position-title-row">
                            <h3 className="position-title">{batch.name}</h3>
                            <StatusBadge
                              status={batch.status}
                              label={meta.label}
                              tone={meta.tone}
                            />
                          </div>
                          <p className="position-meta">
                            Mã học kỳ: {batch.shortName} · Đăng ký: {batch.regStart} –{' '}
                            {batch.regEnd} · Thực tập: {batch.internStart} – {batch.internEnd}
                          </p>
                        </div>

                        <div className="position-actions">
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => setSelectedBatchId(batch.id)}
                          >
                            Xem đợt này
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => openEdit(batch)}
                          >
                            Chỉnh sửa
                          </button>
                        </div>
                      </div>
                      {batch.note && (
                        <p className="text-secondary mt-2" style={{ fontSize: '13px', marginBottom: 0 }}>
                          {batch.note}
                        </p>
                      )}
                    </article>
                  );
                })}
              </div>
            </section>
          )}
        </>
      )}

      {/* Modal Tạo / Chỉnh sửa đợt đăng ký */}
      <Modal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editingId ? 'Chỉnh sửa đợt đăng ký' : 'Tạo đợt đăng ký thực tập mới'}
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setModalOpen(false)}
            >
              Hủy
            </button>
            <button type="submit" form="batch-form" className="btn btn-primary">
              Lưu đợt đăng ký
            </button>
          </>
        }
      >
        <form id="batch-form" onSubmit={handleSubmit} className="form-grid" noValidate>
          <div className="form-group full-width">
            <label className="form-label" htmlFor="batch-name">
              Tên đợt thực tập <span className="form-required">*</span>
            </label>
            <input
              id="batch-name"
              className="form-input"
              placeholder="Ví dụ: Đợt thực tập tốt nghiệp Học kỳ I, 2026–2027"
              value={form.name}
              aria-required="true"
              aria-invalid={Boolean(formError)}
              aria-describedby={formError ? 'batch-name-error' : undefined}
              onChange={(e) => {
                setForm({ ...form, name: e.target.value });
                if (formError) setFormError('');
              }}
              required
            />
            {formError && (
              <span id="batch-name-error" className="form-error" role="alert">
                {formError}
              </span>
            )}
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-short">
              Tên ngắn / Học kỳ
            </label>
            <input
              id="batch-short"
              className="form-input"
              placeholder="HK II, 2025–2026"
              value={form.shortName}
              onChange={(e) => setForm({ ...form, shortName: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-status">
              Trạng thái
            </label>
            <select
              id="batch-status"
              className="form-select"
              value={form.status}
              onChange={(e) => setForm({ ...form, status: e.target.value })}
            >
              <option value="open">Đang mở đăng ký</option>
              <option value="closed">Đã đóng đăng ký</option>
              <option value="completed">Đã kết thúc</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-reg-start">
              Ngày mở đăng ký
            </label>
            <input
              id="batch-reg-start"
              className="form-input"
              placeholder="dd/mm/yyyy"
              value={form.regStart}
              onChange={(e) => setForm({ ...form, regStart: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-reg-end">
              Hạn đăng ký
            </label>
            <input
              id="batch-reg-end"
              className="form-input"
              placeholder="dd/mm/yyyy"
              value={form.regEnd}
              onChange={(e) => setForm({ ...form, regEnd: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-intern-start">
              Ngày bắt đầu thực tập
            </label>
            <input
              id="batch-intern-start"
              className="form-input"
              placeholder="dd/mm/yyyy"
              value={form.internStart}
              onChange={(e) => setForm({ ...form, internStart: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-intern-end">
              Ngày kết thúc thực tập
            </label>
            <input
              id="batch-intern-end"
              className="form-input"
              placeholder="dd/mm/yyyy"
              value={form.internEnd}
              onChange={(e) => setForm({ ...form, internEnd: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="batch-note">
              Ghi chú thông báo cho sinh viên
            </label>
            <textarea
              id="batch-note"
              className="form-textarea"
              placeholder="Thông báo quy định đăng ký, hạn chót và lưu ý cho sinh viên..."
              value={form.note}
              onChange={(e) => setForm({ ...form, note: e.target.value })}
            />
          </div>
        </form>
      </Modal>

      {/* Hộp thoại xác nhận đóng/mở đợt đăng ký */}
      <ConfirmDialog
        isOpen={Boolean(confirmToggleBatch)}
        onClose={() => setConfirmToggleBatch(null)}
        onConfirm={() => {
          if (confirmToggleBatch) {
            toggleBatchStatus(confirmToggleBatch.id);
          }
        }}
        title={
          confirmToggleBatch?.status === 'open'
            ? `Đóng "${confirmToggleBatch?.shortName}"?`
            : `Mở lại "${confirmToggleBatch?.shortName}"?`
        }
        description={
          confirmToggleBatch?.status === 'open'
            ? 'Sau khi đóng đợt đăng ký, sinh viên sẽ không thể đăng ký, đổi hoặc hủy vị trí nữa và doanh nghiệp có thể bắt đầu duyệt danh sách.'
            : 'Sau khi mở lại đợt đăng ký, sinh viên có thể tiếp tục đăng ký hoặc thay đổi vị trí; doanh nghiệp sẽ tạm dừng duyệt cho đến khi đợt đóng lại.'
        }
        confirmLabel={
          confirmToggleBatch?.status === 'open' ? 'Đóng đợt đăng ký' : 'Mở lại đợt đăng ký'
        }
        danger={confirmToggleBatch?.status === 'open'}
      />
    </div>
  );
}
