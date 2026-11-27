import React from 'react';
import { useAppState } from '../../context/AppStateContext';
import { EVALUATION_CRITERIA } from '../../data/mockData';
import { calculateFinalScore, getScoreRank } from '../../utils/helpers';

export default function KetQuaDanhGiaPage() {
  const { students } = useAppState();
  const me = students.find((s) => s.id === 'sv-1');

  const companyScore = me?.companyScore ?? null;
  const lecturerScore = me?.lecturerScore ?? null;
  const finalScore = calculateFinalScore(companyScore, lecturerScore);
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
          <div className="score-big">
            {companyScore !== null ? companyScore : '—'}
          </div>
          <div className="metric-sub">
            {companyScore !== null
              ? `/ 10 — ${getScoreRank(companyScore)}`
              : 'Chưa có điểm doanh nghiệp'}
          </div>
        </div>

        <div className="score-card">
          <div className="metric-label">Điểm Giảng viên (60%)</div>
          <div className="score-big">
            {lecturerScore !== null ? lecturerScore : '—'}
          </div>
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
          <div className="score-big">
            {previewScore !== null ? previewScore : '—'}
          </div>
          <div className="metric-sub">
            {finalScore !== null
              ? `Xếp loại: ${getScoreRank(finalScore)}`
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
            {me?.company || 'Viện Khoa học Thủy lợi Việt Nam'}
          </span>
        </div>

        <div className="card-body">
          <div className="criteria-list">
            {EVALUATION_CRITERIA.map((item) => {
              const scoreVal = me?.companyCriteria?.[item.key] || 0;
              return (
                <div key={item.key} className="bar-stat-item">
                  <div className="bar-stat-head">
                    <span className="text-secondary">{item.shortLabel}</span>
                    <span className="font-semibold text-primary">
                      {scoreVal > 0 ? `${scoreVal} / 10` : '—'}
                    </span>
                  </div>
                  <div className="progress-track">
                    <div
                      className="progress-fill is-high"
                      style={{ width: `${Math.min(100, scoreVal * 10)}%` }}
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
                {me?.companyComment || 'Doanh nghiệp chưa nhập nhận xét tổng quát.'}
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
