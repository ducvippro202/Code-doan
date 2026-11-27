import React, { useState } from 'react';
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

export default function DotDangKyPage() {
  const { batches, saveBatch, toggleBatchStatus } = useAppState();
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_BATCH);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_BATCH);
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
    setModalOpen(true);
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    if (!form.name.trim()) return;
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

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Đợt đăng ký</h1>
          <p className="page-subtitle">
            Quản lý thời gian mở đăng ký và kế hoạch thực tập tốt nghiệp theo học kỳ
          </p>
        </div>
        <div className="page-header-actions">
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            + Tạo đợt đăng ký mới
          </button>
        </div>
      </div>

      <div className="positions-stack">
        {batches.map((batch) => (
          <article key={batch.id} className="position-card">
            <div className="position-card-top">
              <div>
                <div className="position-title-row">
                  <h2 className="position-title">{batch.name}</h2>
                  <StatusBadge
                    status={batch.status}
                    label={
                      batch.status === 'open'
                        ? 'Đang mở đăng ký'
                        : batch.status === 'closed'
                        ? 'Đã đóng đăng ký'
                        : 'Đã kết thúc'
                    }
                  />
                </div>
                <p className="position-meta">Mã học kỳ: {batch.shortName}</p>
              </div>

              <div className="position-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => openEdit(batch)}
                >
                  Chỉnh sửa
                </button>
                {batch.status !== 'completed' && (
                  <button
                    type="button"
                    className={`btn btn-sm ${
                      batch.status === 'open' ? 'btn-danger-outline' : 'btn-success'
                    }`}
                    onClick={() => toggleBatchStatus(batch.id)}
                  >
                    {batch.status === 'open' ? 'Đóng đăng ký' : 'Mở đăng ký'}
                  </button>
                )}
              </div>
            </div>

            <div className="summary-info-grid">
              <div className="detail-meta-item">
                <span className="detail-meta-label">Thời gian đăng ký</span>
                <span className="detail-meta-value">
                  {batch.regStart} – {batch.regEnd}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Thời gian thực tập</span>
                <span className="detail-meta-value">
                  {batch.internStart} – {batch.internEnd}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Quy định đăng ký</span>
                <span className="detail-meta-value">Tối đa 1 vị trí / sinh viên</span>
              </div>
            </div>

            {batch.note && (
              <p className="text-secondary" style={{ fontSize: '13px', marginBottom: 0 }}>
                {batch.note}
              </p>
            )}
          </article>
        ))}
      </div>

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
        <form id="batch-form" onSubmit={handleSubmit} className="form-grid">
          <div className="form-group full-width">
            <label className="form-label" htmlFor="batch-name">
              Tên đợt thực tập <span className="form-required">*</span>
            </label>
            <input
              id="batch-name"
              className="form-input"
              placeholder="Ví dụ: Đợt thực tập tốt nghiệp Học kỳ I, 2026–2027"
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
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
              value={form.note}
              onChange={(e) => setForm({ ...form, note: e.target.value })}
            />
          </div>
        </form>
      </Modal>
    </div>
  );
}
