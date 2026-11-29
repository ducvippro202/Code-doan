import React from 'react';
import { getStatusMeta } from '../constants/statuses';

export default function StatusBadge({ domain, status, label, tone }) {
  const mapped = getStatusMeta(domain, status);
  const finalLabel = label || mapped.label;
  const finalTone = tone || mapped.tone;

  return <span className={`badge badge-${finalTone}`}>{finalLabel}</span>;
}
