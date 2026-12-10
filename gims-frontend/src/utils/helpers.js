// ==========================================================================
// Tiện ích ngày tháng (ISO <-> dd/MM/yyyy), điểm số, xếp loại & xuất CSV an toàn
// ==========================================================================

export function isoToVnDate(iso) {
  if (!iso || typeof iso !== 'string') return '';
  const match = iso.trim().match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (!match) return iso;
  return `${match[3]}/${match[2]}/${match[1]}`;
}

export function vnDateToIso(vnDate) {
  if (!vnDate || typeof vnDate !== 'string') return '';
  const trimmed = vnDate.trim();
  if (/^\d{4}-\d{2}-\d{2}$/.test(trimmed)) {
    return isValidIsoDate(trimmed) ? trimmed : '';
  }
  const match = trimmed.match(/^(\d{1,2})[/\-.](\d{1,2})[/\-.](\d{4})$/);
  if (!match) return '';
  const dd = Number(match[1]);
  const mm = Number(match[2]);
  const yyyy = Number(match[3]);
  const iso = `${String(yyyy).padStart(4, '0')}-${String(mm).padStart(2, '0')}-${String(dd).padStart(2, '0')}`;
  return isValidIsoDate(iso) ? iso : '';
}

export function isValidIsoDate(iso) {
  const match = String(iso).match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (!match) return false;
  const yyyy = Number(match[1]);
  const mm = Number(match[2]);
  const dd = Number(match[3]);
  if (mm < 1 || mm > 12 || dd < 1 || dd > 31) return false;
  const d = new Date(yyyy, mm - 1, dd);
  return d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd;
}

export function getOffsetIsoDate(offsetDays = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  const yyyy = d.getFullYear();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${yyyy}-${mm}-${dd}`;
}

export function getAcademicYearLabel(baseDate = new Date()) {
  const year = baseDate.getFullYear();
  const month = baseDate.getMonth() + 1;
  const startYear = month >= 8 ? year : year - 1;
  return `${startYear}–${startYear + 1}`;
}

export function formatDateVN(isoDate) {
  if (!isoDate) return '—';
  return isoToVnDate(isoDate) || '—';
}

export function formatDateTimeVN(isoDateTime) {
  if (!isoDateTime) return '—';
  const str = String(isoDateTime);
  const datePart = isoToVnDate(str);
  const timeMatch = str.match(/T(\d{2}:\d{2})/);
  return timeMatch ? `${datePart} ${timeMatch[1]}` : datePart;
}

export function calculateFinalScore(companyScore, lecturerScore) {
  if (
    companyScore === null ||
    companyScore === undefined ||
    lecturerScore === null ||
    lecturerScore === undefined
  ) {
    return null;
  }
  const dn = Number(companyScore);
  const gv = Number(lecturerScore);
  if (Number.isNaN(dn) || Number.isNaN(gv)) return null;
  return Number((0.4 * dn + 0.6 * gv).toFixed(2));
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

function sanitizeCsvCell(value) {
  const str = String(value ?? '');
  // Chống CSV/Excel Formula Injection
  const safe = /^[=+\-@\t\r]/.test(str) ? `'${str}` : str;
  return `"${safe.replace(/"/g, '""')}"`;
}

export function exportGradesToCsv(evaluations) {
  const headers = [
    'STT',
    'Họ và tên',
    'MSSV',
    'Chuyên ngành',
    'Doanh nghiệp',
    'Điểm DN (40%)',
    'Điểm GV (60%)',
    'Tổng kết',
    'Xếp loại',
    'Nhận xét GV',
  ];
  const rows = evaluations.map((ev, index) => {
    const finalScore =
      ev.finalScore !== null && ev.finalScore !== undefined
        ? ev.finalScore
        : calculateFinalScore(ev.companyScore, ev.lecturerScore);
    return [
      index + 1,
      ev.studentName || ev.name || '',
      ev.studentCode || '',
      ev.majorName || '',
      ev.companyShortName || ev.companyName || 'Chưa có',
      ev.companyScore !== null && ev.companyScore !== undefined ? ev.companyScore : '',
      ev.lecturerScore !== null && ev.lecturerScore !== undefined ? ev.lecturerScore : '',
      finalScore !== null ? finalScore : '',
      ev.rankLabel || (finalScore !== null ? getScoreRank(finalScore) : 'Chưa hoàn tất'),
      ev.lecturerComment || '',
    ];
  });

  const csvBody = [headers, ...rows]
    .map((cols) => cols.map(sanitizeCsvCell).join(','))
    .join('\r\n');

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

export function slugifyUsername(text) {
  if (!text) return '';
  return String(text)
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[đĐ]/g, 'd')
    .toLowerCase()
    .replace(/[^a-z0-9]/g, '')
    .slice(0, 64);
}

export function getSafeHttpUrl(url) {
  if (!url || typeof url !== 'string') return '';
  const trimmed = url.trim();
  if (/^https?:\/\//i.test(trimmed)) return trimmed;
  return '';
}
