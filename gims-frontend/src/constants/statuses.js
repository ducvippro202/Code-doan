// Single Source of Truth cho toàn bộ trạng thái hệ thống (đồng bộ Enum UPPERCASE từ Backend)

export const STATUS_MAPS = {
  batch: {
    OPEN: { label: 'Đang mở đăng ký', tone: 'success' },
    CLOSED: { label: 'Đã đóng đăng ký', tone: 'warning' },
    COMPLETED: { label: 'Đã kết thúc', tone: 'neutral' },
  },
  position: {
    DRAFT: { label: 'Bản nháp', tone: 'neutral' },
    PENDING: { label: 'Chờ duyệt', tone: 'warning' },
    APPROVED: { label: 'Đang tuyển', tone: 'success' },
    REJECTED: { label: 'Đã từ chối', tone: 'error' },
    CLOSED: { label: 'Đã thu hồi', tone: 'neutral' },
  },
  positionFaculty: {
    PENDING: { label: 'Chờ duyệt', tone: 'warning' },
    APPROVED: { label: 'Đã duyệt', tone: 'success' },
    REJECTED: { label: 'Đã từ chối', tone: 'error' },
    CLOSED: { label: 'Đã thu hồi', tone: 'neutral' },
  },
  application: {
    NONE: { label: 'Chưa đăng ký', tone: 'neutral' },
    PENDING: { label: 'Chờ duyệt', tone: 'warning' },
    APPROVED: { label: 'Đã duyệt', tone: 'success' },
    REJECTED: { label: 'Từ chối', tone: 'error' },
  },
  intern: {
    NOT_STARTED: { label: 'Chưa bắt đầu', tone: 'neutral' },
    IN_PROGRESS: { label: 'Đang thực tập', tone: 'info' },
    NEEDS_ATTENTION: { label: 'Cần theo dõi', tone: 'warning' },
    COMPLETED: { label: 'Hoàn thành', tone: 'success' },
  },
  task: {
    UPCOMING: { label: 'Sắp mở', tone: 'warning' },
    OPEN: { label: 'Đang mở', tone: 'info' },
    CLOSED: { label: 'Đã đóng', tone: 'neutral' },
  },
  submission: {
    NOT_SUBMITTED: { label: 'Chờ nộp', tone: 'warning' },
    NOT_OPEN: { label: 'Chưa mở nộp', tone: 'neutral' },
    SUBMITTED: { label: 'Đã nộp', tone: 'success' },
    LATE: { label: 'Nộp trễ hạn', tone: 'warning' },
    REVIEWED: { label: 'Đã nhận xét', tone: 'success' },
  },
};

export function getStatusMeta(domain, status) {
  if (domain && STATUS_MAPS[domain] && STATUS_MAPS[domain][status]) {
    return STATUS_MAPS[domain][status];
  }
  for (const map of Object.values(STATUS_MAPS)) {
    if (map[status]) return map[status];
  }
  return { label: status || '—', tone: 'neutral' };
}
