// 5 tiêu chí đánh giá của Doanh nghiệp — key khớp 100% với DTO Backend (EvaluationDto & CompanyEvaluationRequest)

export const EVALUATION_CRITERIA = [
  {
    key: 'scoreAttitude',
    label: 'Tinh thần làm việc, kỷ luật',
    shortLabel: 'Tinh thần làm việc',
  },
  {
    key: 'scoreTechnical',
    label: 'Kỹ năng chuyên môn',
    shortLabel: 'Kỹ năng chuyên môn',
  },
  {
    key: 'scoreCommunication',
    label: 'Kỹ năng giao tiếp',
    shortLabel: 'Kỹ năng giao tiếp',
  },
  {
    key: 'scoreCreativity',
    label: 'Tính chủ động, sáng tạo',
    shortLabel: 'Tính chủ động, sáng tạo',
  },
  {
    key: 'scoreDeadline',
    label: 'Hoàn thành đúng deadline',
    shortLabel: 'Hoàn thành đúng deadline',
  },
];

export const FIELD_OPTIONS = [
  'Tất cả lĩnh vực',
  'Thiết kế thủy lợi',
  'Quản lý dự án',
  'Khảo sát địa chất',
  'Quy hoạch thủy lợi',
  'Thi công đê điều',
  'Môi trường nước',
];
