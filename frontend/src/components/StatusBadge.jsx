import { applicationStatuses } from '../config/applicationStatuses.js';

export default function StatusBadge({ status }) {
  const known = Object.hasOwn(applicationStatuses, status) ? applicationStatuses[status] : null;
  const label = known?.label || (typeof status === 'string' && status ? status.replaceAll('_', ' ').toLowerCase() : 'Unknown');
  return <span className={`badge rounded-pill text-bg-${known?.tone || 'secondary'}`}>{label}</span>;
}
