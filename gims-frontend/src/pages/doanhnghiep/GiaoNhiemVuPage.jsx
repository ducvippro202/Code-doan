import React, { useCallback, useEffect, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { submissionApi, taskApi } from '../../api/gimsApi';
import DateInput from '../../components/DateInput';
import EmptyState from '../../components/EmptyState';
import { ClipboardCheckIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';
import { formatDateTimeVN, formatDateVN } from '../../utils/helpers';

const EMPTY_FORM = {
  title: '',
  deadline: '2026-02-20',
  status: 'OPEN',
  description: '',
  requirementsText: '',
};

export default function GiaoNhiemVuPage() {
  const { showToast } = useToast();

  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const [formOpen, setFormOpen] = useState(false);
  const [editingTaskId, setEditingTaskId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState('');
  const [savingTask, setSavingTask] = useState(false);

  const [selectedTask, setSelectedTask] = useState(null);
  const [feedbackDrafts, setFeedbackDrafts] = useState({});
  const [savingFeedbackId, setSavingFeedbackId] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const list = await taskApi.getCompany();
      const safeList = Array.isArray(list) ? list : [];
      setTasks(safeList);
      setSelectedTask((prev) =>
        prev ? safeList.find((t) => t.id === prev.id) || null : null
      );
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const openCreateModal = () => {
    setEditingTaskId(null);
    setForm(EMPTY_FORM);
    setFormError('');
    setFormOpen(true);
  };

  const openEditModal = (task) => {
    setEditingTaskId(task.id);
    setForm({
      title: task.title || '',
      deadline: task.deadline || '',
      status: task.status || 'OPEN',
      description: task.description || '',
      requirementsText: (task.requirements || []).join('\n'),
    });
    setFormError('');
    setFormOpen(true);
  };

  const handleSaveTask = async (event) => {
    event.preventDefault();
    if (!form.title.trim()) {
      setFormError('Vui lòng nhập tên nhiệm vụ.');
      return;
    }
    if (!form.deadline) {
      setFormError('Vui lòng nhập hoặc chọn hạn nộp hợp lệ (dd/mm/yyyy).');
      return;
    }

    const payload = {
      title: form.title.trim(),
      deadline: form.deadline,
      status: form.status,
      description: form.description.trim() || 'Thực hiện và nộp báo cáo đúng thời hạn.',
      requirements: form.requirementsText
        .split('\n')
        .map((s) => s.trim())
        .filter(Boolean),
    };

    setSavingTask(true);
    try {
      if (editingTaskId) {
        await taskApi.update(editingTaskId, payload);
        showToast('Đã cập nhật nhiệm vụ thực tập', 'success');
      } else {
        await taskApi.create(payload);
        showToast(`Đã giao nhiệm vụ mới "${payload.title}"`, 'success');
      }
      setFormOpen(false);
      await loadData();
    } catch (error) {
      setFormError(getApiErrorMessage(error, 'Không thể lưu nhiệm vụ'));
    } finally {
      setSavingTask(false);
    }
  };

  const openTaskDetail = (task) => {
    setSelectedTask(task);
    const drafts = {};
    (task.submissions || []).forEach((sub) => {
      drafts[sub.id] = sub.companyFeedback || '';
    });
    setFeedbackDrafts(drafts);
  };

  const handleSaveFeedback = async (submission) => {
    const content = (feedbackDrafts[submission.id] || '').trim();
    if (!content) {
      showToast('Vui lòng nhập nội dung nhận xét trước khi lưu', 'warning');
      return;
    }
    setSavingFeedbackId(submission.id);
    try {
      await submissionApi.saveFeedback(submission.id, content);
      showToast(`Đã lưu nhận xét cho bài nộp của ${submission.studentName}`, 'success');
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể lưu nhận xét'), 'error');
    } finally {
      setSavingFeedbackId(null);
    }
  };

  const handleDownload = async (submission) => {
    try {
      await submissionApi.download(submission.id, submission.fileName);
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể tải tệp báo cáo'), 'warning');
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách nhiệm vụ thực tập...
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
          <h1 className="page-title">Giao nhiệm vụ</h1>
          <p className="page-subtitle">
            Quản lý bài tập, báo cáo và deadline cho sinh viên thực tập
          </p>
        </div>
        <div className="page-header-actions">
          <button type="button" className="btn btn-primary" onClick={openCreateModal}>
            + Giao nhiệm vụ mới
          </button>
        </div>
      </div>

      {tasks.length === 0 ? (
        <EmptyState
          icon={<ClipboardCheckIcon size={22} />}
          title="Chưa có nhiệm vụ nào được giao"
          description="Tạo nhiệm vụ đầu tiên để sinh viên thực hiện và nộp báo cáo tiến độ."
          action={
            <button type="button" className="btn btn-primary" onClick={openCreateModal}>
              + Giao nhiệm vụ mới
            </button>
          }
        />
      ) : (
        <div className="positions-stack">
          {tasks.map((task) => (
            <article key={task.id} className="task-card">
              <div className="task-card-header">
                <div>
                  <h2 className="position-title">{task.title}</h2>
                  <p className="position-meta">
                    Deadline: <strong>{formatDateVN(task.deadline)}</strong> · {task.submittedCount}/
                    {task.totalAssigned} đã nộp
                  </p>
                  <p className="text-secondary mt-2" style={{ marginBottom: 0, fontSize: '13px' }}>
                    {task.description}
                  </p>
                </div>
                <StatusBadge domain="task" status={task.status} />
              </div>

              <div className="task-card-footer">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => openTaskDetail(task)}
                >
                  Xem yêu cầu &amp; bài nộp ({task.submittedCount})
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => openEditModal(task)}
                >
                  Chỉnh sửa
                </button>
              </div>
            </article>
          ))}
        </div>
      )}

      {/* Modal Tạo / Chỉnh sửa nhiệm vụ */}
      <Modal
        isOpen={formOpen}
        onClose={() => setFormOpen(false)}
        title={editingTaskId ? 'Chỉnh sửa nhiệm vụ' : 'Giao nhiệm vụ mới'}
        footer={
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setFormOpen(false)}>
              Hủy
            </button>
            <button
              type="submit"
              form="company-task-form"
              className="btn btn-primary"
              disabled={savingTask}
            >
              {savingTask ? 'Đang lưu...' : editingTaskId ? 'Lưu thay đổi' : 'Giao nhiệm vụ'}
            </button>
          </>
        }
      >
        <form id="company-task-form" onSubmit={handleSaveTask} className="form-grid" noValidate>
          {formError && (
            <div className="form-group full-width">
              <div className="eval-form-alert" role="alert" style={{ marginBottom: 0 }}>
                {formError}
              </div>
            </div>
          )}

          <div className="form-group full-width">
            <label className="form-label" htmlFor="new-task-title">
              Tên nhiệm vụ / báo cáo <span className="form-required">*</span>
            </label>
            <input
              id="new-task-title"
              className="form-input"
              placeholder="Ví dụ: Báo cáo tuần 3 – Tính toán thủy lực trên HEC-RAS"
              value={form.title}
              onChange={(e) => {
                setForm({ ...form, title: e.target.value });
                if (formError) setFormError('');
              }}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="new-task-deadline">
              Hạn nộp (Deadline) <span className="form-required">*</span>
            </label>
            <DateInput
              id="new-task-deadline"
              value={form.deadline}
              onChange={(iso) => {
                setForm({ ...form, deadline: iso });
                if (formError) setFormError('');
              }}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="new-task-status">
              Trạng thái mở nộp
            </label>
            <select
              id="new-task-status"
              className="form-select"
              value={form.status}
              onChange={(e) => setForm({ ...form, status: e.target.value })}
            >
              <option value="OPEN">Đang mở (SV nộp được ngay)</option>
              <option value="UPCOMING">Sắp mở</option>
              <option value="CLOSED">Đã đóng</option>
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

      {/* Modal Xem yêu cầu & Nhận xét bài nộp của TẤT CẢ sinh viên */}
      <Modal
        isOpen={Boolean(selectedTask)}
        onClose={() => setSelectedTask(null)}
        title={selectedTask?.title || 'Chi tiết nhiệm vụ'}
        size="lg"
        footer={
          <button type="button" className="btn btn-primary" onClick={() => setSelectedTask(null)}>
            Đóng
          </button>
        }
      >
        {selectedTask && (
          <div>
            <p className="text-muted">
              Deadline: <strong>{formatDateVN(selectedTask.deadline)}</strong> · Đã nộp:{' '}
              <strong>
                {selectedTask.submittedCount}/{selectedTask.totalAssigned}
              </strong>{' '}
              · <StatusBadge domain="task" status={selectedTask.status} />
            </p>

            <div className="detail-section">
              <div className="detail-section-title">Yêu cầu nhiệm vụ</div>
              <ul className="detail-list">
                {(selectedTask.requirements?.length
                  ? selectedTask.requirements
                  : [selectedTask.description]
                ).map((req, idx) => (
                  <li key={idx}>{req}</li>
                ))}
              </ul>
            </div>

            <div className="detail-section mt-6">
              <div className="detail-section-title">
                Danh sách bài nộp của sinh viên ({selectedTask.submissions?.length || 0})
              </div>

              {!selectedTask.submissions || selectedTask.submissions.length === 0 ? (
                <p className="text-muted">Chưa có sinh viên nào nộp bài cho nhiệm vụ này.</p>
              ) : (
                <div className="positions-stack">
                  {selectedTask.submissions.map((sub) => (
                    <div key={sub.id} className="card">
                      <div className="card-body">
                        <div className="position-card-top">
                          <div>
                            <div className="font-semibold text-primary">
                              {sub.studentName} ({sub.studentCode})
                            </div>
                            <div className="text-muted" style={{ fontSize: '12px' }}>
                              Tệp: <strong>{sub.fileName}</strong> · Nộp lúc{' '}
                              {formatDateTimeVN(sub.submittedAt)}
                            </div>
                          </div>
                          <div className="position-actions">
                            <StatusBadge domain="submission" status={sub.status} />
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() => handleDownload(sub)}
                            >
                              Tải tệp
                            </button>
                          </div>
                        </div>

                        {sub.studentNote && (
                          <p className="text-secondary mt-2" style={{ fontSize: '13px' }}>
                            <em>Ghi chú SV:</em> {sub.studentNote}
                          </p>
                        )}

                        <div className="form-group mt-4">
                          <label className="form-label" htmlFor={`feedback-${sub.id}`}>
                            Nhận xét của doanh nghiệp
                          </label>
                          <textarea
                            id={`feedback-${sub.id}`}
                            className="form-textarea"
                            placeholder="Nhập nhận xét góp ý cho bài nộp..."
                            value={feedbackDrafts[sub.id] ?? ''}
                            onChange={(e) =>
                              setFeedbackDrafts((prev) => ({
                                ...prev,
                                [sub.id]: e.target.value,
                              }))
                            }
                          />
                        </div>
                        <div className="mt-2">
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            disabled={savingFeedbackId === sub.id}
                            onClick={() => handleSaveFeedback(sub)}
                          >
                            {savingFeedbackId === sub.id ? 'Đang lưu...' : 'Lưu nhận xét'}
                          </button>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
