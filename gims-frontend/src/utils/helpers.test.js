import {
  calculateFinalScore,
  getAcademicYearLabel,
  getOffsetIsoDate,
  getSafeHttpUrl,
  getScoreRank,
  isValidIsoDate,
  isoToVnDate,
  slugifyUsername,
  vnDateToIso,
} from './helpers';

describe('helpers.js utilities', () => {
  it('converts between ISO yyyy-MM-dd and Vietnamese dd/MM/yyyy accurately', () => {
    expect(isoToVnDate('2026-03-15')).toBe('15/03/2026');
    expect(vnDateToIso('15/03/2026')).toBe('2026-03-15');
    expect(vnDateToIso('5-1-2026')).toBe('2026-01-05');
    expect(vnDateToIso('2026-03-15')).toBe('2026-03-15');
    expect(vnDateToIso('31/02/2026')).toBe('');
    expect(isValidIsoDate('2024-02-29')).toBe(true);
    expect(isValidIsoDate('2025-02-29')).toBe(false);
  });

  it('computes relative offset dates and dynamic academic year labels', () => {
    expect(getOffsetIsoDate(0)).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    expect(getAcademicYearLabel(new Date(2026, 8, 15))).toBe('2026–2027');
    expect(getAcademicYearLabel(new Date(2027, 2, 10))).toBe('2026–2027');
  });

  it('calculates weighted final score (40% DN + 60% GV) and all 5 rank tiers', () => {
    expect(calculateFinalScore(8.0, 9.0)).toBe(8.6);
    expect(calculateFinalScore(null, 9.0)).toBeNull();
    expect(getScoreRank(9.2)).toBe('Xuất sắc');
    expect(getScoreRank(8.0)).toBe('Giỏi');
    expect(getScoreRank(7.5)).toBe('Khá');
    expect(getScoreRank(5.5)).toBe('Trung bình');
    expect(getScoreRank(4.9)).toBe('Không đạt');
    expect(getScoreRank(null)).toBe('Chưa xếp loại');
  });

  it('slugifies Vietnamese names cleanly and blocks non-HTTP(S) URLs against XSS', () => {
    expect(slugifyUsername('Nguyễn Văn Đạt')).toBe('nguyenvandat');
    expect(getSafeHttpUrl('https://tlu.edu.vn')).toBe('https://tlu.edu.vn');
    expect(getSafeHttpUrl('http://example.com/a')).toBe('http://example.com/a');
    expect(getSafeHttpUrl('javascript:alert(1)')).toBe('');
    expect(getSafeHttpUrl('data:text/html,<h1>x</h1>')).toBe('');
  });
});
