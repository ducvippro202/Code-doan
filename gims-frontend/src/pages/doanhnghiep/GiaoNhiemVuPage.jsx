import React, { useState } from 'react';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

export default function GiaoNhiemVuPage() {
  const { tasks, createCompanyTask, saveTaskFeedback } = useAppState();

  const [createOpen, setCreateOpen] = useState(false);
  const [selectedTask, setSelectedTask] = useState(null);
  const [feedbackInput, setFeedbackInput] = useState('');

  const [form, setForm] = useState({
    title: '',
    deadline: '20/02/2026',
    companyStatus: 'Đang mở',
    description: '',
    requirementsText: '',
  });

  const handleCreateSubmit = (event) => {
    event.preventDefault();
    if (!form.title.trim()) return;
    createCompanyTask({
      title: form.title.trim(),
      deadline: form.deadline.trim() || '20/02/2026',
      companyStatus: form.companyStatus,
      description: form.description.trim() || 'Thực hiện và nộp báo cáo đúng thời hạn.',
      detailedRequirements: form.requirementsText
        .split('\n')
        .map((s) => s.trim())
        .filter(Boolean),
    });
    setForm({
      title: '',
      deadline: '20/02/2026',
      companyStatus: 'Đang mở',
      description: '',
      requirementsText: '',
    });
    setCreateOpen(false);
  };

  const openTaskDetail = (task) => {
    setSelectedTask(task);
    setFeedbackInput(task.companyFeedback || '');
  };

  const handleSaveFeedback = () => {
    if (!selectedTask) return;
    saveTaskFeedback(selectedTask.id, feedbackInput.trim());
    setSelectedTask((prev) => (prev ? { ...prev, companyFeedback: feedbackInput.trim() } : null));
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Giao nhiệm vụ</h1>
          <p className="page-subtitle">
            Quản lý bài tập, báo cáo và deadline cho sinh viên
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => setCreateOpen(true)}
          >
            + Giao nhiệm vụ mới
          </button>
        </div>
      </div>

      <div className="positions-stack">
        {tasks.map((task) => (
          <article key={task.id} className="task-card">
            <div className="task-card-header">
              <div>
                <h2 className="position-title">{task.title}</h2>
                <p className="position-meta">
                  Deadline: <strong>{task.deadline}</strong> · {task.submittedCount}/
                  {task.totalAssigned} đã nộp
                </p>
                <p className="text-secondary mt-2" style={{ marginBottom: 0, fontSize: '13px' }}>
                  {task.description}
                </p>
              </div>
              <StatusBadge status={task.companyStatus} />
            </div>

            <div className="task-card-footer">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => openTaskDetail(task)}
              >
                Xem yêu cầu &amp; bài nộp
              </button>
            </div>
          </article>
        ))}
      </div>

      {/* Modal Giao nhiệm vụ mới */}
      <Modal
        isOpen={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Giao nhiệm vụ mới"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setCreateOpen(false)}
            >
              Hủy
            </button>
            <button type="submit" form="create-task-form" className="btn btn-primary">
              Giao nhiệm vụ
            </button>
          </>
        }
      >
        <form id="create-task-form" onSubmit={handleCreateSubmit} className="form-grid">
          <div className="form-group full-width">
            <label className="form-label" htmlFor="new-task-title">
              Tên nhiệm vụ / báo cáo <span className="form-required">*</span>
            </label>
            <input
              id="new-task-title"
              className="form-input"
              placeholder="Ví dụ: Báo cáo tuần 3 – Tính toán thủy lực trên HEC-RAS"
              value={form.title}
              onChange={(e) => setForm({ ...form, title: e.target.value })}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="new-task-deadline">
              Hạn nộp (Deadline)
            </label>
            <input
              id="new-task-deadline"
              className="form-input"
              placeholder="dd/mm/yyyy"
              value={form.deadline}
              onChange={(e) => setForm({ ...form, deadline: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="new-task-status">
              Trạng thái mở nộp
            </label>
            <select
              id="new-task-status"
              className="form-select"
              value={form.companyStatus}
              onChange={(e) => setForm({ ...form, companyStatus: e.target.value })}
            >
              <option value="Đang mở">Đang mở (SV nộp được ngay)</option>
              <option value="Sắp mở">Sắp mở</option>
            </select>
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="new-task-desc">
              Mô tả ngắn
            </label>
            <textarea
              id="new-task-desc"
              className="form-textarea"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="new-task-req">
              Yêu cầu chi tiết (mỗi dòng một mục)
            </label>
            <textarea
              id="new-task-req"
              className="form-textarea"
              value={form.requirementsText}
              onChange={(e) => setForm({ ...form, requirementsText: e.target.value })}
            />
          </div>
        </form>
      </Modal>

      {/* Modal Xem yêu cầu & Nhận xét bài nộp */}
      <Modal
        isOpen={Boolean(selectedTask)}
        onClose={() => setSelectedTask(null)}
        title={selectedTask?.title || 'Chi tiết nhiệm vụ'}
        size="lg"
        footer={
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => setSelectedTask(null)}
          >
            Đóng
          </button>
        }
      >
        {selectedTask && (
          <div>
            <p className="text-muted">
              Deadline: <strong>{selectedTask.deadline}</strong> · Đã nộp:{' '}
              <strong>
                {selectedTask.submittedCount}/{selectedTask.totalAssigned}
              </strong>
            </p>

            <div className="detail-section">
              <div className="detail-section-title">Yêu cầu nhiệm vụ</div>
              <ul className="detail-list">
                {(selectedTask.detailedRequirements?.length
                  ? selectedTask.detailedRequirements
                  : [selectedTask.description]
                ).map((req, idx) => (
                  <li key={idx}>{req}</li>
                ))}
              </ul>
            </div>

            <div className="detail-section mt-6">
              <div className="detail-section-title">
                Bài nộp của sinh viên Nguyễn Văn An (2051060123)
              </div>
              {selectedTask.studentStatus === 'Đã nộp' ? (
                <div className="card">
                  <div className="card-body">
                    <div className="bar-stat-head mb-4">
                      <span className="font-semibold text-primary">
                        {selectedTask.submissionFile}
                      </span>
                      <span className="text-muted">Nộp ngày {selectedTask.submittedAt}</span>
                    </div>
                    <p className="text-secondary" style={{ fontSize: '13px' }}>
                      {selectedTask.submissionNote || 'Không có ghi chú.'}
                    </p>

                    <div className="form-group mt-4">
                      <label className="form-label" htmlFor="company-feedback">
                        Nhận xét của doanh nghiệp
                      </label>
                      <textarea
                        id="company-feedback"
                        className="form-textarea"
                        placeholder="Nhập nhận xét góp ý cho bài nộp..."
                        value={feedbackInput}
                        onChange={(e) => setFeedbackInput(e.target.value)}
                      />
                    </div>
                    <div className="mt-2">
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        onClick={handleSaveFeedback}
                      >
                        Lưu nhận xét
                      </button>
                    </div>
                  </div>
                </div>
              ) : (
                <p className="text-muted">Sinh viên chưa nộp bài cho nhiệm vụ này.</p>
              )}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
