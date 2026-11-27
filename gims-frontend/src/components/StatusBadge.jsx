import React from 'react';

const STATUS_MAP = {
  // Trạng thái vị trí tuyển dụng
  approved: { label: 'Đang tuyển', tone: 'success' },
  pending: { label: 'Chờ duyệt', tone: 'warning' },
  draft: { label: 'Bản nháp', tone: 'neutral' },
  rejected: { label: 'Đã từ chối', tone: 'error' },
  closed: { label: 'Đã thu hồi', tone: 'neutral' },

  // Trạng thái sinh viên / thực tập
  'Đang thực tập': { label: 'Đang thực tập', tone: 'info' },
  'Cần theo dõi': { label: 'Cần theo dõi', tone: 'warning' },
  'Chưa bắt đầu': { label: 'Chưa bắt đầu', tone: 'neutral' },

  // Trạng thái bài nộp / nhiệm vụ
  'Đã nộp': { label: 'Đã nộp', tone: 'success' },
  'Chờ nộp': { label: 'Chờ nộp', tone: 'warning' },
  'Chưa mở nộp': { label: 'Chưa mở nộp', tone: 'neutral' },
  'Đã đóng': { label: 'Đã đóng', tone: 'neutral' },
  'Đang mở': { label: 'Đang mở', tone: 'info' },
  'Sắp mở': { label: 'Sắp mở', tone: 'warning' },

  // Trạng thái đợt đăng ký
  open: { label: 'Đang mở đăng ký', tone: 'success' },
  completed: { label: 'Đã kết thúc', tone: 'neutral' },
};

export default function StatusBadge({ status, label, tone }) {
  const mapped = STATUS_MAP[status] || { label: label || status, tone: tone || 'neutral' };
  const finalLabel = label || mapped.label;
  const finalTone = tone || mapped.tone;

  return <span className={`badge badge-${finalTone}`}>{finalLabel}</span>;
}
