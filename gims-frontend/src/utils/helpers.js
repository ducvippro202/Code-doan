// ==========================================================================
// Tiện ích tính toán điểm, xếp loại, tiến độ & xuất CSV/Excel
// ==========================================================================

export function calculateFinalScore(companyScore, lecturerScore) {
  if (companyScore === null || companyScore === undefined || lecturerScore === null || lecturerScore === undefined) {
    return null;
  }
  const dn = Number(companyScore);
  const gv = Number(lecturerScore);
  if (Number.isNaN(dn) || Number.isNaN(gv)) return null;
  return Number((0.4 * dn + 0.6 * gv).toFixed(1));
}

export function getScoreRank(score) {
  if (score === null || score === undefined || Number.isNaN(Number(score))) {
    return 'Chưa xếp loại';
  }
  const val = Number(score);
  if (val >= 9.0) return 'Xuất sắc';
  if (val >= 8.0) return 'Giỏi';
  if (val >= 7.0) return 'Khá';
  if (val >= 5.0) return 'Trung bình';
  return 'Không đạt';
}

export function calculateCriteriaAverage(criteria) {
  if (!criteria) return 0;
  const values = Object.values(criteria)
    .map(Number)
    .filter((v) => !Number.isNaN(v) && v > 0);
  if (values.length === 0) return 0;
  const avg = values.reduce((sum, v) => sum + v, 0) / values.length;
  return Number(avg.toFixed(1));
}

export function formatTodayVN() {
  const now = new Date();
  const dd = String(now.getDate()).padStart(2, '0');
  const mm = String(now.getMonth() + 1).padStart(2, '0');
  const yyyy = now.getFullYear();
  return `${dd}/${mm}/${yyyy}`;
}

export function exportGradesToCsv(students) {
  const headers = ['STT', 'Họ và tên', 'MSSV', 'Chuyên ngành', 'Doanh nghiệp', 'Điểm DN (40%)', 'Điểm GV (60%)', 'Tổng kết', 'Xếp loại'];
  const rows = students.map((sv, index) => {
    const finalScore = calculateFinalScore(sv.companyScore, sv.lecturerScore);
    return [
      index + 1,
      sv.name,
      sv.mssv,
      sv.major,
      sv.companyShort || sv.company || 'Chưa có',
      sv.companyScore !== null && sv.companyScore !== undefined ? sv.companyScore : '',
      sv.lecturerScore !== null && sv.lecturerScore !== undefined ? sv.lecturerScore : '',
      finalScore !== null ? finalScore : '',
      finalScore !== null ? getScoreRank(finalScore) : 'Chưa hoàn tất',
    ];
  });

  const csvBody = [headers, ...rows]
    .map((cols) =>
      cols
        .map((cell) => `"${String(cell).replace(/"/g, '""')}"`)
        .join(',')
    )
    .join('\r\n');

  // BOM UTF-8 để Excel mở đúng tiếng Việt có dấu
  const blob = new Blob(['\uFEFF' + csvBody], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'BangDiem_ThucTapTotNghiep_GIMS.csv';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
