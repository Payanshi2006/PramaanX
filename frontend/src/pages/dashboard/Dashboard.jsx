import { Link } from 'react-router-dom';
import ApplicationStatusChart from '../../components/dashboard/ApplicationStatusChart.jsx';
import useAuth from '../../hooks/useAuth.js';
import useResource from '../../hooks/useResource.js';
import { dashboardRoles } from '../../config/dashboardRoles.js';
import api from '../../api/activityApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useActivityRefresh from '../../hooks/useActivityRefresh.js';
import StatePanel from '../../components/StatePanel.jsx';

const loadSummary = async (signal) => ({ ...await api.summary({ signal }), refreshedAt: new Date().toLocaleTimeString() });

export default function Dashboard() {
  const { user } = useAuth();
  const workspace = dashboardRoles[user.role];
  const summary = useResource(loadSummary);
  useActivityRefresh(summary.retry);
  const data = summary.data;

  return <section aria-labelledby="page-title">
    <p className="eyebrow">{workspace.eyebrow}</p>
    <div className="page-heading d-flex flex-wrap align-items-start justify-content-between gap-3 mb-4">
      <div><h1 id="page-title">{workspace.title}</h1><p className="text-secondary mb-0">{workspace.description}</p></div>
      <div className="d-flex flex-wrap gap-2">{workspace.actions.map((action, index) => <Link key={action.to} className={`btn ${index === 0 ? 'btn-primary' : 'btn-outline-secondary'}`} to={action.to}>{action.label} &rarr;</Link>)}</div>
    </div>
    {summary.status === 'loading' ? <StatePanel title="Loading dashboard" message="Getting your latest accessible records..." loading />
      : summary.status === 'error' ? <StatePanel title="Dashboard unavailable" message={getResourceError(summary.error).message} error onRetry={summary.retry} />
        : <>
          <p className="small text-secondary">Live counts for records you can access. Refreshed at {data.refreshedAt}.</p>
          <div className="dashboard-metrics mb-4" aria-label="Workspace counts">{[
            ['Applications', data.applications], ['Documents', data.documents],
            ['Under review', data.applicationStatusCounts.UNDER_REVIEW || 0], ['Unread notifications', data.unreadNotifications],
          ].map(([label, count]) => <div key={label} className="metric-item"><div className="surface metric-card"><p className="metric-label">{label}</p><span className="stat-value" aria-label={`${label}: ${count}`}>{count.toLocaleString()}</span></div></div>)}</div>
          <div className="surface p-4"><div className="section-heading"><h2 className="h5 mb-0">Application status</h2><button className="btn btn-sm btn-outline-secondary" onClick={summary.retry}>Refresh dashboard</button></div>
            <ApplicationStatusChart counts={data.applicationStatusCounts} total={data.applications} />
          </div>
        </>}
  </section>;
}
