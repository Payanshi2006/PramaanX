import { useCallback, useState, useEffect, useRef } from 'react';
import client from '../../api/axiosClient.js';
import { unwrapList, unwrapResource, getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';

import { comparisonValues, explainFinding } from '../../utils/anomalyReview.js';

const transitions = { OPEN: ['IN_REVIEW'], IN_REVIEW: ['CONFIRMED', 'DISMISSED'], CONFIRMED: ['RESOLVED'] };
const labels = { IN_REVIEW: 'Start review', CONFIRMED: 'Confirm', DISMISSED: 'Dismiss', RESOLVED: 'Resolve' };

function Evidence({ row }) {
  const [error, setError] = useState('');
  const values = comparisonValues(row);

  async function download(doc) {
    setError('');
    try {
      const { data } = await client.get('/anomalies/' + row.id + '/documents/' + doc.documentId +
        '/versions/' + doc.versionId, { responseType: 'blob', headers: { Accept: '*/*' } });
      const link = document.createElement('a');
      link.href = URL.createObjectURL(data);
      const extension = { 'application/pdf': '.pdf', 'image/png': '.png', 'image/jpeg': '.jpg' }[data.type] || '';
      link.download = 'document-' + doc.documentId + '-v' + doc.versionNumber + extension;
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href), 10000);
    } catch {
      setError('Could not download this evidence version.');
    }
  }

  return <div className="d-flex gap-3 flex-wrap mb-2">
    {values.length > 0 && <dl className="d-flex gap-3 flex-wrap w-100 mb-0">
      {values.map(({ label, value, doc }) => <div key={label} className="bg-body-tertiary rounded p-2 flex-fill">
        <dt className="small text-secondary">{label}</dt>
        <dd className="mb-0"><code>{value}</code>
          {doc && <span className="small ms-2">Document #{doc.documentId} / v{doc.versionNumber}</span>}
        </dd>
      </div>)}
    </dl>}
    {row.documents?.map(doc => <button key={doc.versionId} type="button" className="btn btn-link btn-sm p-0"
      onClick={() => download(doc)}>Download document #{doc.documentId} / v{doc.versionNumber}</button>)}
    {error && <span className="text-danger small" role="alert">{error}</span>}
  </div>;
}

function Badges({ row }) {
  if (row.type === 'EXACT_DUPLICATE') return <span className="badge text-bg-dark">Exact duplicate · byte verified</span>;
  if (row.advisory) return <span className="badge text-bg-info">Advisory AI · verify manually</span>;
  if (row.type === 'UNREADABLE') return <span className="badge text-bg-light">Low confidence</span>;
  if (row.type === 'MISSING') return <span className="badge text-bg-light">Incomplete evidence</span>;
  return <span className="badge text-bg-light">Rule-based comparison</span>;
}

function ReviewModal({ row, busy, error, onClose, onSubmit }) {
  const [comment, setComment] = useState('');
  const dialog = useRef(null);
  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => element.close();
  }, []);

  return <dialog ref={dialog} className="border-0 rounded-3 shadow p-4" aria-labelledby="review-title"
    onCancel={event => { event.preventDefault(); if (!busy) onClose(); }}>
    <form style={{ width: 'min(26rem, 72vw)' }} onSubmit={event => {
      event.preventDefault();
      const fields = new FormData(event.currentTarget);
      const reason = fields.get('reason').trim();
      if (busy || !reason) return;
      onSubmit('/anomalies/' + row.id + '/review', { reason, status: fields.get('status') });
    }}>
      <h2 id="review-title" className="h5">Review finding #{row.id}</h2>
      <p><Badges row={row} /> {explainFinding(row)}</p>
      <Evidence row={row} />
      <label className="form-label" htmlFor="decision">Decision</label>
      <select name="status" id="decision" className="form-select mb-3" required>
        {transitions[row.status].map(status => <option key={status} value={status}>{labels[status]}</option>)}
      </select>
      <label htmlFor="review-comment" className="form-label">Reviewer comment (required)</label>
      <textarea id="review-comment" name="reason" rows={4} className="form-control" required
        value={comment} maxLength={1000} onChange={event => setComment(event.target.value)}
        placeholder="Explain the evidence behind your decision" />
      <div className="text-end small text-secondary">{comment.length}/1000</div>
      {error && <p role="alert" className="text-danger mt-2">{error}</p>}
      <div className="d-flex gap-2 justify-content-end mt-4">
        <button type="button" className="btn btn-light" disabled={busy} onClick={onClose}>Cancel</button>
        <button className="btn btn-primary" disabled={busy || !comment.trim()}>{busy ? 'Saving...' : 'Save review'}</button>
      </div>
    </form>
  </dialog>;
}

