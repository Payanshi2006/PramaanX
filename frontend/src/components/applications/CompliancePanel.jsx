import { useCallback, useState } from 'react';
import useAuth from '../../hooks/useAuth.js';
import api from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';
import { isExpiryWarning, normalizeCompliance, reviewStatus } from '../../utils/reviewStatus.js';
import { announceActivityChange } from '../../utils/activityEvents.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../StatePanel.jsx';

const STATUS_OPTIONS = [
  { value: '', label: 'All statuses' },
  { value: 'COMPLIANT', label: 'Compliant' },
  { value: 'NON_COMPLIANT', label: 'Non-compliant' },
  { value: 'MANUAL_REVIEW_REQUIRED', label: 'Manual review required' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'NOT_APPLICABLE', label: 'Not applicable' },
];

const OVERRIDE_STATUSES = [
  { value: 'COMPLIANT', label: 'Compliant' },
  { value: 'NON_COMPLIANT', label: 'Non-compliant' },
  { value: 'NOT_APPLICABLE', label: 'Not applicable' },
  { value: 'MANUAL_REVIEW_REQUIRED', label: 'Keep in manual review' },
];

export default function CompliancePanel({ applicationId, onEvaluated }) {
  const { user } = useAuth();
  const [statusFilter, setStatusFilter] = useState('');
  const [running, setRunning] = useState(false);
  const [runError, setRunError] = useState('');
  const [editingId, setEditingId] = useState(null);
  const [overrideStatus, setOverrideStatus] = useState('COMPLIANT');
  const [overrideComment, setOverrideComment] = useState('');
  const [overrideError, setOverrideError] = useState('');
  const [savingOverride, setSavingOverride] = useState(false);

  const canReview = ['ADMIN', 'OFFICER'].includes(user.role);
  const load = useCallback(
    async (signal) => normalizeCompliance(await api.compliance(applicationId, { signal, status: statusFilter || undefined })),
    [applicationId, statusFilter],
  );
  const result = useResource(load);
  const missing = [404, 405, 501].includes(result.error?.response?.status);

  async function run() {
    setRunning(true); setRunError('');
    try { await api.runCompliance(applicationId); result.retry(); onEvaluated?.(); announceActivityChange(); }
    catch (error) { setRunError(getResourceError(error).message); }
    finally { setRunning(false); }
  }

  function startOverride(row) {
    setEditingId(row.id);
    setOverrideStatus(row.status === 'MANUAL_REVIEW_REQUIRED' ? 'COMPLIANT' : row.status);
    setOverrideComment(row.overrideComment || '');
    setOverrideError('');
  }

  function cancelOverride() {
    setEditingId(null);
    setOverrideComment('');
    setOverrideError('');
  }

  async function submitOverride(event, row) {
    event.preventDefault();
    const trimmed = overrideComment.trim();
    if (trimmed.length < 10) {
      setOverrideError('Please enter a justification comment of at least 10 characters.');
      return;
    }
    setSavingOverride(true); setOverrideError('');
    try {
      await api.overrideCompliance(applicationId, row.id, { status: overrideStatus, comment: trimmed });
      setEditingId(null);
      setOverrideComment('');
      result.retry();
      onEvaluated?.();
      announceActivityChange();
    } catch (error) {
      setOverrideError(getResourceError(error).message);
    } finally {
      setSavingOverride(false);
    }
  }

  return <section aria-labelledby="compliance-title"><h2 className="h4" id="compliance-title">Compliance checklist</h2>
    <p className="text-secondary">Recorded rule outcomes support the final review decision.</p>
    <div className="d-flex flex-wrap align-items-end justify-content-between gap-3 mb-3">
      {canReview && <button type="button" className="btn btn-primary" disabled={running} onClick={run}>{running ? 'Checking...' : 'Run compliance check'}</button>}
      <div>
        <label htmlFor="compliance-status-filter" className="form-label small mb-1">Filter by status</label>
        <select
          id="compliance-status-filter"
          className="form-select form-select-sm"
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value)}
        >
          {STATUS_OPTIONS.map((opt) => <option key={opt.value || 'all'} value={opt.value}>{opt.label}</option>)}
        </select>
      </div>
    </div>
    {runError && <div role="alert" className="alert alert-danger">{runError}</div>}
    {result.status === 'loading' ? <StatePanel title="Loading compliance results" message="Getting recorded rule outcomes..." loading />
      : result.status === 'error' ? <StatePanel title={missing ? 'Compliance integration pending' : 'Compliance results unavailable'} message={missing ? 'The checklist service is not available yet. No compliance decision has been inferred.' : getResourceError(result.error).message} error onRetry={result.retry} />
        : result.data.length === 0 ? <StatePanel title={statusFilter ? 'No matching checklist items' : 'No evaluations recorded'} message={statusFilter ? 'No compliance results match the selected status filter.' : 'An empty checklist does not establish compliance. Run the review workflow when evaluation becomes available.'} />
          : <><div className="d-flex flex-wrap gap-3 small mb-3">
            {statusFilter
              ? <span>Showing {result.data.length} filtered {result.data.length === 1 ? 'item' : 'items'}</span>
              : <><span>{result.data.filter((row) => row.status === 'COMPLIANT').length} compliant</span><span>{result.data.filter((row) => row.status === 'NON_COMPLIANT').length} non-compliant</span><span>{result.data.filter((row) => row.status === 'MANUAL_REVIEW_REQUIRED').length} manual review</span></>}
          </div>
            <ul className="list-group">{result.data.map((row, index) => {
              const status = reviewStatus(row.status);
              const expiryWarning = isExpiryWarning(row.reason);
              const canOverride = canReview && row.id != null && (row.status === 'MANUAL_REVIEW_REQUIRED' || row.overridden);
              const isEditing = editingId === row.id;
              return <li key={row.id ?? `${row.ruleCode}-${index}`} className="list-group-item p-3">
                <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
                  <div className="d-flex flex-wrap align-items-center gap-2">
                    <strong>{row.ruleCode}</strong>
                    {row.overridden && <span className="badge text-bg-info">Overridden</span>}
                    {expiryWarning && <span className="badge text-bg-warning">Expires soon</span>}
                  </div>
                  <div className="d-flex align-items-center gap-2">
                    <span className={`badge text-bg-${status.tone}`}>{status.label}</span>
                    {canOverride && !isEditing && (
                      <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => startOverride(row)}>
                        {row.overridden ? 'Edit override' : 'Override'}
                      </button>
                    )}
                  </div>
                </div>
                <p className="mt-2 mb-1">{row.description}</p>
                {expiryWarning
                  ? <div role="status" className="alert alert-warning py-2 mt-1 mb-0 small">{row.reason}</div>
                  : <p className="text-secondary small mb-0">{row.reason || 'No explanation recorded.'}</p>}
                {row.overridden && row.overrideComment && (
                  <p className="small text-primary-emphasis mt-2 mb-0">
                    <strong>Reviewer override note:</strong> {row.overrideComment}
                  </p>
                )}
                {isEditing && (
                  <form className="mt-3 pt-3 border-top" onSubmit={(event) => submitOverride(event, row)}>
                    <div className="row g-2 align-items-end">
                      <div className="col-md-4">
                        <label htmlFor={`override-status-${row.id}`} className="form-label small">New status</label>
                        <select
                          id={`override-status-${row.id}`}
                          className="form-select form-select-sm"
                          value={overrideStatus}
                          onChange={(event) => setOverrideStatus(event.target.value)}
                          disabled={savingOverride}
                        >
                          {OVERRIDE_STATUSES.map((opt) => <option key={opt.value} value={opt.value}>{opt.label}</option>)}
                        </select>
                      </div>
                      <div className="col-12">
                        <label htmlFor={`override-comment-${row.id}`} className="form-label small">Justification comment (required, min 10 chars)</label>
                        <textarea
                          id={`override-comment-${row.id}`}
                          className="form-control form-control-sm"
                          rows={2}
                          maxLength={500}
                          required
                          value={overrideComment}
                          onChange={(event) => setOverrideComment(event.target.value)}
                          disabled={savingOverride}
                          placeholder="Explain why this manual-review item is being overridden..."
                        />
                      </div>
                    </div>
                    {overrideError && <div role="alert" className="alert alert-danger py-2 mt-2 mb-0 small">{overrideError}</div>}
                    <div className="d-flex gap-2 mt-2">
                      <button type="submit" className="btn btn-sm btn-primary" disabled={savingOverride}>{savingOverride ? 'Saving...' : 'Save override'}</button>
                      <button type="button" className="btn btn-sm btn-outline-secondary" disabled={savingOverride} onClick={cancelOverride}>Cancel</button>
                    </div>
                  </form>
                )}
              </li>;
            })}</ul></>}
  </section>;
}
