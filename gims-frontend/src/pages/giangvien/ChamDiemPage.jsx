import React, { useCallback, useEffect, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { evaluationApi, reportApi } from '../../api/gimsApi';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../context/ToastContext';
import { calculateFinalScore } from '../../utils/helpers';

export default function ChamDiemPage() {
  const { showToast } = useToast();

  const [evaluations, setEvaluations] = useState([]);
  const [inputs, setInputs] = useState({});
  const [comments, setComments] = useState({});
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');
  const [savingId, setSavingId] = useState(null);
  const [exportingExcel, setExportingExcel] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const list = await evaluationApi.getFaculty();
      const safeList = Array.isArray(list) ? list : [];
      setEvaluations(safeList);
      const nextInputs = {};
      const nextComments = {};
      safeList.forEach((ev) => {
        nextInputs[ev.studentId] =
          ev.lecturerScore !== null && ev.lecturerScore !== undefined
            ? String(ev.lecturerScore)
            : '';
        nextComments[ev.studentId] = ev.lecturerComment || '';
      });
      setInputs(nextInputs);
      setComments(nextComments);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSave = async (ev) => {
    const raw = String(inputs[ev.studentId] ?? '').trim();
    const num = Number(raw);
    if (raw === '' || Number.isNaN(num) || num < 0 || num > 10) {
      showToast('Điểm giảng viên phải nằm trong khoảng từ 0 đến 10', 'error');
      return;
    }

    const rounded = Number(num.toFixed(2));
    const commentText = String(comments[ev.studentId] ?? '').trim();
    setSavingId(ev.studentId);
    try {
      const saved = await evaluationApi.saveFaculty(ev.studentId, {
        lecturerScore: rounded,
        lecturerComment: commentText,
      });
      showToast(`Đã lưu điểm giảng viên (${saved.lecturerScore}) cho ${ev.studentName}`, 'success');
      setEvaluations((prev) =>
        prev.map((item) => (item.studentId === ev.studentId ? saved : item))
      );
      setInputs((prev) => ({
        ...prev,
        [ev.studentId]: String(saved.lecturerScore),
      }));
      setComments((prev) => ({
        ...prev,
        [ev.studentId]: saved.lecturerComment || '',
      }));
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể lưu điểm giảng viên'), 'error');
    } finally {
      setSavingId(null);
    }
  };

  const handleExport = async () => {
    setExportingExcel(true);
    try {
      await reportApi.downloadGradesExcel();
      showToast('Đã xuất bảng điểm Excel (.xlsx) từ hệ thống', 'success');
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể xuất tệp Excel (.xlsx)'), 'error');
    } finally {
      setExportingExcel(false);
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải bảng chấm điểm sinh viên...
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
          <h1 className="page-title">Chấm điểm</h1>
          <p className="page-subtitle">
            Nhập điểm giảng viên (trọng số 60% tổng điểm) và nhận xét — Công thức: 0.4 × Điểm DN +
            0.6 × Điểm GV
          </p>
        </div>
        <div className="page-header-actions">
          <button
            type="button"
            className="btn btn-primary"
            disabled={exportingExcel}
            onClick={handleExport}
          >
            {exportingExcel ? 'Đang xuất Excel...' : 'Xuất danh sách điểm (.xlsx)'}
          </button>
        </div>
      </div>

      <div className="table-container">
        <table className="data-table">
          <thead>
            <tr>
              <th scope="col">Sinh viên</th>
              <th scope="col">Doanh nghiệp</th>
              <th scope="col">Điểm DN (40%)</th>
              <th scope="col">Điểm GV (60%)</th>
              <th scope="col">Nhận xét GV</th>
              <th scope="col">Tổng kết</th>
              <th scope="col">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {evaluations.map((ev) => {
              const isApproved = ev.approvalStatus === 'APPROVED';
              const inputVal = inputs[ev.studentId] ?? '';
              const commentVal = comments[ev.studentId] ?? '';
              const savedComment = ev.lecturerComment || '';
              const finalScore =
                ev.finalScore !== null && ev.finalScore !== undefined
                  ? ev.finalScore
                  : calculateFinalScore(ev.companyScore, ev.lecturerScore);
              const isSaved =
                ev.lecturerScore !== null &&
                ev.lecturerScore !== undefined &&
                inputVal !== '' &&
                Number(Number(inputVal).toFixed(2)) ===
                  Number(Number(ev.lecturerScore).toFixed(2)) &&
                commentVal.trim() === savedComment.trim();

              return (
                <tr key={ev.studentId}>
                  <td>
                    <div className="font-semibold text-primary">{ev.studentName}</div>
                    <div className="text-muted" style={{ fontSize: '12px' }}>
                      {ev.studentCode}
                    </div>
                  </td>
                  <td>
                    <div>{ev.companyShortName || 'Chưa có'}</div>
                    {!isApproved && (
                      <div className="text-muted" style={{ fontSize: '12px' }}>
                        {ev.approvalStatus === 'PENDING'
                          ? 'Chờ DN duyệt'
                          : ev.approvalStatus === 'REJECTED'
                          ? 'Đã bị từ chối'
                          : 'Chưa đăng ký'}
                      </div>
                    )}
                  </td>
                  <td className="font-semibold text-primary">
                    {ev.companyScore !== null && ev.companyScore !== undefined ? (
                      ev.companyScore
                    ) : (
                      <span className="text-muted" style={{ fontWeight: 400 }}>
                        Chưa có
                      </span>
                    )}
                  </td>
                  <td>
                    <input
                      type="number"
                      step="0.1"
                      min="0"
                      max="10"
                      className="grade-input"
                      placeholder="0–10"
                      disabled={!isApproved}
                      aria-label={`Điểm giảng viên của ${ev.studentName}`}
                      value={inputVal}
                      onChange={(e) =>
                        setInputs((prev) => ({ ...prev, [ev.studentId]: e.target.value }))
                      }
                    />
                  </td>
                  <td style={{ minWidth: '200px' }}>
                    <input
                      type="text"
                      className="form-input"
                      style={{ height: '34px', fontSize: '13px', padding: '0 10px' }}
                      placeholder={
                        isApproved ? 'Nhập nhận xét của GVHD...' : 'Cần DN duyệt thực tập'
                      }
                      disabled={!isApproved}
                      aria-label={`Nhận xét giảng viên cho ${ev.studentName}`}
                      value={commentVal}
                      onChange={(e) =>
                        setComments((prev) => ({ ...prev, [ev.studentId]: e.target.value }))
                      }
                    />
                  </td>
                  <td className="font-semibold text-primary">
                    {finalScore !== null ? (
                      <div>
                        <div>{finalScore}</div>
                        {ev.rankLabel && (
                          <div className="text-muted" style={{ fontSize: '11px', fontWeight: 500 }}>
                            {ev.rankLabel}
                          </div>
                        )}
                      </div>
                    ) : (
                      '—'
                    )}
                  </td>
                  <td>
                    {!isApproved ? (
                      <StatusBadge label="Chưa duyệt TT" tone="neutral" />
                    ) : isSaved ? (
                      <StatusBadge label="Đã lưu" tone="success" />
                    ) : (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={inputVal === '' || savingId === ev.studentId}
                        onClick={() => handleSave(ev)}
                      >
                        {savingId === ev.studentId ? 'Đang lưu...' : 'Lưu'}
                      </button>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
