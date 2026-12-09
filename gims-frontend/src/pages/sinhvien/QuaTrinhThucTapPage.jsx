import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { applicationApi, submissionApi, taskApi } from '../../api/gimsApi';
import EmptyState from '../../components/EmptyState';
import { ClipboardCheckIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';
import { formatDateTimeVN, formatDateVN } from '../../utils/helpers';

export default function QuaTrinhThucTapPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [application, setApplication] = useState(null);
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const [viewTask, setViewTask] = useState(null);
  const [submitTask, setSubmitTask] = useState(null);
  const [viewSubmissionTask, setViewSubmissionTask] = useState(null);

  const [selectedFile, setSelectedFile] = useState(null);
  const [noteInput, setNoteInput] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const [myApp, myTasks] = await Promise.all([
        applicationApi.getMy().catch(() => null),
        taskApi.getMy().catch(() => []),
      ]);
      setApplication(myApp || null);
      setTasks(Array.isArray(myTasks) ? myTasks : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const openSubmitModal = (task) => {
    setSubmitTask(task);
    setSelectedFile(null);
    setNoteInput(task.mySubmission?.studentNote || '');
  };

  const handleConfirmSubmit = async (event) => {
    event.preventDefault();
    if (!submitTask) return;
    if (!selectedFile) {
      showToast('Vui lòng chọn tệp báo cáo để tải lên', 'warning');
      return;
    }

    setSubmitting(true);
    try {
      await submissionApi.submit(submitTask.id, selectedFile, noteInput.trim());
      showToast('Nộp báo cáo thực tập thành công', 'success');
      setSubmitTask(null);
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Nộp bài thất bại'), 'error');
    } finally {
      setSubmitting(false);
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
        Đang tải quá trình thực tập...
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

  if (!application || application.status !== 'APPROVED') {
    const isPending = application?.status === 'PENDING';
    const isRejected = application?.status === 'REJECTED';
    return (
      <div>
        <div className="page-header">
          <div>
            <h1 className="page-title">Quá trình thực tập</h1>
            <p className="page-subtitle">
              Nhiệm vụ, yêu cầu và bài nộp trong suốt kỳ thực tập
            </p>
          </div>
        </div>
        <EmptyState
          icon={<ClipboardCheckIcon size={22} />}
          title={
            isPending
              ? 'Hồ sơ đăng ký đang chờ doanh nghiệp duyệt'
              : isRejected
              ? 'Hồ sơ đăng ký chưa được doanh nghiệp tiếp nhận'
              : 'Chưa có dữ liệu quá trình thực tập'
          }
          description={
            isPending
              ? `Bạn đã đăng ký vị trí "${application.positionTitle}" tại ${application.companyName}. Chỉ sau khi doanh nghiệp duyệt tiếp nhận, danh sách nhiệm vụ và chức năng nộp báo cáo mới được mở.`
              : isRejected
              ? `Hồ sơ tại ${application.companyName} đã bị từ chối. Vui lòng hủy hồ sơ cũ và đăng ký vị trí phù hợp khác (nếu đợt đăng ký vẫn đang mở).`
              : 'Bạn cần đăng ký vị trí thực tập và được doanh nghiệp duyệt tiếp nhận để nhận nhiệm vụ và nộp báo cáo.'
          }
          action={
            <button
              type="button"
              className="btn btn-primary"
              onClick={() =>
                navigate(
                  application ? '/sinhvien/ho-so-dang-ky' : '/sinhvien/tim-vi-tri-thuc-tap'
                )
              }
            >
              {application ? 'Xem hồ sơ đăng ký' : 'Tìm vị trí thực tập'}
            </button>
          }
        />
      </div>
    );
  }

  const submittedCount = tasks.filter((t) => Boolean(t.mySubmission)).length;
  const progressPct = tasks.length > 0 ? Math.round((submittedCount / tasks.length) * 100) : 0;

  const resolveStudentTaskStatus = (task) => {
    if (task.mySubmission) return task.mySubmission.status;
    if (task.status === 'UPCOMING') return 'NOT_OPEN';
    return 'NOT_SUBMITTED';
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
              <span className="detail-meta-value">{application.positionTitle}</span>
            </div>
            <div className="detail-meta-item">
              <span className="detail-meta-label">Doanh nghiệp</span>
              <span className="detail-meta-value">{application.companyName}</span>
            </div>
            <div className="detail-meta-item">
              <span className="detail-meta-label">Thời gian</span>
              <span className="detail-meta-value">{application.periodText || '—'}</span>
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
              className={`progress-fill ${
                progressPct >= 60 ? 'is-high' : progressPct < 30 ? 'is-low' : ''
              }`}
              style={{ width: `${progressPct}%` }}
            />
          </div>
        </div>
      </div>

      {tasks.length === 0 ? (
        <EmptyState
          icon={<ClipboardCheckIcon size={22} />}
          title="Doanh nghiệp chưa giao nhiệm vụ nào"
          description="Khi doanh nghiệp tạo nhiệm vụ hoặc mốc báo cáo mới, danh sách sẽ tự động hiển thị tại đây."
        />
      ) : (
        <div className="positions-stack">
          {tasks.map((task) => {
            const subStatus = resolveStudentTaskStatus(task);
            const hasSubmitted = Boolean(task.mySubmission);
            const canSubmit = task.status === 'OPEN';

            return (
              <article key={task.id} className="task-card">
                <div className="task-card-header">
                  <div>
                    <h2 className="position-title">{task.title}</h2>
                    <p className="position-meta">
                      Deadline: <strong>{formatDateVN(task.deadline)}</strong>
                      {task.positionTitle ? ` · Vị trí: ${task.positionTitle}` : ' · Áp dụng chung'}
                      {hasSubmitted &&
                        ` · Đã nộp lúc ${formatDateTimeVN(task.mySubmission.submittedAt)}`}
                    </p>
                    <p className="text-secondary mt-2" style={{ marginBottom: 0, fontSize: '13px' }}>
                      {task.description}
                    </p>
                  </div>
                  <StatusBadge domain="submission" status={subStatus} />
                </div>

                <div className="task-card-footer">
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => setViewTask(task)}
                  >
                    Xem yêu cầu
                  </button>

                  {hasSubmitted && (
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => setViewSubmissionTask(task)}
                    >
                      Xem bài nộp
                    </button>
                  )}

                  {canSubmit && (
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={() => openSubmitModal(task)}
                    >
                      {hasSubmitted ? 'Nộp lại bài' : 'Nộp bài'}
                    </button>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}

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
              Deadline: <strong>{formatDateVN(viewTask.deadline)}</strong> · Trạng thái:{' '}
              <StatusBadge domain="submission" status={resolveStudentTaskStatus(viewTask)} />
            </p>
            <div className="detail-section">
              <div className="detail-section-title">Mô tả tổng quan</div>
              <p className="text-secondary">{viewTask.description}</p>
            </div>
            <div className="detail-section">
              <div className="detail-section-title">Yêu cầu chi tiết cần hoàn thành</div>
              <ul className="detail-list">
                {(viewTask.requirements || []).map((req, idx) => (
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
            <button
              type="submit"
              form="submit-task-form"
              className="btn btn-primary"
              disabled={submitting}
            >
              {submitting ? 'Đang tải lên...' : 'Xác nhận nộp bài'}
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
                accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.dwg,.zip,.rar,.png,.jpg,.jpeg"
                onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
                required
              />
              <span className="form-help">
                {selectedFile
                  ? `Tệp đã chọn: ${selectedFile.name}`
                  : 'Hỗ trợ PDF, DOCX, PPTX, XLSX, DWG, ZIP, RAR, PNG, JPG (tối đa 20MB).'}
              </span>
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
          <>
            {viewSubmissionTask?.mySubmission && (
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => handleDownload(viewSubmissionTask.mySubmission)}
              >
                Tải tệp đã nộp
              </button>
            )}
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => setViewSubmissionTask(null)}
            >
              Đóng
            </button>
          </>
        }
      >
        {viewSubmissionTask?.mySubmission && (
          <div>
            <div className="detail-meta-grid" style={{ marginTop: 0 }}>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Tệp đã nộp</span>
                <span className="detail-meta-value">
                  {viewSubmissionTask.mySubmission.fileName}
                </span>
              </div>
              <div className="detail-meta-item">
                <span className="detail-meta-label">Thời điểm nộp</span>
                <span className="detail-meta-value">
                  {formatDateTimeVN(viewSubmissionTask.mySubmission.submittedAt)}
                </span>
              </div>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Ghi chú của sinh viên</div>
              <p className="text-secondary">
                {viewSubmissionTask.mySubmission.studentNote || 'Không có ghi chú đính kèm.'}
              </p>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Nhận xét từ doanh nghiệp</div>
              <div className="info-banner" style={{ marginBottom: 0 }}>
                <p className="info-banner-text">
                  {viewSubmissionTask.mySubmission.companyFeedback ||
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
