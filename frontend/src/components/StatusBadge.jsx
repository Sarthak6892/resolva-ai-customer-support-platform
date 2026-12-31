const COLOR_MAP = {
  OPEN: 'badge-blue',
  ASSIGNED: 'badge-indigo',
  IN_PROGRESS: 'badge-amber',
  RESOLVED: 'badge-green',
  CLOSED: 'badge-slate',
  LOW: 'badge-slate',
  MEDIUM: 'badge-blue',
  HIGH: 'badge-amber',
  URGENT: 'badge-red',
  PLACED: 'badge-slate',
  PROCESSING: 'badge-amber',
  SHIPPED: 'badge-blue',
  DELIVERED: 'badge-green',
  CANCELLED: 'badge-red',
  UPLOADED: 'badge-slate',
  PROCESSED: 'badge-green',
  FAILED: 'badge-red',
  PUBLIC: 'badge-green',
  INTERNAL: 'badge-amber',
  ADMIN: 'badge-red',
  SUPPORT_AGENT: 'badge-indigo',
  CUSTOMER: 'badge-blue',
};

export default function StatusBadge({ value }) {
  if (!value) return null;
  const cls = COLOR_MAP[value] || 'badge-slate';
  return <span className={`badge ${cls}`}>{value.replaceAll('_', ' ')}</span>;
}
