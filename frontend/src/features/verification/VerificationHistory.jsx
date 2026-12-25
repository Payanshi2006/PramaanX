import { useEffect, useState } from 'react';

const label = (s) => s.replaceAll('_', ' ');

export default function VerificationHistory({ documentId, token = localStorage.getItem('token') }) {
  const [records, setRecords] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    setRecords(null);
    setError('');
    fetch(`/api/verification/${documentId}/history`, { headers: { Authorization: `Bearer ${token}` } })
      .then((res) => {
        if (!res.ok) throw new Error(`Could not load history (${res.status})`);
        return res.json();
      })
      .then((body) => active && setRecords(body.data))
      .catch((e) => active && setError(e.message));
    return () => { active = false; };
  }, [documentId, token]);

  if (error) return <p role="alert">{error}</p>;
  if (!records) return <p>Loading history…</p>;
  if (records.length === 0) return <p>No verification attempts yet.</p>;

  return (
    <section>
      <h2>Verification history</h2>
      <table>
        <thead>
          <tr><th>Checked at</th><th>Method</th><th>Source</th><th>Status</th><th>Details</th></tr>
        </thead>
        <tbody>
          {records.map((r) => (
            <tr key={r.id}>
              <td>{r.checkedAt ? new Date(r.checkedAt).toLocaleString('en-IN') : '-'}</td>
              <td>{label(r.method)}</td>
              <td>{r.sourceName ?? '-'}</td>
              <td>{label(r.status)}</td>
              <td>{r.responseSummary}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
