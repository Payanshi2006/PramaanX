import useAuth from '../../hooks/useAuth.js';
import { dashboardRoles } from '../../config/dashboardRoles.js';
import { Link } from 'react-router-dom';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

const sampleData = [
  { name: 'Documents', count: 24 }, { name: 'Verified', count: 18 },
  { name: 'In review', count: 4 }, { name: 'Flagged', count: 2 },
];

export default function Dashboard() {
  const { user } = useAuth();
  const workspace = dashboardRoles[user.role];
  return <section aria-labelledby="page-title">
    <p className="eyebrow">{workspace.eyebrow}</p>
    <div className="d-flex flex-wrap align-items-start justify-content-between gap-3 mb-4">
      <div><h1 id="page-title">{workspace.title}</h1><p className="text-secondary mb-0">{workspace.description}</p></div>
      <div className="d-flex flex-wrap gap-2">{workspace.actions.map((action, index) => <Link key={action.to} className={`btn ${index === 0 ? 'btn-primary' : 'btn-outline-secondary'}`} to={action.to}>{action.label} <span aria-hidden="true">&rarr;</span></Link>)}</div>
    </div>
    <div className="alert alert-info small" role="note">Dashboard preview: the figures below are sample data. Live metrics will be connected in the integration phase.</div>
    <div className="row g-3 mb-4">
      {sampleData.map(({ name, count }) => <div key={name} className="col-6 col-xl-3"><div className="surface p-4 h-100"><p className="text-secondary small mb-2">{name} <span className="sample-label">Sample</span></p><span className="stat-value">{count}</span></div></div>)}
    </div>
    <div className="row g-4">
      <div className="col-lg-8"><div className="surface p-4 h-100"><h2 className="h5">Document snapshot</h2><p className="small text-secondary">Sample distribution for layout preview</p>
        <div className="chart-container" role="img" aria-label="Sample counts: 24 documents, 18 verified, 4 in review, 2 flagged.">
          <ResponsiveContainer width="100%" height="100%"><BarChart data={sampleData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }} accessibilityLayer><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" tick={{ fontSize: 12 }} /><YAxis allowDecimals={false} /><Tooltip /><Bar isAnimationActive={false} dataKey="count" name="Sample count" fill="#276e63" radius={[5, 5, 0, 0]} maxBarSize={52} /></BarChart></ResponsiveContainer>
        </div>
      </div></div>
      <div className="col-lg-4"><div className="surface p-4 h-100"><h2 className="h5">Your review workflow</h2><ol className="workflow"><li><strong>Collect documents</strong><p>Prepare institutional records for upload.</p></li><li><strong>Verify authenticity</strong><p>Check sources and investigate anomalies.</p></li><li><strong>Review compliance</strong><p>Evaluate results against the rule catalog.</p></li></ol><Link to="/verification" className="link-success">Explore verification &rarr;</Link></div></div>
    </div>
  </section>;
}
