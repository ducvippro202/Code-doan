import React, { useMemo } from 'react';
import { useAppState } from '../../context/AppStateContext';
import { calculateFinalScore, exportGradesToCsv } from '../../utils/helpers';

export default function ThongKeBaoCaoPage() {
  const { students, showToast } = useAppState();

  const stats = useMemo(() => {
    const majorsOrder = [
      'Công trình Thủy lợi',
      'Xây dựng DD & CN',
      'Địa kỹ thuật',
      'Quy hoạch',
      'Môi trường',
    ];

    const byMajor = majorsOrder.map((major) => {
      const list = students.filter((s) => s.major === major);
      const avg =
        list.length > 0
          ? Math.round(list.reduce((sum, s) => sum + s.progress, 0) / list.length)
          : 0;
      return { major, count: list.length, avg };
    });

    const activeCount = students.filter((s) => s.internStatus === 'Đang thực tập').length;
    const watchCount = students.filter((s) => s.internStatus === 'Cần theo dõi').length;
    const notStartedCount = students.filter((s) => s.internStatus === 'Chưa bắt đầu').length;
    const activeRate = Math.round((activeCount / Math.max(1, students.length)) * 100);

    const hasDnScore = students.filter((s) => s.companyScore !== null).length;
    const hasGvScore = students.filter((s) => s.lecturerScore !== null).length;
    const finalScores = students
      .map((s) => calculateFinalScore(s.companyScore, s.lecturerScore))
      .filter((v) => v !== null);

    const rankCounts = {
      excellent: finalScores.filter((v) => v >= 9.0).length,
      good: finalScores.filter((v) => v >= 8.0 && v < 9.0).length,
      fair: finalScores.filter((v) => v >= 7.0 && v < 8.0).length,
      average: finalScores.filter((v) => v < 7.0).length,
    };

    return {
      total: students.length,
      byMajor,
      activeCount,
      watchCount,
      notStartedCount,
      activeRate,
      hasDnScore,
      hasGvScore,
      hasFinalCount: finalScores.length,
      rankCounts,
    };
  }, [students]);

  const handlePrintPdf = () => {
    showToast('Đang mở hộp thoại in / lưu báo cáo PDF...', 'info');
    window.print();
  };

  const handleExportExcel = () => {
    exportGradesToCsv(students);
    showToast('Đã xuất dữ liệu thống kê & bảng điểm ra CSV/Excel', 'success');
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Thống kê &amp; Báo cáo</h1>
          <p className="page-subtitle">
            Tổng quan tình hình thực tập tốt nghiệp năm học 2025–2026
          </p>
        </div>
        <div className="page-header-actions no-print">
          <button type="button" className="btn btn-secondary" onClick={handleExportExcel}>
            Xuất Excel (CSV)
          </button>
          <button type="button" className="btn btn-primary" onClick={handlePrintPdf}>
            Xuất báo cáo PDF
          </button>
        </div>
      </div>

      <div className="stats-two-col">
        {/* Tiến độ theo chuyên ngành */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Tiến độ theo chuyên ngành</h2>
          </div>
          <div className="card-body">
            {stats.byMajor.map((row) => (
              <div key={row.major} className="bar-stat-item">
                <div className="bar-stat-head">
                  <span className="font-semibold text-primary">{row.major}</span>
                  <span className="text-muted">
                    {row.count} SV — {row.avg}%
                  </span>
                </div>
                <div className="progress-track">
                  <div
                    className={`progress-fill ${
                      row.avg >= 60 ? 'is-high' : row.avg < 30 ? 'is-low' : ''
                    }`}
                    style={{ width: `${row.avg}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        </section>

        {/* Phân bổ trạng thái */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Phân bổ trạng thái</h2>
          </div>
          <div className="card-body">
            <div className="criteria-list">
              <div className="criteria-row">
                <span className="text-secondary">Đang thực tập</span>
                <span className="font-semibold text-primary">
                  {stats.activeCount} sinh viên
                </span>
              </div>
              <div className="criteria-row">
                <span className="text-secondary">Cần theo dõi</span>
                <span className="font-semibold text-warning">
                  {stats.watchCount} sinh viên
                </span>
              </div>
              <div className="criteria-row">
                <span className="text-secondary">Chưa bắt đầu</span>
                <span className="font-semibold text-muted">
                  {stats.notStartedCount} sinh viên
                </span>
              </div>
            </div>

            <div className="info-banner mt-4" style={{ marginBottom: 0 }}>
              <div className="bar-stat-head">
                <span className="font-semibold text-primary">Tỷ lệ đang hoạt động</span>
                <span className="font-semibold text-primary" style={{ fontSize: '18px' }}>
                  {stats.activeRate}%
                </span>
              </div>
            </div>
          </div>
        </section>

        {/* Tình trạng chấm điểm */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Tình trạng chấm điểm</h2>
          </div>
          <div className="card-body">
            <div className="bar-stat-item">
              <div className="bar-stat-head">
                <span className="text-secondary">Có điểm doanh nghiệp</span>
                <span className="font-semibold text-primary">
                  {stats.hasDnScore}/{stats.total}
                </span>
              </div>
              <div className="progress-track">
                <div
                  className="progress-fill"
                  style={{ width: `${(stats.hasDnScore / Math.max(1, stats.total)) * 100}%` }}
                />
              </div>
            </div>

            <div className="bar-stat-item">
              <div className="bar-stat-head">
                <span className="text-secondary">Có điểm giảng viên</span>
                <span className="font-semibold text-primary">
                  {stats.hasGvScore}/{stats.total}
                </span>
              </div>
              <div className="progress-track">
                <div
                  className="progress-fill is-high"
                  style={{ width: `${(stats.hasGvScore / Math.max(1, stats.total)) * 100}%` }}
                />
              </div>
            </div>

            <div className="bar-stat-item">
              <div className="bar-stat-head">
                <span className="text-secondary">Có điểm tổng kết</span>
                <span className="font-semibold text-success">
                  {stats.hasFinalCount}/{stats.total}
                </span>
              </div>
              <div className="progress-track">
                <div
                  className="progress-fill is-high"
                  style={{
                    width: `${(stats.hasFinalCount / Math.max(1, stats.total)) * 100}%`,
                  }}
                />
              </div>
            </div>
          </div>
        </section>

        {/* Phân bố kết quả */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Phân bố kết quả (có điểm tổng kết)</h2>
          </div>
          <div className="card-body">
            <div className="criteria-list">
              <div className="criteria-row">
                <span className="text-secondary">Xuất sắc (≥ 9.0)</span>
                <span className="font-semibold text-success">{stats.rankCounts.excellent}</span>
              </div>
              <div className="criteria-row">
                <span className="text-secondary">Giỏi (8.0 – 8.9)</span>
                <span className="font-semibold text-primary">{stats.rankCounts.good}</span>
              </div>
              <div className="criteria-row">
                <span className="text-secondary">Khá (7.0 – 7.9)</span>
                <span className="font-semibold text-secondary">{stats.rankCounts.fair}</span>
              </div>
              <div className="criteria-row">
                <span className="text-secondary">Trung bình (&lt; 7.0)</span>
                <span className="font-semibold text-muted">{stats.rankCounts.average}</span>
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>
  );
}
