import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import useAuth from '../../hooks/useAuth.js';
import useResource from '../../hooks/useResource.js';
import { dashboardRoles } from '../../config/dashboardRoles.js';
import { applicationStatuses } from '../../config/applicationStatuses.js';
import api from '../../api/activityApi.js';
import { getResourceError } from '../../api/resourceData.js';
import { ACTIVITY_EVENT } from '../../utils/activityEvents.js';
import StatePanel from '../../components/StatePanel.jsx';

const loadSummary = (signal) => api.summary({ signal });

export default function Dashboard() {
  const { user } = useAuth();
  const workspace = dashboardRoles[user.role];
  const summary = useResource(loadSummary);
  useEffect(() => {
    window.addEventListener(ACTIVITY_EVENT, summary.retry);
    return () => window.removeEventListener(ACTIVITY_EVENT, summary.retry);
  }, [summary.retry]);
  const data = summary.data;
  const chart = data ? Object.entries(applicationStatuses).map(([key, { label }]) => ({ name: label, count: data.applicationStatusCounts[key] || 0 })) : [];

  return <section aria-labelledby="page-title">
    <p className="eyebrow">{workspace.eyebrow}</p>
    <div className="d-flex flex-wrap align-items-start justify-content-between gap-3 mb-4">
      <div><h1 id="page-title">{workspace.title}</h1><p className="text-secondary mb-0">{workspace.description}</p></div>
      <div className="d-flex flex-wrap gap-2">{workspace.actions.map((action, index) => <Link key={action.to} className={`btn ${index === 0 ? 'btn-primary' : 'btn-outline-secondary'}`} to={action.to}>{action.label} &rarr;</Link>)}</div>
    </div>
    {summary.status === 'loading' ? <StatePanel title="Loading dashboard" message="Getting your latest accessible records..." loading />
      : summary.status === 'error' ? <StatePanel title="Dashboard unavailable" message={getResourceError(summary.error).message} error onRetry={summary.retry} />
        : <>
          <p className="small text-secondary">Live counts for records you can access.</p>
          <div className="row g-3 mb-4">{[
            ['Applications', data.applications], ['Documents', data.documents],
            ['Under review', data.applicationStatusCounts.UNDER_REVIEW || 0], ['Unread notifications', data.unreadNotifications],
          ].map(([label, count]) => <div key={label} className="col-6 col-xl-3"><div className="surface p-4 h-100"><p className="text-secondary small mb-2">{label}</p><span className="stat-value">{count}</span></div></div>)}</div>
          <div className="surface p-4"><div className="d-flex justify-content-between align-items-center gap-3"><h2 className="h5">Application status</h2><button className="btn btn-sm btn-outline-secondary" onClick={summary.retry}>Refresh dashboard</button></div>
            {data.applications === 0 ? <p className="text-secondary mb-0 mt-3">No applications in your accessible workspace yet.</p>
              : <div className="chart-container mt-3" role="img" aria-label={chart.map((item) => `${item.name}: ${item.count}`).join(', ')}><ResponsiveContainer width="100%" height="100%"><BarChart data={chart} margin={{ top: 10, right: 10, left: -20, bottom: 0 }} accessibilityLayer><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" tick={{ fontSize: 11 }} interval={0} /><YAxis allowDecimals={false} /><Tooltip /><Bar isAnimationActive={false} dataKey="count" name="Applications" fill="#276e63" radius={[5, 5, 0, 0]} maxBarSize={52} /></BarChart></ResponsiveContainer></div>}
          </div>
        </>}
  </section>;
}
