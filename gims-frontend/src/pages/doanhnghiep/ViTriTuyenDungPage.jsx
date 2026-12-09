import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getApiErrorMessage } from '../../api/axiosClient';
import { batchApi, majorApi, positionApi } from '../../api/gimsApi';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { BriefcaseIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { FIELD_OPTIONS } from '../../constants/evaluation';
import { useToast } from '../../context/ToastContext';
import { formatDateVN } from '../../utils/helpers';

const POSITION_FIELDS = FIELD_OPTIONS.filter((f) => f !== 'Tất cả lĩnh vực');

const EMPTY_FORM = {
  title: '',
  majorId: '',
  fieldName: POSITION_FIELDS[0] || 'Thiết kế thủy lợi',
  quota: 3,
  location: 'Hà Nội',
  duration: '3 tháng',
  mentorName: '',
  skillsText: '',
  description: '',
  responsibilitiesText: '',
  requirementsText: '',
};

export default function ViTriTuyenDungPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [positions, setPositions] = useState([]);
  const [majors, setMajors] = useState([]);
  const [activeBatch, setActiveBatch] = useState(null);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [editingStatus, setEditingStatus] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);
  const [recallTarget, setRecallTarget] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const [posList, majorList, batchData] = await Promise.all([
        positionApi.getMyCompany(),
        majorApi.getAll(),
        batchApi.getActive().catch(() => null),
      ]);
      setPositions(Array.isArray(posList) ? posList : []);
      setMajors(Array.isArray(majorList) ? majorList : []);
      setActiveBatch(batchData);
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
    setEditingId(null);
    setEditingStatus(null);
    setForm({
      ...EMPTY_FORM,
      majorId: majors[0]?.id ? String(majors[0].id) : '',
    });
    setFormError('');
    setModalOpen(true);
  };

  const openEditModal = (pos) => {
    setEditingId(pos.id);
    setEditingStatus(pos.status);
    setForm({
      title: pos.title || '',
      majorId: pos.majorId ? String(pos.majorId) : majors[0]?.id ? String(majors[0].id) : '',
      fieldName: pos.fieldName || POSITION_FIELDS[0],
      quota: pos.quota || 1,
      location: pos.location || 'Hà Nội',
      duration: pos.duration || '3 tháng',
      mentorName: pos.mentorName || '',
      skillsText: (pos.skills || []).join(', '),
      description: pos.description || '',
      responsibilitiesText: (pos.responsibilities || []).join('\n'),
      requirementsText: (pos.requirements || []).join('\n'),
    });
    setFormError('');
    setModalOpen(true);
  };

  const handleSave = async (submitForApproval) => {
    if (!form.title.trim()) {
      setFormError('Vui lòng nhập tên vị trí tuyển dụng.');
      return;
    }
    if (!form.majorId) {
      setFormError('Vui lòng chọn chuyên ngành đào tạo.');
      return;
    }
    const quotaNum = Number(form.quota);
    if (Number.isNaN(quotaNum) || quotaNum < 1) {
      setFormError('Chỉ tiêu phải lớn hơn hoặc bằng 1.');
      return;
    }

    const payload = {
      title: form.title.trim(),
      majorId: Number(form.majorId),
      fieldName: form.fieldName,
      quota: quotaNum,
      location: form.location.trim() || 'Hà Nội',
      duration: form.duration,
      mentorName: form.mentorName.trim(),
      skills: form.skillsText
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean),
      description: form.description.trim() || 'Thực tập chuyên môn tại doanh nghiệp.',
      responsibilities: form.responsibilitiesText
        .split('\n')
        .map((s) => s.trim())
        .filter(Boolean),
      requirements: form.requirementsText
        .split('\n')
        .map((s) => s.trim())
        .filter(Boolean),
      submitForApproval,
    };

    setSaving(true);
    try {
      if (editingId) {
        await positionApi.update(editingId, payload);
        showToast(
          submitForApproval
            ? 'Đã cập nhật và gửi vị trí tới Khoa duyệt lại'
            : editingStatus === 'APPROVED'
            ? 'Đã lưu bản nháp — vị trí tạm ẩn khỏi sinh viên cho đến khi gửi Khoa duyệt lại'
            : 'Đã lưu thay đổi vào bản nháp vị trí tuyển dụng',
          'success'
        );
      } else {
        await positionApi.create(payload);
        showToast(
          submitForApproval
            ? 'Đã gửi vị trí tuyển dụng tới Khoa để duyệt'
            : 'Đã lưu bản nháp vị trí tuyển dụng',
          'success'
        );
      }
      setModalOpen(false);
      await loadData();
    } catch (error) {
      setFormError(getApiErrorMessage(error, 'Không thể lưu vị trí tuyển dụng'));
    } finally {
      setSaving(false);
    }
  };

  const handleSubmitForApproval = async (pos) => {
    try {
      await positionApi.submit(pos.id);
      showToast(`Đã gửi vị trí "${pos.title}" cho Khoa duyệt`, 'info');
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể gửi duyệt vị trí'), 'error');
    }
  };

  const handleRecall = async () => {
    if (!recallTarget) return;
    try {
      await positionApi.recall(recallTarget.id);
      showToast(`Đã thu hồi vị trí "${recallTarget.title}"`, 'warning');
      await loadData();
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể thu hồi vị trí'), 'error');
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách vị trí tuyển dụng...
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
          <h1 className="page-title">Vị trí tuyển dụng</h1>
          <p className="page-subtitle">
            Vị trí chỉ hiển thị cho sinh viên sau khi Khoa duyệt
          </p>
        </div>
        <div className="page-header-actions">
          <button type="button" className="btn btn-primary" onClick={openCreateModal}>
            + Đăng vị trí mới
          </button>
        </div>
      </div>

      {positions.length === 0 ? (
        <EmptyState
          icon={<BriefcaseIcon size={22} />}
          title="Doanh nghiệp chưa đăng vị trí thực tập nào"
          description="Nhấn nút Đăng vị trí mới để tạo tin tuyển thực tập sinh gửi Khoa phê duyệt."
          action={
            <button type="button" className="btn btn-primary" onClick={openCreateModal}>
              + Đăng vị trí mới
            </button>
          }
        />
      ) : (
        <div className="positions-stack">
          {positions.map((pos) => (
            <article key={pos.id} className="position-card">
              <div className="position-card-top">
                <div>
                  <div className="position-title-row">
                    <h2 className="position-title">{pos.title}</h2>
                    <StatusBadge domain="position" status={pos.status} />
                  </div>
                  <p className="position-meta">
                    {pos.majorName} · {pos.fieldName} · {pos.location} · {pos.duration}
                  </p>
                </div>

                <div className="position-actions">
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => openEditModal(pos)}
                  >
                    Chỉnh sửa
                  </button>
                  {(pos.status === 'DRAFT' || pos.status === 'REJECTED') && (
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={() => handleSubmitForApproval(pos)}
                    >
                      Gửi Khoa duyệt
                    </button>
                  )}
                  {pos.status === 'APPROVED' && (
                    <button
                      type="button"
                      className="btn btn-danger-outline btn-sm"
                      onClick={() => setRecallTarget(pos)}
                    >
                      Thu hồi
                    </button>
                  )}
                  {pos.status === 'CLOSED' && (
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={() => handleSubmitForApproval(pos)}
                    >
                      Mở lại / Gửi duyệt
                    </button>
                  )}
                </div>
              </div>

              {pos.status === 'REJECTED' && pos.rejectionReason && (
                <div className="eval-form-alert mt-4" style={{ marginBottom: 0 }}>
                  <strong>Lý do Khoa từ chối:</strong> {pos.rejectionReason}
                </div>
              )}

              <div className="detail-section">
                <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
                <ul className="detail-list">
                  {(pos.requirements || []).map((req, idx) => (
                    <li key={idx}>{req}</li>
                  ))}
                </ul>
              </div>

              <div className="skill-tags mt-4">
                {(pos.skills || []).map((skill) => (
                  <span key={skill} className="skill-tag">
                    {skill}
                  </span>
                ))}
              </div>

              <div className="position-stats-row">
                <div className="position-stat-box">
                  <div className="position-stat-num">{pos.quota}</div>
                  <div className="position-stat-label">Chỉ tiêu</div>
                </div>
                <button
                  type="button"
                  className="position-stat-box"
                  style={{ cursor: 'pointer', font: 'inherit' }}
                  onClick={() => navigate('/doanhnghiep/duyet-dang-ky')}
                >
                  <div className="position-stat-num">{pos.registeredCount}</div>
                  <div className="position-stat-label">Sinh viên đăng ký</div>
                </button>
                <div className="position-stat-box">
                  <div className="position-stat-num">{pos.approvedCount}</div>
                  <div className="position-stat-label">Đã duyệt</div>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}

      {/* Modal Đăng / Chỉnh sửa vị trí thực tập */}
      <Modal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editingId ? 'Chỉnh sửa vị trí thực tập' : 'Đăng vị trí thực tập mới'}
        size="lg"
        footer={
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setModalOpen(false)}
            >
              Hủy
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={saving}
              onClick={() => handleSave(false)}
            >
              Lưu nháp
            </button>
            <button
              type="button"
              className="btn btn-primary"
              disabled={saving}
              onClick={() => handleSave(true)}
            >
              {saving ? 'Đang lưu...' : 'Gửi Khoa duyệt'}
            </button>
          </>
        }
      >
        {editingStatus === 'APPROVED' && (
          <div className="info-banner mb-4" role="status">
            <p className="info-banner-text">
              <strong>Lưu ý duyệt lại:</strong> Vị trí này đã được Khoa duyệt. Mọi chỉnh sửa đều cần
              Khoa phê duyệt lại — bấm <strong>Lưu nháp</strong> sẽ đưa vị trí về trạng thái Bản
              nháp (tạm ẩn khỏi sinh viên), bấm <strong>Gửi Khoa duyệt</strong> sẽ chuyển sang Chờ
              Khoa duyệt.
            </p>
          </div>
        )}

        {formError && (
          <div className="eval-form-alert" role="alert">
            {formError}
          </div>
        )}

        <div className="form-grid">
          <div className="form-group full-width">
            <label className="form-label" htmlFor="pos-title">
              Tên vị trí <span className="form-required">*</span>
            </label>
            <input
              id="pos-title"
              className="form-input"
              placeholder="Ví dụ: Kỹ sư Thiết kế Thủy lợi"
              value={form.title}
              onChange={(e) => {
                setForm({ ...form, title: e.target.value });
                if (formError) setFormError('');
              }}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="pos-major">
              Chuyên ngành đào tạo <span className="form-required">*</span>
            </label>
            <select
              id="pos-major"
              className="form-select"
              value={form.majorId}
              onChange={(e) => setForm({ ...form, majorId: e.target.value })}
            >
              {majors.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="pos-field">
              Nhóm lĩnh vực
            </label>
            <select
              id="pos-field"
              className="form-select"
              value={form.fieldName}
              onChange={(e) => setForm({ ...form, fieldName: e.target.value })}
            >
              {POSITION_FIELDS.map((f) => (
                <option key={f} value={f}>
                  {f}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="pos-quota">
              Số lượng chỉ tiêu
            </label>
            <input
              id="pos-quota"
              type="number"
              min="1"
              max="50"
              className="form-input"
              value={form.quota}
              onChange={(e) => setForm({ ...form, quota: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="pos-location">
              Địa điểm làm việc
            </label>
            <input
              id="pos-location"
              className="form-input"
              value={form.location}
              onChange={(e) => setForm({ ...form, location: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="pos-duration">
              Thời gian thực tập
            </label>
            <select
              id="pos-duration"
              className="form-select"
              value={form.duration}
              onChange={(e) => setForm({ ...form, duration: e.target.value })}
            >
              <option value="3 tháng">3 tháng</option>
              <option value="4 tháng">4 tháng</option>
              <option value="6 tháng">6 tháng</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="pos-mentor">
              Người hướng dẫn tại doanh nghiệp
            </label>
            <input
              id="pos-mentor"
              className="form-input"
              placeholder="Ví dụ: ThS. Nguyễn Hoàng Long"
              value={form.mentorName}
              onChange={(e) => setForm({ ...form, mentorName: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label">Hạn đăng ký</label>
            <input
              className="form-input"
              disabled
              value={`${formatDateVN(activeBatch?.regEnd)} (do Khoa quy định theo đợt)`}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="pos-skills">
              Kỹ năng liên quan (phân cách bằng dấu phẩy)
            </label>
            <input
              id="pos-skills"
              className="form-input"
              placeholder="AutoCAD, HEC-RAS, GIS"
              value={form.skillsText}
              onChange={(e) => setForm({ ...form, skillsText: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="pos-desc">
              Mô tả công việc
            </label>
            <textarea
              id="pos-desc"
              className="form-textarea"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="pos-resp">
              Nhiệm vụ chính (mỗi dòng một nhiệm vụ)
            </label>
            <textarea
              id="pos-resp"
              className="form-textarea"
              value={form.responsibilitiesText}
              onChange={(e) => setForm({ ...form, responsibilitiesText: e.target.value })}
            />
          </div>

          <div className="form-group full-width">
            <label className="form-label" htmlFor="pos-req">
              Yêu cầu đối với sinh viên (mỗi dòng một yêu cầu)
            </label>
            <textarea
              id="pos-req"
              className="form-textarea"
              value={form.requirementsText}
              onChange={(e) => setForm({ ...form, requirementsText: e.target.value })}
            />
          </div>
        </div>
      </Modal>

      <ConfirmDialog
        isOpen={Boolean(recallTarget)}
        onClose={() => setRecallTarget(null)}
        onConfirm={handleRecall}
        title="Thu hồi vị trí tuyển dụng?"
        description={`Vị trí "${recallTarget?.title}" sẽ ngừng hiển thị trên trang tìm kiếm của sinh viên. Bạn có chắc muốn thu hồi?`}
        confirmLabel="Thu hồi"
      />
    </div>
  );
}
