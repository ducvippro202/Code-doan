import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { evaluationApi } from '../../api/gimsApi';
import EmptyState from '../../components/EmptyState';
import { StarIcon } from '../../components/Icons';
import Modal from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { EVALUATION_CRITERIA } from '../../constants/evaluation';
import { useToast } from '../../context/ToastContext';
import { getScoreRank } from '../../utils/helpers';

function buildInitialInputs(ev) {
  const map = {};
  EVALUATION_CRITERIA.forEach((item) => {
    const raw = ev?.[item.key];
    map[item.key] = raw !== null && raw !== undefined ? String(raw) : '';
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
  return Number(avg.toFixed(2));
}

export default function DanhGiaSinhVienPage() {
  const { showToast } = useToast();

  const [evaluations, setEvaluations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const [editingStudentId, setEditingStudentId] = useState(null);
  const [criteriaInputs, setCriteriaInputs] = useState({});
  const [commentInput, setCommentInput] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const list = await evaluationApi.getCompany();
      setEvaluations(Array.isArray(list) ? list : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const gradedCount = useMemo(
    () => evaluations.filter((ev) => ev.companyScore !== null && ev.companyScore !== undefined).length,
    [evaluations]
  );

  const editingEval = useMemo(
    () => evaluations.find((ev) => ev.studentId === editingStudentId) || null,
    [evaluations, editingStudentId]
  );

  const liveAvg = useMemo(() => computeDraftAverage(criteriaInputs), [criteriaInputs]);

  const openEvalModal = (ev) => {
    setEditingStudentId(ev.studentId);
    setCriteriaInputs(buildInitialInputs(ev));
    setCommentInput(ev.companyComment || '');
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

  const handleSubmitEvaluation = async (event) => {
    event.preventDefault();
    if (!editingEval) return;

    const errors = {};
    const payload = { companyComment: commentInput.trim() };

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
      payload[item.key] = Number(num.toFixed(2));
    });

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setFormError('Vui lòng nhập đầy đủ 5 tiêu chí đánh giá hợp lệ trong thang điểm từ 0 đến 10.');
      return;
    }

    setSaving(true);
    try {
      const saved = await evaluationApi.saveCompany(editingEval.studentId, payload);
      showToast(
        `Đã lưu đánh giá (${saved.companyScore}/10) cho ${editingEval.studentName}`,
        'success'
      );
      closeEvalModal();
      await loadData();
    } catch (error) {
      setFormError(getApiErrorMessage(error, 'Không thể lưu điểm đánh giá'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải danh sách đánh giá sinh viên...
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
          <h1 className="page-title">Đánh giá sinh viên</h1>
          <p className="page-subtitle">
            Nhập điểm đánh giá quá trình thực tập theo 5 tiêu chí (thang 10 — trọng số 40% tổng
            điểm) · Đã chấm {gradedCount}/{evaluations.length} sinh viên
          </p>
        </div>
      </div>

      {evaluations.length === 0 ? (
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
              {evaluations.map((ev) => {
                const hasScore = ev.companyScore !== null && ev.companyScore !== undefined;

                return (
                  <tr key={ev.studentId}>
                    <td>
                      <div className="font-semibold text-primary">{ev.studentName}</div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {ev.studentCode}
                      </div>
                    </td>
                    <td>
                      <div className="font-semibold text-primary">
                        {ev.positionTitle || '—'}
                      </div>
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {ev.majorName}
                      </div>
                    </td>
                    <td className="text-center font-semibold text-primary">
                      {hasScore ? (
                        ev.companyScore
                      ) : (
                        <span className="text-muted" style={{ fontWeight: 400 }}>
                          Chưa có
                        </span>
                      )}
                    </td>
                    <td className="text-center">
                      {hasScore ? (
                        <span className="text-secondary font-semibold">
                          {getScoreRank(ev.companyScore)}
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
                        onClick={() => openEvalModal(ev)}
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
        isOpen={Boolean(editingEval)}
        onClose={closeEvalModal}
        title={`Đánh giá sinh viên: ${editingEval?.studentName || ''}`}
        footer={
          <>
            <button type="button" className="btn btn-secondary" onClick={closeEvalModal}>
              Hủy
            </button>
            <button
              type="submit"
              form="company-eval-form"
              className="btn btn-primary"
              disabled={saving}
            >
              {saving ? 'Đang lưu...' : 'Lưu điểm'}
            </button>
          </>
        }
      >
        {editingEval && (
          <form id="company-eval-form" onSubmit={handleSubmitEvaluation} noValidate>
            <div className="eval-student-banner">
              <div className="student-row-main">
                <div className="avatar-circle">
                  {editingEval.avatarLetter || editingEval.studentName?.charAt(0) || 'S'}
                </div>
                <div>
                  <div className="font-semibold text-primary">{editingEval.studentName}</div>
                  <div className="text-muted" style={{ fontSize: '12px' }}>
                    {editingEval.studentCode} · {editingEval.majorName}
                  </div>
                </div>
              </div>
              <div className="eval-avg-box">
                <span className="eval-avg-label">Điểm TB (40%)</span>
                <span className="eval-avg-value">
                  {liveAvg !== null ? liveAvg.toFixed(2) : '—'}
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
                            aria-label={`${criterion.label} của ${editingEval.studentName}`}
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
