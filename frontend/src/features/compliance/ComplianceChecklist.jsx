import { useEffect, useState } from 'react';

const COLORS = {
  COMPLIANT: '#1b7f3b',
  NON_COMPLIANT: '#b3261e',
  MANUAL_REVIEW_REQUIRED: '#9a6700',
};
const label = (s) => s.replaceAll('_', ' ');

export default function ComplianceChecklist({ applicationId, token = localStorage.getItem('token') }) {
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    setReport(null);
    setError('');
    fetch(`/api/compliance/${applicationId}`, { headers: { Authorization: `Bearer ${token}` } })
      .then((res) => {
        if (!res.ok) throw new Error(`Could not load checklist (${res.status})`);
        return res.json();
      })
      .then((body) => active && setReport(body.data))
      .catch((e) => active && setError(e.message));
    return () => { active = false; };
  }, [applicationId, token]);

  if (error) return <p role="alert">{error}</p>;
  if (!report) return <p>Loading checklist…</p>;
  if (report.items.length === 0) return <p>This application has not been evaluated yet.</p>;

  const { summary, items } = report;
  return (
    <section>
      <h2>Compliance checklist</h2>
      <p>
        Score: <strong>{summary.score}%</strong> · {label(summary.overallStatus)} · {summary.compliant} passed,{' '}
        {summary.nonCompliant} failed, {summary.manualReview} for review
      </p>
      <table>
        <thead>
          <tr><th>Rule</th><th>Check</th><th>Status</th><th>Reason</th></tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.ruleCode}>
              <td>{item.ruleCode}</td>
              <td>{item.description}</td>
              <td style={{ color: COLORS[item.status] }}>{label(item.status)}</td>
              <td>{item.reason}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p><small>Advisory only. Authorised officials make the final decision.</small></p>
    </section>
  );
}
