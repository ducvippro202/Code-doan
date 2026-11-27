import React, { useState } from 'react';
import StatusBadge from '../../components/StatusBadge';
import { useAppState } from '../../context/AppStateContext';
import { calculateFinalScore, exportGradesToCsv } from '../../utils/helpers';

export default function ChamDiemPage() {
  const { students, saveLecturerGrade, showToast } = useAppState();

  const [inputs, setInputs] = useState(() => {
    const map = {};
    students.forEach((sv) => {
      map[sv.id] = sv.lecturerScore !== null ? String(sv.lecturerScore) : '';
    });
    return map;
  });

  const handleExport = () => {
    exportGradesToCsv(students);
    showToast('Đã xuất danh sách điểm ra tệp CSV (mở trực tiếp bằng Excel)', 'success');
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Chấm điểm</h1>
          <p className="page-subtitle">
            Nhập điểm giảng viên (trọng số 60% tổng điểm) — Công thức: 0.4 × Điểm DN + 0.6 × Điểm GV
          </p>
        </div>
        <div className="page-header-actions">
          <button type="button" className="btn btn-primary" onClick={handleExport}>
            Xuất danh sách điểm (Excel)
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
              <th scope="col">Tổng kết</th>
              <th scope="col">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {students.map((sv) => {
              const inputVal = inputs[sv.id] ?? '';
              const finalScore = calculateFinalScore(sv.companyScore, sv.lecturerScore);
              const isSaved =
                sv.lecturerScore !== null &&
                inputVal !== '' &&
                Number(inputVal) === sv.lecturerScore;

              return (
                <tr key={sv.id}>
                  <td>
                    <div className="font-semibold text-primary">{sv.name}</div>
                    <div className="text-muted" style={{ fontSize: '12px' }}>
                      {sv.mssv}
                    </div>
                  </td>
                  <td>{sv.companyShort || 'Chưa có'}</td>
                  <td className="font-semibold text-primary">
                    {sv.companyScore !== null ? (
                      sv.companyScore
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
                      aria-label={`Điểm giảng viên của ${sv.name}`}
                      value={inputVal}
                      onChange={(e) =>
                        setInputs((prev) => ({ ...prev, [sv.id]: e.target.value }))
                      }
                    />
                  </td>
                  <td className="font-semibold text-primary">
                    {finalScore !== null ? finalScore : '—'}
                  </td>
                  <td>
                    {isSaved ? (
                      <StatusBadge label="Đã lưu" tone="success" />
                    ) : (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={inputVal === ''}
                        onClick={() => saveLecturerGrade(sv.id, inputVal)}
                      >
                        Lưu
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
