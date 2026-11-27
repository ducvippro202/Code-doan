import React, { useState } from 'react';
import { useAppState } from '../../context/AppStateContext';
import { EVALUATION_CRITERIA } from '../../data/mockData';
import { calculateCriteriaAverage } from '../../utils/helpers';

export default function DanhGiaSinhVienPage() {
  const { students, saveCompanyEvaluation } = useAppState();

  const companyInterns = students.filter(
    (s) => s.company === 'Viện Khoa học Thủy lợi Việt Nam' && s.approvalStatus !== 'rejected'
  );

  // State nháp cục bộ cho từng SV trước khi bấm Lưu điểm
  const [drafts, setDrafts] = useState(() => {
    const initial = {};
    companyInterns.forEach((sv) => {
      initial[sv.id] = {
        criteria: sv.companyCriteria || {
          attitude: 0,
          technical: 0,
          communication: 0,
          creativity: 0,
          deadline: 0,
        },
        comment: sv.companyComment || '',
      };
    });
    return initial;
  });

  const getDraft = (sv) =>
    drafts[sv.id] || {
      criteria: sv.companyCriteria || {
        attitude: 0,
        technical: 0,
        communication: 0,
        creativity: 0,
        deadline: 0,
      },
      comment: sv.companyComment || '',
    };

  const handleScoreClick = (sv, criterionKey, val) => {
    const current = getDraft(sv);
    setDrafts((prev) => ({
      ...prev,
      [sv.id]: {
        ...current,
        criteria: {
          ...current.criteria,
          [criterionKey]: val,
        },
      },
    }));
  };

  const handleCommentChange = (sv, value) => {
    const current = getDraft(sv);
    setDrafts((prev) => ({
      ...prev,
      [sv.id]: {
        ...current,
        comment: value,
      },
    }));
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Đánh giá sinh viên</h1>
          <p className="page-subtitle">
            Nhập điểm đánh giá quá trình thực tập (thang 10 — trọng số 40% tổng điểm)
          </p>
        </div>
      </div>

      <div className="positions-stack">
        {companyInterns.map((sv) => {
          const draft = getDraft(sv);
          const avg = calculateCriteriaAverage(draft.criteria);

          return (
            <section key={sv.id} className="card">
              <div className="card-header">
                <div className="student-row-main">
                  <div className="avatar-circle">{sv.avatar}</div>
                  <div>
                    <h2 className="card-title">{sv.name}</h2>
                    <div className="text-muted" style={{ fontSize: '12px' }}>
                      {sv.mssv} — {sv.major}
                    </div>
                  </div>
                </div>

                <div className="position-actions">
                  <div style={{ textAlign: 'right', marginRight: '8px' }}>
                    <div className="text-muted" style={{ fontSize: '11px' }}>
                      Điểm trung bình
                    </div>
                    <div className="font-semibold text-primary" style={{ fontSize: '20px' }}>
                      {avg.toFixed(1)}
                    </div>
                  </div>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() =>
                      saveCompanyEvaluation(sv.id, draft.criteria, draft.comment)
                    }
                  >
                    Lưu điểm
                  </button>
                </div>
              </div>

              <div className="card-body">
                <div className="criteria-list">
                  {EVALUATION_CRITERIA.map((criterion) => {
                    const currentVal = Number(draft.criteria[criterion.key]) || 0;
                    return (
                      <div key={criterion.key} className="criteria-row">
                        <span className="text-secondary font-semibold" style={{ minWidth: '210px' }}>
                          {criterion.label}
                        </span>
                        <div className="score-scale-group" role="group" aria-label={criterion.label}>
                          {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((num) => (
                            <button
                              key={num}
                              type="button"
                              className={`score-scale-btn ${
                                Math.round(currentVal) === num ? 'active' : ''
                              }`}
                              onClick={() => handleScoreClick(sv, criterion.key, num)}
                            >
                              {num}
                            </button>
                          ))}
                          <span
                            className="font-semibold text-primary"
                            style={{ minWidth: '34px', textAlign: 'right' }}
                          >
                            {currentVal > 0 ? currentVal : '—'}
                          </span>
                        </div>
                      </div>
                    );
                  })}
                </div>

                <div className="form-group mt-4">
                  <label className="form-label" htmlFor={`comment-${sv.id}`}>
                    Nhận xét tổng quát
                  </label>
                  <textarea
                    id={`comment-${sv.id}`}
                    className="form-textarea"
                    placeholder="Nhận xét về quá trình thực tập của sinh viên..."
                    value={draft.comment}
                    onChange={(e) => handleCommentChange(sv, e.target.value)}
                  />
                </div>
              </div>
            </section>
          );
        })}
      </div>
    </div>
  );
}
