import React, { useCallback, useEffect, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { evaluationApi } from '../../api/gimsApi';
import { EVALUATION_CRITERIA } from '../../constants/evaluation';
import { calculateFinalScore, getScoreRank } from '../../utils/helpers';

export default function KetQuaDanhGiaPage() {
  const [evaluation, setEvaluation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const data = await evaluationApi.getMy();
      setEvaluation(data || null);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tải kết quả đánh giá...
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

  const companyScore = evaluation?.companyScore ?? null;
  const lecturerScore = evaluation?.lecturerScore ?? null;
  const finalScore =
    evaluation?.finalScore ?? calculateFinalScore(companyScore, lecturerScore);
  const previewScore = finalScore !== null ? finalScore : companyScore;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Kết quả đánh giá</h1>
          <p className="page-subtitle">
            Tổng hợp điểm từ doanh nghiệp và giảng viên hướng dẫn
          </p>
        </div>
      </div>

      <div className="score-cards-grid">
        <div className="score-card">
          <div className="metric-label">Điểm Doanh nghiệp (40%)</div>
          <div className="score-big">{companyScore !== null ? companyScore : '—'}</div>
          <div className="metric-sub">
            {companyScore !== null
              ? `/ 10 — ${getScoreRank(companyScore)}`
              : 'Chưa có điểm doanh nghiệp'}
          </div>
        </div>

        <div className="score-card">
          <div className="metric-label">Điểm Giảng viên (60%)</div>
          <div className="score-big">{lecturerScore !== null ? lecturerScore : '—'}</div>
          <div className="metric-sub">
            {lecturerScore !== null
              ? `/ 10 — ${getScoreRank(lecturerScore)}`
              : 'Chưa có điểm'}
          </div>
        </div>

        <div className="score-card is-highlight">
          <div className="metric-label">
            {finalScore !== null ? 'Điểm tổng kết chính thức' : 'Điểm tổng kết (dự kiến)'}
          </div>
          <div className="score-big">{previewScore !== null ? previewScore : '—'}</div>
          <div className="metric-sub">
            {finalScore !== null
              ? `Xếp loại: ${evaluation?.rankLabel || getScoreRank(finalScore)}`
              : '(chờ điểm giảng viên)'}
          </div>
        </div>
      </div>

      <div className="info-banner">
        <p className="info-banner-text">
          <strong>Công thức:</strong> 0.4 × Điểm DN + 0.6 × Điểm GV
        </p>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Nhận xét từ Doanh nghiệp</h2>
          <span className="text-muted" style={{ fontSize: '13px' }}>
            {evaluation?.companyName || 'Chưa có đơn vị thực tập'}
          </span>
        </div>

        <div className="card-body">
          <div className="criteria-list">
            {EVALUATION_CRITERIA.map((item) => {
              const rawVal = evaluation?.[item.key];
              const scoreVal = rawVal !== null && rawVal !== undefined ? Number(rawVal) : null;
              return (
                <div key={item.key} className="bar-stat-item">
                  <div className="bar-stat-head">
                    <span className="text-secondary">{item.shortLabel}</span>
                    <span className="font-semibold text-primary">
                      {scoreVal !== null ? `${scoreVal} / 10` : '—'}
                    </span>
                  </div>
                  <div className="progress-track">
                    <div
                      className="progress-fill is-high"
                      style={{ width: `${scoreVal !== null ? Math.min(100, scoreVal * 10) : 0}%` }}
                    />
                  </div>
                </div>
              );
            })}
          </div>

          <div className="detail-section mt-6">
            <div className="detail-section-title">Nhận xét chung</div>
            <div className="info-banner" style={{ marginBottom: 0 }}>
              <p className="info-banner-text">
                {evaluation?.companyComment || 'Doanh nghiệp chưa nhập nhận xét tổng quát.'}
              </p>
            </div>
          </div>
        </div>
      </div>

      <div className="card mt-6">
        <div className="card-header">
          <h2 className="card-title">Nhận xét từ Giảng viên hướng dẫn</h2>
          <span className="text-muted" style={{ fontSize: '13px' }}>
            {lecturerScore !== null ? `Điểm GV: ${lecturerScore}/10` : 'Chưa chấm điểm'}
          </span>
        </div>
        <div className="card-body">
          <div className="info-banner" style={{ marginBottom: 0 }}>
            <p className="info-banner-text">
              {evaluation?.lecturerComment ||
                'Giảng viên hướng dẫn chưa cập nhật nhận xét cho kỳ thực tập này.'}
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
