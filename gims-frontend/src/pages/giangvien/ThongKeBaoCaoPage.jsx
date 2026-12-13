import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { getApiErrorMessage } from '../../api/axiosClient';
import { reportApi, studentApi } from '../../api/gimsApi';
import { useToast } from '../../context/ToastContext';
import { calculateFinalScore } from '../../utils/helpers';

export default function ThongKeBaoCaoPage() {
  const { showToast } = useToast();

  const [students, setStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');
  const [exportingExcel, setExportingExcel] = useState(false);
  const [exportingPdf, setExportingPdf] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg('');
    try {
      const svList = await studentApi.getAll();
      setStudents(Array.isArray(svList) ? svList : []);
    } catch (error) {
      setErrorMsg(getApiErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const stats = useMemo(() => {
    const classMap = new Map();
    students.forEach((s) => {
      const cls = (s.className || '').trim() || 'Chưa phân lớp';
      if (!classMap.has(cls)) classMap.set(cls, []);
      classMap.get(cls).push(s);
    });
    const byClass = Array.from(classMap.entries())
      .sort(([a], [b]) => a.localeCompare(b, 'vi'))
      .map(([className, list]) => {
        const avg =
          list.length > 0
            ? Math.round(list.reduce((sum, s) => sum + (s.progressPercent || 0), 0) / list.length)
            : 0;
        return { className, count: list.length, avg };
      });

    const activeCount = students.filter((s) => s.internStatus === 'IN_PROGRESS').length;
    const completedCount = students.filter((s) => s.internStatus === 'COMPLETED').length;
    const watchCount = students.filter((s) => s.internStatus === 'NEEDS_ATTENTION').length;
    const notStartedCount = students.filter((s) => s.internStatus === 'NOT_STARTED').length;
    const activeRate = Math.round(
      ((activeCount + completedCount) / Math.max(1, students.length)) * 100
    );

    const hasDnScore = students.filter(
      (s) => s.companyScore !== null && s.companyScore !== undefined
    ).length;
    const hasGvScore = students.filter(
      (s) => s.lecturerScore !== null && s.lecturerScore !== undefined
    ).length;
    const finalScores = students
      .map((s) => s.finalScore ?? calculateFinalScore(s.companyScore, s.lecturerScore))
      .filter((v) => v !== null && v !== undefined)
      .map(Number);

    const rankCounts = {
      excellent: finalScores.filter((v) => v >= 9.0).length,
      good: finalScores.filter((v) => v >= 8.0 && v < 9.0).length,
      fair: finalScores.filter((v) => v >= 7.0 && v < 8.0).length,
      average: finalScores.filter((v) => v >= 5.0 && v < 7.0).length,
      failed: finalScores.filter((v) => v < 5.0).length,
    };

    return {
      total: students.length,
      byClass,
      activeCount,
      completedCount,
      watchCount,
      notStartedCount,
      activeRate,
      hasDnScore,
      hasGvScore,
      hasFinalCount: finalScores.length,
      rankCounts,
    };
  }, [students]);

  const handleExportPdf = async () => {
    setExportingPdf(true);
    try {
      await reportApi.downloadSummaryPdf();
      showToast('Đã xuất báo cáo tổng hợp PDF tiếng Việt từ máy chủ', 'success');
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể xuất báo cáo PDF'), 'error');
    } finally {
      setExportingPdf(false);
    }
  };

  const handleExportExcel = async () => {
    setExportingExcel(true);
    try {
      await reportApi.downloadGradesExcel();
      showToast('Đã xuất bảng điểm & thống kê Excel (.xlsx) từ máy chủ', 'success');
    } catch (error) {
      showToast(getApiErrorMessage(error, 'Không thể xuất báo cáo Excel'), 'error');
    } finally {
      setExportingExcel(false);
    }
  };

  if (loading) {
    return (
      <div className="page-state-card" role="status">
        Đang tổng hợp số liệu thống kê...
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
          <h1 className="page-title">Thống kê &amp; Báo cáo</h1>
          <p className="page-subtitle">
            Tổng quan tình hình thực tập tốt nghiệp theo dữ liệu thời gian thực
          </p>
        </div>
        <div className="page-header-actions no-print">
          <button
            type="button"
            className="btn btn-secondary"
            disabled={exportingExcel}
            onClick={handleExportExcel}
          >
            {exportingExcel ? 'Đang xuất Excel...' : 'Xuất Excel (.xlsx)'}
          </button>
          <button
            type="button"
            className="btn btn-primary"
            disabled={exportingPdf}
            onClick={handleExportPdf}
          >
            {exportingPdf ? 'Đang xuất PDF...' : 'Xuất báo cáo PDF'}
          </button>
        </div>
      </div>

      <div className="stats-two-col">
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Tiến độ theo lớp (Ngành CNTT)</h2>
          </div>
          <div className="card-body">
            {stats.byClass.length === 0 ? (
              <p className="text-muted" style={{ margin: 0 }}>
                Chưa có sinh viên nào trong hệ thống.
              </p>
            ) : (
              stats.byClass.map((row) => (
                <div key={row.className} className="bar-stat-item">
                  <div className="bar-stat-head">
                    <span className="font-semibold text-primary">{row.className}</span>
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
              ))
            )}
          </div>
        </section>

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
                <span className="text-secondary">Hoàn thành</span>
                <span className="font-semibold text-success">
                  {stats.completedCount} sinh viên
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
                <span className="font-semibold text-primary">
                  Tỷ lệ đang thực tập / hoàn thành
                </span>
                <span className="font-semibold text-primary" style={{ fontSize: '18px' }}>
                  {stats.activeRate}%
                </span>
              </div>
            </div>
          </div>
        </section>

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
                <span className="text-secondary">Trung bình (5.0 – 6.9)</span>
                <span className="font-semibold text-warning">{stats.rankCounts.average}</span>
              </div>
              <div className="criteria-row">
                <span className="text-secondary">Không đạt (&lt; 5.0)</span>
                <span className="font-semibold text-danger">{stats.rankCounts.failed}</span>
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>
  );
}
