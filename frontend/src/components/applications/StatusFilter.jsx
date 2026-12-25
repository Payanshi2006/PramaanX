import { applicationStatuses } from '../../config/applicationStatuses.js';

export default function StatusFilter({ value, onChange }) {
  return <div><label className="form-label small fw-semibold" htmlFor="applicationStatus">Status</label>
    <select className="form-select" id="applicationStatus" value={value} onChange={(event) => onChange(event.target.value)}>
      <option value="">All statuses</option>
      {Object.entries(applicationStatuses).map(([status, { label }]) => <option key={status} value={status}>{label}</option>)}
    </select>
  </div>;
}