export default function AnomalyList({ id, onChanged }) {
  const [severity, setSeverity] = useState('');
  const load = useCallback(async signal => {
    const path = '/anomalies/' + id;
    const [list, counts] = await Promise.all([
      client.get(path, { signal, params: severity ? { severity } : {} }),
      client.get(path + '/summary', { signal }),
    ]);
    return { rows: unwrapList(list), counts: unwrapResource(counts) };
  }, [id, severity]);
  const result = useResource(load);
  const [selected, setSelected] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [summary, setSummary] = useState('');

  async function submit(path, body) {
    if (busy) return;
    setBusy(true);
    setError('');
    setSummary('');
    try {
      const data = unwrapResource(await client.post(path, body, { timeout: body ? 15000 : 90000 }));
      setSummary(body ? 'Review saved.' :
        data.pairsChecked + ' document pairs checked, ' + data.newFindings + ' new findings, ' +
        data.skipped + ' documents skipped.' +
        (data.aiFailures ? ' Advisory AI unavailable for ' + data.aiFailures + ' checks. Local findings saved.' : '') + (data.pairsChecked ? '' : ' Two readable extractions with labeled fields are required.'));
      setSelected(null);
      result.retry();
      onChanged?.();
    } catch (err) {
      setError(getResourceError(err).message);
    } finally {
      setBusy(false);
    }
  }

  return <section className="surface p-4 mb-4" aria-label="Document anomalies">
    <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
      <h2 className="h5 mb-0">Document anomalies</h2>
      <button className="btn btn-primary btn-sm" disabled={busy || result.status === 'loading'}
        onClick={() => submit('/validation/' + id + '/analyze')}>Compare documents</button>
    </div>
    <div className="d-flex flex-wrap align-items-center gap-3 mb-3">
      <label className="d-flex align-items-center gap-2">Severity
        <select className="form-select form-select-sm" value={severity} onChange={e => setSeverity(e.target.value)}>
          {['', 'HIGH', 'MEDIUM', 'LOW'].map(level => <option key={level} value={level}>
            {level || 'All'} {result.data && '(' + (level ? result.data.counts.bySeverity[level] : result.data.counts.total) + ')'}
          </option>)}
        </select>
      </label>
      {result.data && <span className="small text-secondary">
        {result.data.counts.total} total · {result.data.counts.byStatus.OPEN} open · {result.data.counts.byStatus.IN_REVIEW} in review · {result.data.counts.byStatus.RESOLVED} resolved
      </span>}
    </div>
    {summary && <p role="status">{summary}</p>}
    {!selected && error && <p role="alert" className="text-danger">{error}</p>}
    {result.status === 'loading' && <p role="status">Loading findings...</p>}
    {result.status === 'error' && <p role="alert">{getResourceError(result.error).message}
      <button className="btn btn-link" onClick={result.retry}>Retry</button></p>}
    {result.data?.rows.length === 0 && <p className="text-secondary mb-0">{severity ? 'No findings at this severity.' : 'No findings recorded.'}</p>}
    {result.data?.rows.map(row => <article key={row.id} className="border-top py-3">
      <div className="d-flex flex-wrap gap-2 align-items-center mb-2">
        <span className={'badge text-bg-' + ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'secondary' }[row.severity])}>{row.severity.toLowerCase()} severity</span>
        <Badges row={row} />
        <strong>{explainFinding(row)}</strong>
        <span className="ms-auto small">{row.status.replaceAll('_', ' ')}</span>
      </div>
      <Evidence row={row} />
      {transitions[row.status] && <button type="button" disabled={busy}
        aria-label={`Review finding ${row.id}: ${row.field}`} className="btn btn-outline-primary btn-sm" onClick={() => { setError(''); setSelected(row); }}>Review</button>}
    </article>)}
    {selected && <ReviewModal row={selected} busy={busy} error={error} onSubmit={submit}
      onClose={() => { setSelected(null); setError(''); }} />}
  </section>;
}
