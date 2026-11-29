import React, { useMemo, useState } from 'react';
import EmptyState from '../../components/EmptyState';
import { StarIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';
import { EVALUATION_CRITERIA } from '../../data/mockData';
import { getScoreRank } from '../../utils/helpers';

function buildInitialInputs(criteria) {
  const map = {};
  EVALUATION_CRITERIA.forEach((item) => {
    const raw = criteria?.[item.key];
    map[item.key] = raw !== null && raw !== undefined && Number(raw) > 0 ? String(raw) : '';
  });
  return map;
}

function computeDraftAverage(inputs) {
  const validValues = EVALUATION_CRITERIA.map((item) => inputs[item.key])
    .filter((v) => v !== '' && v !== null && v !== undefined)
    .map(Number)
    .filter((n) => !Number.isNaN(n) && n >= 0 && n <= 10);

  if (validValues.length === 0) return null;
  const avg = validValues.reduce((sum, n) => sum + n, 0) / validValues.length;
  return Number(avg.toFixed(1));
}

export default function DanhGiaSinhVienPage() {
  const { students, positions, saveCompanyEvaluation } = useAppState();

  const [editingStudentId, setEditingStudentId] = useState(null);
  const [criteriaInputs, setCriteriaInputs] = useState({});
  const [commentInput, setCommentInput] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState('');

  const companyInterns = useMemo(
    () =>
      students.filter(
        (s) => s.company === 'Viện Khoa học Thủy lợi Việt Nam' && s.approvalStatus !== 'rejected'
      ),
    [students]
  );

  const gradedCount = useMemo(
    () => companyInterns.filter((s) => s.companyScore !== null && s.companyScore !== undefined).length,
    [companyInterns]
  );

  const editingStudent = useMemo(
    () => companyInterns.find((s) => s.id === editingStudentId) || null,
    [companyInterns, editingStudentId]
  );

  const liveAvg = useMemo(() => computeDraftAverage(criteriaInputs), [criteriaInputs]);

  const openEvalModal = (sv) => {
    setEditingStudentId(sv.id);
    setCriteriaInputs(buildInitialInputs(sv.companyCriteria));
    setCommentInput(sv.companyComment || '');
    setFieldErrors({});
    setFormError('');
  };

  const closeEvalModal = () => {
    setEditingStudentId(null);
    setFieldErrors({});
    setFormError('');
  };

  const handleScoreChange = (key, value) => {
    setCriteriaInputs((prev) => ({ ...prev, [key]: value }));
    if (fieldErrors[key]) {
      setFieldErrors((prev) => {
        const next = { ...prev };
        delete next[key];
        return next;
      });
    }
    if (formError) setFormError('');
  };

  const handleSubmitEvaluation = (event) => {
    event.preventDefault();
    if (!editingStudent) return;

    const errors = {};
    const parsedCriteria = {};

    EVALUATION_CRITERIA.forEach((item) => {
      const raw = String(criteriaInputs[item.key] ?? '').trim();
      if (raw === '') {
        errors[item.key] = 'Chưa nhập điểm';
        return;
      }
      const num = Number(raw);
      if (Number.isNaN(num) || num < 0 || num > 10) {
        errors[item.key] = 'Điểm phải từ 0 đến 10';
        return;
      }
      parsedCriteria[item.key] = Number(num.toFixed(1));
    });

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setFormError('Vui lòng nhập đầy đủ 5 tiêu chí đánh giá hợp lệ trong thang điểm từ 0 đến 10.');
      return;
    }

    saveCompanyEvaluation(editingStudent.id, parsedCriteria, commentInput.trim());
    closeEvalModal();
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Đánh giá sinh viên</h1>
          <p className="page-subtitle">
            Nhập điểm đánh giá quá trình thực tập theo 5 tiêu chí (thang 10 — trọng số 40% tổng
            điểm) · Đã chấm {gradedCount}/{companyInterns.length} sinh viên
          </p>
        </div>
      </div>

      {companyInterns.length === 0 ? (
        <EmptyState
          icon={<StarIcon size={22} />}
          title="Chưa có sinh viên thực tập để đánh giá"
          description="Danh sách sinh viên đang thực tập tại doanh nghiệp sẽ hiển thị tại đây để bạn chấm điểm."
        />
      ) : (
        <div className="table-container">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">Sinh viên</th>
                <th scope="col">Vị trí / Chuyên ngành</th>
                <th scope="col" className="text-center">
                  Điểm DN (40%)
                </th>
                <th scope="col" className="text-center">
                  Xếp loại
                </th>
                <th scope="col" className="text-center">
                  Trạng thái
                </th>
                <th scope="col">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {companyInterns.map((sv) => {
                const pos = positions.find((p) => p.id === sv.positionId);
                const hasScore = sv.companyScore !== null && sv.companyScore !== undefined;

                return (
                  <tr key={sv.id}>
                    <td>
                      <div className="font-semibold text-primary">{sv.name}</div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {sv.mssv}
                      </div>
                    </td>
                    <td>
                      <div className="font-semibold text-primary">
                        {pos?.title || sv.positionShort}
                      </div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {sv.major}
                      </div>
                    </td>
                    <td className="text-center font-semibold text-primary">
                      {hasScore ? (
                        sv.companyScore
                      ) : (
                        <span className="text-muted" style={{ fontWeight: 400 }}>
                          Chưa có
                        </span>
                      )}
                    </td>
                    <td className="text-center">
                      {hasScore ? (
                        <span className="text-secondary font-semibold">
                          {getScoreRank(sv.companyScore)}
                        </span>
                      ) : (
                        <span className="text-muted">—</span>
                      )}
                    </td>
                    <td className="text-center">
                      {hasScore ? (
                        <StatusBadge label="Đã lưu" tone="success" />
                      ) : (
                        <StatusBadge label="Chưa chấm" tone="warning" />
                      )}
                    </td>
                    <td>
                      <button
                        type="button"
                        className={`btn btn-sm ${hasScore ? 'btn-secondary' : 'btn-primary'}`}
                        onClick={() => openEvalModal(sv)}
                      >
                        {hasScore ? 'Chỉnh sửa' : 'Chấm điểm'}
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {/* Modal nhập điểm 5 tiêu chí & nhận xét */}
      <Modal
        isOpen={Boolean(editingStudent)}
        onClose={closeEvalModal}
        title={`Đánh giá sinh viên: ${editingStudent?.name || ''}`}
        footer={
          <>
            <button type="button" className="btn btn-secondary" onClick={closeEvalModal}>
              Hủy
            </button>
            <button type="submit" form="company-eval-form" className="btn btn-primary">
              Lưu điểm
            </button>
          </>
        }
      >
        {editingStudent && (
          <form id="company-eval-form" onSubmit={handleSubmitEvaluation} noValidate>
            <div className="eval-student-banner">
              <div className="student-row-main">
                <div className="avatar-circle">{editingStudent.avatar}</div>
                <div>
                  <div className="font-semibold text-primary">{editingStudent.name}</div>
                  <div className="text-muted" style={{ fontSize: '12px' }}>
                    {editingStudent.mssv} · {editingStudent.major}
                  </div>
                </div>
              </div>
              <div className="eval-avg-box">
                <span className="eval-avg-label">Điểm TB (40%)</span>
                <span className="eval-avg-value">
                  {liveAvg !== null ? liveAvg.toFixed(1) : '—'}
                </span>
                {liveAvg !== null && (
                  <span className="eval-avg-rank">{getScoreRank(liveAvg)}</span>
                )}
              </div>
            </div>

            {formError && (
              <div className="eval-form-alert" role="alert">
                {formError}
              </div>
            )}

            <div className="table-container eval-criteria-table">
              <table className="data-table">
                <thead>
                  <tr>
                    <th scope="col">Tiêu chí đánh giá</th>
                    <th scope="col" className="text-center" style={{ width: '132px' }}>
                      Điểm (0–10)
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {EVALUATION_CRITERIA.map((criterion) => {
                    const err = fieldErrors[criterion.key];
                    return (
                      <tr key={criterion.key}>
                        <td>
                          <label
                            htmlFor={`eval-${criterion.key}`}
                            className="font-semibold text-primary"
                            style={{ cursor: 'pointer' }}
                          >
                            {criterion.label}
                          </label>
                          {err && (
                            <div className="form-error" role="alert">
                              {err}
                            </div>
                          )}
                        </td>
                        <td className="text-center">
                          <input
                            id={`eval-${criterion.key}`}
                            type="number"
                            step="0.1"
                            min="0"
                            max="10"
                            className={`grade-input ${err ? 'is-invalid' : ''}`}
                            placeholder="0–10"
                            aria-label={`${criterion.label} của ${editingStudent.name}`}
                            aria-invalid={Boolean(err)}
                            value={criteriaInputs[criterion.key] ?? ''}
                            onChange={(e) => handleScoreChange(criterion.key, e.target.value)}
                          />
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>

            <div className="form-group mt-4">
              <label className="form-label" htmlFor="eval-company-comment">
                Nhận xét tổng quát
              </label>
              <textarea
                id="eval-company-comment"
                className="form-textarea"
                placeholder="Nhận xét về thái độ, năng lực chuyên môn và kết quả thực tập của sinh viên..."
                value={commentInput}
                onChange={(e) => setCommentInput(e.target.value)}
              />
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
}
