import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { batchApi, positionApi } from '../../api/gimsApi';
import ConfirmDialog from '../../components/ConfirmDialog';
import DateInput from '../../components/DateInput';
import EmptyState from '../../components/EmptyState';
import { CalendarIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';
import { formatDateVN, getAcademicYearLabel, getOffsetIsoDate } from '../../utils/helpers';

function getDefaultBatchForm() {
  return {
    name: '',
    shortName: '',
    regStart: getOffsetIsoDate(0),
    regEnd: getOffsetIsoDate(21),
    internStart: getOffsetIsoDate(26),
    internEnd: getOffsetIsoDate(146),
    status: 'OPEN',
    note: '',
  };
}

export default function DotDangKyPage() {
  const { showToast } = useToast();

  const [batches, setBatches] = useState([]);
  const [approvedPositions, setApprovedPositions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const [selectedBatchId, setSelectedBatchId] = useState(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(getDefaultBatchForm);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);
  const [confirmToggleBatch, setConfirmToggleBatch] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const batchList = await batchApi.getAll();
      setBatches(Array.isArray(batchList) ? batchList : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const activeBatch = useMemo(() => {
    if (selectedBatchId) {
      const found = batches.find((b) => b.id === selectedBatchId);
      if (found) return found;
    }
    return batches.find((b) => b.status === 'OPEN') || batches[0] || null;
  }, [batches, selectedBatchId]);

  const loadBatchPositions = useCallback(async (batchId) => {
    if (!batchId) {
      setApprovedPositions([]);
      return;
    }
    try {
      const posList = await positionApi.getApproved({ batchId });
      setApprovedPositions(Array.isArray(posList) ? posList : []);
    } catch {
      setApprovedPositions([]);
    }
  }, []);

  useEffect(() => {
    loadBatchPositions(activeBatch?.id);
  }, [activeBatch?.id, loadBatchPositions]);

  const otherBatches = useMemo(() => {
    if (!activeBatch) return [];
    return batches.filter((b) => b.id !== activeBatch.id);
  }, [batches, activeBatch]);

  const positionRows = useMemo(() => {
    if (!activeBatch) return [];
    return approvedPositions.filter((pos) => pos.batchId === activeBatch.id);
  }, [approvedPositions, activeBatch]);

  const totals = useMemo(() => {
    return positionRows.reduce(
      (acc, row) => ({
        quota: acc.quota + (row.quota || 0),
        registeredCount: acc.registeredCount + (row.registeredCount || 0),
        approvedCount: acc.approvedCount + (row.approvedCount || 0),
        pendingCount: acc.pendingCount + (row.pendingCount || 0),
      }),
      { quota: 0, registeredCount: 0, approvedCount: 0, pendingCount: 0 }
    );
  }, [positionRows]);

  const openCreate = () => {
    setEditingId(null);
    setForm(getDefaultBatchForm());
    setFormError('');
    setModalOpen(true);
  };

  const openEdit = (batch) => {
    setEditingId(batch.id);
    setForm({
      name: batch.name || '',
      shortName: batch.shortName || '',
      regStart: batch.regStart || '',
      regEnd: batch.regEnd || '',
      internStart: batch.internStart || '',
      internEnd: batch.internEnd || '',
      status: batch.status || 'OPEN',
      note: batch.note || '',
    });
    setFormError('');
    setModalOpen(true);
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!form.name.trim()) {
      setFormError('Vui lòng nhập tên đợt thực tập.');
      return;
    }
    if (!form.regStart || !form.regEnd || !form.internStart || !form.internEnd) {
      setFormError('Vui lòng nhập đầy đủ 4 mốc thời gian hợp lệ (định dạng dd/mm/yyyy).');
      return;
    }

    const payload = {
      name: form.name.trim(),
      shortName: form.shortName.trim() || form.name.trim(),
      regStart: form.regStart,
      regEnd: form.regEnd,
      internStart: form.internStart,
      internEnd: form.internEnd,
      status: form.status,
      note: form.note.trim(),
    };

    setSaving(true);
    try {
      if (editingId) {
        await batchApi.update(editingId, payload);
        showToast('Đã cập nhật đợt đăng ký', 'success');
      } else {
        await batchApi.create(payload);
        showToast('Đã tạo đợt đăng ký thực tập mới', 'success');
      }
      setModalOpen(false);
      await loadData();
    } catch (error) {
      setFormError(getApiErrorMessage(error, 'Không thể lưu đợt đăng ký'));
    } finally {
      setSaving(false);
    }
  };

  const handleToggleStatus = async (batch) => {
    try {
      const updated = await batchApi.toggleStatus(batch.id);
      showToast(
        updated.status === 'CLOSED'
          ? 'Đã đóng đợt đăng ký — Doanh nghiệp hiện có thể duyệt danh sách'
          : 'Đã mở lại đợt đăng ký cho sinh viên',
        'info'
      );
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể cập nhật trạng thái đợt'), 'error');
    }
  };

  const getStatusCopy = (batch) => {
    if (!batch) return { title: '', desc: '' };
    if (batch.status === 'OPEN') {
      return {
        title: `Đang trong thời gian đăng ký, hạn ${formatDateVN(batch.regEnd)}`,
        desc: 'Sinh viên còn có thể đăng ký, đổi hoặc hủy. Sau khi đóng, doanh nghiệp mới duyệt được.',
      };
    }
    if (batch.status === 'CLOSED') {
      return {
        title: `Đợt đăng ký đã đóng (hạn ${formatDateVN(batch.regEnd)})`,
        desc: 'Sinh viên không thể đăng ký, đổi hoặc hủy thêm. Doanh nghiệp đã có thể duyệt danh sách đăng ký.',
      };
    }
    return {
      title: `Đợt thực tập đã kết thúc (${formatDateVN(batch.internStart)} – ${formatDateVN(batch.internEnd)})`,
      desc: 'Đợt thực tập đã hoàn tất chấm điểm và tổng kết kết quả.',
    };
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải thông tin đợt đăng ký...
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

  const statusCopy = getStatusCopy(activeBatch);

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
          <section className="batch-status-card" aria-label="Trạng thái đợt đăng ký hiện hành">
            <div className="batch-status-info">
              <div className="position-title-row">
                <h2 className="batch-status-title">{statusCopy.title}</h2>
                <StatusBadge domain="batch" status={activeBatch.status} />
              </div>
              <p className="batch-status-desc">{statusCopy.desc}</p>
              <div className="batch-status-meta">
                <span>
                  Đăng ký:{' '}
                  <strong>
                    {formatDateVN(activeBatch.regStart)} – {formatDateVN(activeBatch.regEnd)}
                  </strong>
                </span>
                <span aria-hidden="true">·</span>
                <span>
                  Thực tập:{' '}
                  <strong>
                    {formatDateVN(activeBatch.internStart)} – {formatDateVN(activeBatch.internEnd)}
                  </strong>
                </span>
              </div>
            </div>

            {activeBatch.status !== 'COMPLETED' && (
              <div className="batch-status-action">
                <button
                  type="button"
                  className={`btn ${
                    activeBatch.status === 'OPEN' ? 'btn-outline-navy' : 'btn-primary'
                  }`}
                  onClick={() => setConfirmToggleBatch(activeBatch)}
                >
                  {activeBatch.status === 'OPEN' ? 'Đóng đợt đăng ký' : 'Mở lại đợt đăng ký'}
                </button>
                <p className="batch-status-hint">
                  Hệ thống tự đóng vào hạn; dùng để đóng sớm hoặc thử luồng duyệt
                </p>
              </div>
            )}
          </section>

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
                  title="Chưa có vị trí tuyển dụng nào được duyệt trong đợt này"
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
                        <td className="text-muted">{row.companyName}</td>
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

          {otherBatches.length > 0 && (
            <section aria-labelledby="other-batches-heading">
              <h2 id="other-batches-heading" className="batch-section-heading">
                Các đợt đăng ký khác
              </h2>
              <div className="positions-stack">
                {otherBatches.map((batch) => (
                  <article key={batch.id} className="position-card">
                    <div className="position-card-top">
                      <div>
                        <div className="position-title-row">
                          <h3 className="position-title">{batch.name}</h3>
                          <StatusBadge domain="batch" status={batch.status} />
                        </div>
                        <p className="position-meta">
                          Mã học kỳ: {batch.shortName} · Đăng ký: {formatDateVN(batch.regStart)} –{' '}
                          {formatDateVN(batch.regEnd)} · Thực tập:{' '}
                          {formatDateVN(batch.internStart)} – {formatDateVN(batch.internEnd)}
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
                ))}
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
            <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>
              Hủy
            </button>
            <button
              type="submit"
              form="batch-form"
              className="btn btn-primary"
              disabled={saving}
            >
              {saving ? 'Đang lưu...' : 'Lưu đợt đăng ký'}
            </button>
          </>
        }
      >
        <form id="batch-form" onSubmit={handleSubmit} className="form-grid" noValidate>
          {formError && (
            <div className="form-group full-width">
              <div className="eval-form-alert" role="alert" style={{ marginBottom: 0 }}>
                {formError}
              </div>
            </div>
          )}

          <div className="form-group full-width">
            <label className="form-label" htmlFor="batch-name">
              Tên đợt thực tập <span className="form-required">*</span>
            </label>
            <input
              id="batch-name"
              className="form-input"
              placeholder={`Ví dụ: Đợt thực tập tốt nghiệp Học kỳ I, ${getAcademicYearLabel()}`}
              value={form.name}
              aria-required="true"
              onChange={(e) => {
                setForm({ ...form, name: e.target.value });
                if (formError) setFormError('');
              }}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-short">
              Tên ngắn / Học kỳ
            </label>
            <input
              id="batch-short"
              className="form-input"
              placeholder={`HK II, ${getAcademicYearLabel()}`}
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
              <option value="OPEN">Đang mở đăng ký</option>
              <option value="CLOSED">Đã đóng đăng ký</option>
              <option value="COMPLETED">Đã kết thúc</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-reg-start">
              Ngày mở đăng ký <span className="form-required">*</span>
            </label>
            <DateInput
              id="batch-reg-start"
              value={form.regStart}
              onChange={(iso) => setForm({ ...form, regStart: iso })}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-reg-end">
              Hạn đăng ký <span className="form-required">*</span>
            </label>
            <DateInput
              id="batch-reg-end"
              value={form.regEnd}
              onChange={(iso) => setForm({ ...form, regEnd: iso })}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-intern-start">
              Ngày bắt đầu thực tập <span className="form-required">*</span>
            </label>
            <DateInput
              id="batch-intern-start"
              value={form.internStart}
              onChange={(iso) => setForm({ ...form, internStart: iso })}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="batch-intern-end">
              Ngày kết thúc thực tập <span className="form-required">*</span>
            </label>
            <DateInput
              id="batch-intern-end"
              value={form.internEnd}
              onChange={(iso) => setForm({ ...form, internEnd: iso })}
              required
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

      <ConfirmDialog
        isOpen={Boolean(confirmToggleBatch)}
        onClose={() => setConfirmToggleBatch(null)}
        onConfirm={() => {
          if (confirmToggleBatch) {
            handleToggleStatus(confirmToggleBatch);
          }
        }}
        title={
          confirmToggleBatch?.status === 'OPEN'
            ? `Đóng "${confirmToggleBatch?.shortName}"?`
            : `Mở lại "${confirmToggleBatch?.shortName}"?`
        }
        description={
          confirmToggleBatch?.status === 'OPEN'
            ? 'Sau khi đóng đợt đăng ký, sinh viên sẽ không thể đăng ký, đổi hoặc hủy vị trí nữa và doanh nghiệp có thể bắt đầu duyệt danh sách.'
            : 'Sau khi mở lại đợt đăng ký, sinh viên có thể tiếp tục đăng ký hoặc thay đổi vị trí; doanh nghiệp sẽ tạm dừng duyệt cho đến khi đợt đóng lại.'
        }
        confirmLabel={
          confirmToggleBatch?.status === 'OPEN' ? 'Đóng đợt đăng ký' : 'Mở lại đợt đăng ký'
        }
        danger={confirmToggleBatch?.status === 'OPEN'}
      />
    </div>
  );
}
