import { Link } from 'react-router-dom';
import { BarChart, Bar, Cell, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import { applicationStatuses } from '../../config/applicationStatuses.js';

const colors = { DRAFT: '#6c757d', SUBMITTED: '#276caa', UNDER_REVIEW: '#ad710b', APPROVED: '#24715d', REJECTED: '#af4148' };

export default function ApplicationStatusChart({ counts, total }) {
  const keys = [...new Set([...Object.keys(applicationStatuses), ...Object.keys(counts)])];
  const data = keys.map((key) => ({ key, name: (Object.hasOwn(applicationStatuses, key) ? applicationStatuses[key].label : null) || key.replaceAll('_', ' ').toLowerCase(), count: counts[key] || 0 }));
  return <>
    {total === 0 ? <p className="text-secondary mb-0 mt-3">No applications in your accessible workspace yet.</p>
      : <div className="chart-container mt-3" role="img" aria-label={data.map((item) => `${item.name}: ${item.count}`).join(', ')}><ResponsiveContainer width="100%" height="100%"><BarChart data={data} margin={{ top: 10, right: 10, left: -20, bottom: 18 }} accessibilityLayer><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" tick={{ fontSize: 10 }} interval={0} angle={-12} textAnchor="end" height={42} /><YAxis allowDecimals={false} /><Tooltip /><Bar isAnimationActive={false} dataKey="count" name="Applications" radius={[5, 5, 0, 0]} maxBarSize={52}>{data.map((item) => <Cell key={item.key} fill={Object.hasOwn(colors, item.key) ? colors[item.key] : '#6c757d'} />)}</Bar></BarChart></ResponsiveContainer></div>}
    <details className="mt-3"><summary className="small">View status counts</summary><div className="table-responsive"><table className="table table-sm mt-2"><caption className="visually-hidden">Application counts by status</caption><thead><tr><th scope="col">Status</th><th scope="col">Applications</th></tr></thead><tbody>{data.map((item) => <tr key={item.key}><th scope="row" className="fw-normal">{Object.hasOwn(applicationStatuses, item.key) ? <Link to={`/applications?status=${encodeURIComponent(item.key)}`}>{item.name}</Link> : item.name}</th><td>{item.count}</td></tr>)}</tbody></table></div></details>
  </>;
}
