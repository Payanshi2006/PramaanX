import { useCallback, useState } from 'react';
import client from '../../api/axiosClient.js';
import { unwrapList, unwrapResource, getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';

const transitions = { OPEN: ['IN_REVIEW'], IN_REVIEW: ['CONFIRMED', 'DISMISSED'], CONFIRMED: ['RESOLVED'] };
const labels = { IN_REVIEW: 'Start review', CONFIRMED: 'Confirm', DISMISSED: 'Dismiss', RESOLVED: 'Resolve' };

function Evidence({ value }) {
  let e;
  try { e = JSON.parse(value); } catch { return null; }
  if (!e?.leftVersionId || !e.rightVersionId) return null;
  return <p className="small text-secondary">Version #{e.leftVersionId} ({e.left}) vs #{e.rightVersionId} ({e.right})</p>;
}

export default function AnomalyList({ id, onChanged }) {
  const load = useCallback(async signal => unwrapList(await client.get('/anomalies/' + id, { signal })), [id]);
  const result = useResource(load);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [summary, setSummary] = useState('');

  async function submit(path, body) {
    if (busy) return;
    setBusy(true);
    setError('');
    setSummary('');
    try {
      const data = unwrapResource(await client.post(path, body));
      setSummary(body ? 'Review saved.' :
        data.pairsChecked + ' document pairs checked, ' + data.newFindings + ' new findings, ' +
        data.skipped + ' documents skipped.' + (data.pairsChecked ? '' : ' Two readable extractions with labeled fields are required.'));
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
    {summary && <p role="status">{summary}</p>}
    {error && <p role="alert" className="text-danger">{error}</p>}
    {result.status === 'loading' && <p role="status">Loading findingsâ€¦</p>}
    {result.status === 'error' && <p role="alert">{getResourceError(result.error).message}
      <button className="btn btn-link" onClick={result.retry}>Retry</button></p>}
    {result.data?.length === 0 && <p className="text-secondary mb-0">No findings recorded.</p>}
    {result.data?.map(row => <article key={row.id} className="border-top py-3">
      <div className="d-flex flex-wrap gap-2 align-items-center mb-2">
        <span className={'badge text-bg-' + ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'secondary' }[row.severity])}>{row.severity}</span>
        <strong>{row.field?.replaceAll('_', ' ')} Â· {row.type.replaceAll('_', ' ')}</strong>
        <span className="ms-auto small">{row.status.replaceAll('_', ' ')}</span>
      </div>
      <Evidence value={row.evidence} />
      {transitions[row.status] && <form className="d-flex flex-wrap gap-2" onSubmit={event => {
        event.preventDefault();
        const reason = event.currentTarget.elements.reason.value.trim();
        if (!reason) { setError('Enter a review reason.'); return; }
        const status = event.nativeEvent.submitter?.value || transitions[row.status][0];
        submit('/anomalies/' + row.id + '/review', { reason, status });
      }}>
        <input name="reason" className="form-control" aria-label={'Review reason for finding ' + row.id}
          required maxLength={1000} placeholder="Reason for this decision" />
        {transitions[row.status].map(status => <button key={status} value={status}
          disabled={busy} className="btn btn-outline-primary btn-sm">{labels[status]}</button>)}
      </form>}
    </article>)}
  </section>;
}
