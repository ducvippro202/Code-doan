import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

export default function QuaTrinhThucTapPage() {
  const { positions, students, tasks, submitStudentTask } = useAppState();
  const navigate = useNavigate();

  const me = students.find((s) => s.id === 'sv-1');
  const registeredPos = positions.find((p) => p.id === (me?.positionId || 'pos-1')) || positions[0];

  const [viewTask, setViewTask] = useState(null);
  const [submitTask, setSubmitTask] = useState(null);
  const [viewSubmissionTask, setViewSubmissionTask] = useState(null);

  const [selectedFileName, setSelectedFileName] = useState('');
  const [noteInput, setNoteInput] = useState('');

  const submittedCount = tasks.filter((t) => t.studentStatus === 'Đã nộp').length;
  const progressPct = Math.round((submittedCount / Math.max(1, tasks.length)) * 100);

  const openSubmitModal = (task) => {
    setSubmitTask(task);
    setSelectedFileName(task.submissionFile || '');
    setNoteInput(task.submissionNote || '');
  };

  const handleConfirmSubmit = (event) => {
    event.preventDefault();
    if (!submitTask) return;
    submitStudentTask(
      submitTask.id,
      selectedFileName || `BaoCao_${submitTask.id}_NguyenVanAn.pdf`,
      noteInput.trim()
    );
    setSubmitTask(null);
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Quá trình thực tập</h1>
          <p className="page-subtitle">
            Nhiệm vụ, yêu cầu và bài nộp trong suốt kỳ thực tập
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => navigate('/sinhvien/ket-qua-danh-gia')}
          >
            Xem kết quả đánh giá →
          </button>
        </div>
      </div>

      <div className="card mb-6">
        <div className="card-body">
          <div className="summary-info-grid" style={{ marginTop: 0, borderTop: 0, paddingTop: 0 }}>
            <div className="detail-meta-item">
              <span className="detail-meta-label">Vị trí</span>
              <span className="detail-meta-value">{registeredPos.title}</span>
            </div>
            <div className="detail-meta-item">
              <span className="detail-meta-label">Doanh nghiệp</span>
              <span className="detail-meta-value">{registeredPos.company}</span>
            </div>
            <div className="detail-meta-item">
              <span className="detail-meta-label">Thời gian</span>
              <span className="detail-meta-value">{registeredPos.period}</span>
            </div>
          </div>

          <div className="bar-stat-head mb-4" style={{ marginBottom: '8px' }}>
            <span className="font-semibold">
              Đã nộp {submittedCount}/{tasks.length} nhiệm vụ
            </span>
            <span className="font-semibold text-primary">{progressPct}%</span>
          </div>
          <div className="progress-track">
            <div
              className={`progress-fill ${progressPct >= 60 ? 'is-high' : progressPct < 30 ? 'is-low' : ''}`}
              style={{ width: `${progressPct}%` }}
            />
          </div>
        </div>
      </div>

      <div className="positions-stack">
        {tasks.map((task) => (
          <article key={task.id} className="task-card">
            <div className="task-card-header">
              <div>
                <h2 className="position-title">{task.title}</h2>
                <p className="position-meta">
                  Deadline: <strong>{task.deadline}</strong>
                  {task.submittedAt && ` · Đã nộp ngày ${task.submittedAt}`}
                </p>
                <p className="text-secondary mt-2" style={{ marginBottom: 0, fontSize: '13px' }}>
                  {task.description}
                </p>
              </div>
              <StatusBadge status={task.studentStatus} />
            </div>

            <div className="task-card-footer">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => setViewTask(task)}
              >
                Xem yêu cầu
              </button>

              {task.studentStatus === 'Đã nộp' && (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => setViewSubmissionTask(task)}
                >
                  Xem bài nộp
                </button>
              )}

              {task.studentStatus === 'Chờ nộp' && (
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => openSubmitModal(task)}
                >
                  Nộp bài
                </button>
              )}
            </div>
          </article>
        ))}
      </div>

      {/* Modal Xem yêu cầu nhiệm vụ */}
      <Modal
        isOpen={Boolean(viewTask)}
        onClose={() => setViewTask(null)}
        title={viewTask?.title || 'Yêu cầu nhiệm vụ'}
        footer={
          <button type="button" className="btn btn-primary" onClick={() => setViewTask(null)}>
            Đóng
          </button>
        }
      >
        {viewTask && (
          <div>
            <p className="text-muted">
              Deadline: <strong>{viewTask.deadline}</strong> · Trạng thái:{' '}
              <StatusBadge status={viewTask.studentStatus} />
            </p>
            <div className="detail-section">
              <div className="detail-section-title">Mô tả tổng quan</div>
              <p className="text-secondary">{viewTask.description}</p>
            </div>
            <div className="detail-section">
              <div className="detail-section-title">Yêu cầu chi tiết cần hoàn thành</div>
              <ul className="detail-list">
                {viewTask.detailedRequirements.map((req, idx) => (
                  <li key={idx}>{req}</li>
                ))}
              </ul>
            </div>
          </div>
        )}
      </Modal>

      {/* Modal Nộp bài */}
      <Modal
        isOpen={Boolean(submitTask)}
        onClose={() => setSubmitTask(null)}
        title={`Nộp bài: ${submitTask?.title || ''}`}
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setSubmitTask(null)}
            >
              Hủy
            </button>
            <button type="submit" form="submit-task-form" className="btn btn-primary">
              Xác nhận nộp bài
            </button>
          </>
        }
      >
        {submitTask && (
          <form id="submit-task-form" onSubmit={handleConfirmSubmit}>
            <div className="form-group mb-4">
              <label className="form-label" htmlFor="task-file-input">
                Tệp báo cáo / sản phẩm đính kèm <span className="form-required">*</span>
              </label>
              <input
                id="task-file-input"
                type="file"
                className="form-input"
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (file) setSelectedFileName(file.name);
                }}
              />
              {selectedFileName && (
                <span className="form-help">Tệp đã chọn: {selectedFileName}</span>
              )}
              {!selectedFileName && (
                <span className="form-help">
                  Hỗ trợ PDF, DOCX, PPTX, DWG, ZIP (hoặc gửi nhanh tên tệp demo mặc định).
                </span>
              )}
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="task-note-input">
                Ghi chú gửi người hướng dẫn
              </label>
              <textarea
                id="task-note-input"
                className="form-textarea"
                placeholder="Nhập tóm tắt nội dung báo cáo hoặc ghi chú cho doanh nghiệp..."
                value={noteInput}
                onChange={(e) => setNoteInput(e.target.value)}
              />
            </div>
          </form>
        )}
      </Modal>

      {/* Modal Xem bài nộp */}
      <Modal
        isOpen={Boolean(viewSubmissionTask)}
        onClose={() => setViewSubmissionTask(null)}
        title={`Bài nộp: ${viewSubmissionTask?.title || ''}`}
        footer={
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => setViewSubmissionTask(null)}
          >
            Đóng
          </button>
        }
      >
        {viewSubmissionTask && (
          <div>
            <div className="detail-meta-grid" style={{ marginTop: 0 }}>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Tệp đã nộp</span>
                <span className="detail-meta-value">
                  {viewSubmissionTask.submissionFile || 'Chưa có tệp'}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Ngày nộp</span>
                <span className="detail-meta-value">
                  {viewSubmissionTask.submittedAt || '—'}
                </span>
              </div>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Ghi chú của sinh viên</div>
              <p className="text-secondary">
                {viewSubmissionTask.submissionNote || 'Không có ghi chú đính kèm.'}
              </p>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Nhận xét từ doanh nghiệp</div>
              <div className="info-banner" style={{ marginBottom: 0 }}>
                <p className="info-banner-text">
                  {viewSubmissionTask.companyFeedback ||
                    'Doanh nghiệp chưa cập nhật nhận xét cho bài nộp này.'}
                </p>
              </div>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
