import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import ConfirmDialog from '../../components/ConfirmDialog';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';

const EMPTY_FORM = {
  title: '',
  major: 'Công trình Thủy lợi',
  field: 'Thiết kế thủy lợi',
  quota: 3,
  location: 'Hà Nội',
  duration: '3 tháng',
  mentor: '',
  skillsText: '',
  description: '',
  responsibilitiesText: '',
  requirementsText: '',
};

export default function ViTriTuyenDungPage() {
  const { positions, batches, saveCompanyPosition, updatePositionStatus } = useAppState();
  const navigate = useNavigate();

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [recallTarget, setRecallTarget] = useState(null);

  const activeBatch = batches[0];
  const companyPositions = positions.filter(
    (p) => p.company === 'Viện Khoa học Thủy lợi Việt Nam'
  );

  const openCreateModal = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setModalOpen(true);
  };

  const openEditModal = (pos) => {
    setEditingId(pos.id);
    setForm({
      title: pos.title,
      major: pos.major,
      field: pos.field,
      quota: pos.quota,
      location: pos.location,
      duration: pos.duration,
      mentor: pos.mentor,
      skillsText: pos.skills.join(', '),
      description: pos.description,
      responsibilitiesText: pos.responsibilities.join('\n'),
      requirementsText: pos.requirements.join('\n'),
    });
    setModalOpen(true);
  };

  const handleSave = (targetStatus) => {
    if (!form.title.trim()) return;
    const payload = {
      title: form.title.trim(),
      major: form.major,
      field: form.field,
      quota: Number(form.quota) || 1,
      location: form.location.trim() || 'Hà Nội',
      duration: form.duration,
      mentor: form.mentor.trim() || 'ThS. Nguyễn Hoàng Long',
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
      status: targetStatus,
    };

    saveCompanyPosition(payload, editingId);
    setModalOpen(false);
  };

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

      <div className="positions-stack">
        {companyPositions.map((pos) => (
          <article key={pos.id} className="position-card">
            <div className="position-card-top">
              <div>
                <div className="position-title-row">
                  <h2 className="position-title">{pos.title}</h2>
                  <StatusBadge status={pos.status} />
                </div>
                <p className="position-meta">
                  {pos.major} · {pos.location} · {pos.duration}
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
                {pos.status === 'draft' && (
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() =>
                      updatePositionStatus(
                        pos.id,
                        'pending',
                        `Đã gửi vị trí "${pos.title}" cho Khoa duyệt`
                      )
                    }
                  >
                    Gửi Khoa duyệt
                  </button>
                )}
                {pos.status === 'approved' && (
                  <button
                    type="button"
                    className="btn btn-danger-outline btn-sm"
                    onClick={() => setRecallTarget(pos)}
                  >
                    Thu hồi
                  </button>
                )}
                {pos.status === 'closed' && (
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() =>
                      updatePositionStatus(
                        pos.id,
                        'pending',
                        `Đã gửi lại vị trí "${pos.title}" để Khoa duyệt`
                      )
                    }
                  >
                    Mở lại / Gửi duyệt
                  </button>
                )}
              </div>
            </div>

            <div className="detail-section">
              <div className="detail-section-title">Yêu cầu đối với sinh viên</div>
              <ul className="detail-list">
                {pos.requirements.map((req, idx) => (
                  <li key={idx}>{req}</li>
                ))}
              </ul>
            </div>

            <div className="skill-tags mt-4">
              {pos.skills.map((skill) => (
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
              <div
                className="position-stat-box"
                style={{ cursor: 'pointer' }}
                onClick={() => navigate('/doanhnghiep/duyet-dang-ky')}
              >
                <div className="position-stat-num">{pos.registeredCount}</div>
                <div className="position-stat-label">Sinh viên đăng ký</div>
              </div>
              <div className="position-stat-box">
                <div className="position-stat-num">{pos.approvedCount}</div>
                <div className="position-stat-label">Đã duyệt</div>
              </div>
            </div>
          </article>
        ))}
      </div>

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
              onClick={() => handleSave('draft')}
            >
              Lưu nháp
            </button>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => handleSave('pending')}
            >
              Gửi Khoa duyệt
            </button>
          </>
        }
      >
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
              onChange={(e) => setForm({ ...form, title: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="pos-major">
              Lĩnh vực chuyên môn
            </label>
            <select
              id="pos-major"
              className="form-select"
              value={form.major}
              onChange={(e) => setForm({ ...form, major: e.target.value })}
            >
              <option value="Công trình Thủy lợi">Công trình Thủy lợi</option>
              <option value="Xây dựng DD & CN">Xây dựng DD & CN</option>
              <option value="Địa kỹ thuật">Địa kỹ thuật</option>
              <option value="Quy hoạch">Quy hoạch</option>
              <option value="Môi trường">Môi trường</option>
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
              value={form.mentor}
              onChange={(e) => setForm({ ...form, mentor: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Hạn đăng ký</label>
            <input
              className="form-input"
              disabled
              value={`${activeBatch?.regEnd || '15/01/2026'} (do Khoa quy định theo đợt)`}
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
        onConfirm={() => {
          if (recallTarget) {
            updatePositionStatus(
              recallTarget.id,
              'closed',
              `Đã thu hồi vị trí "${recallTarget.title}"`
            );
          }
        }}
        title="Thu hồi vị trí tuyển dụng?"
        description={`Vị trí "${recallTarget?.title}" sẽ ngừng hiển thị trên trang tìm kiếm của sinh viên. Bạn có chắc muốn thu hồi?`}
        confirmLabel="Thu hồi"
      />
    </div>
  );
}
