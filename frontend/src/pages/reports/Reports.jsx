import { Link } from 'react-router-dom';
import useAuth from '../../hooks/useAuth.js';
import useResource from '../../hooks/useResource.js';
import applicationApi from '../../api/applicationApi.js';
import { getResourceError } from '../../api/resourceData.js';
import StatePanel from '../../components/StatePanel.jsx';
const load = signal => applicationApi.list({ signal });
function ReviewerReports() {
 const result = useResource(load);
 return result.status === 'loading' ? <StatePanel title="Loading report workspaces" message="Getting accessible applications…" loading />
  : result.status === 'error' ? <StatePanel title="Reports unavailable" message={getResourceError(result.error).message} error onRetry={result.retry} />
  : result.data.length === 0 ? <StatePanel title="No applications to report on" message="Reports become available when an application exists." />
  : <ul className="list-unstyled surface p-4">{result.data.map(app => <li className="border-bottom py-3" key={app.id}><Link to={`/applications/${app.id}`}>Open report workspace for {app.title} (#{app.id})</Link><p className="small text-secondary mb-0">{app.institutionName || 'Institution not supplied'} · {app.academicYear}</p></li>)}</ul>;
}
export default function Reports() {
 const { user } = useAuth();
 return <section aria-labelledby="page-title"><p className="eyebrow">REPORTS</p><h1 id="page-title">Validation reports</h1>
  <p className="text-secondary">Open an application and select Export PDF report to generate a snapshot of its saved checklist and findings.</p>
  {['ADMIN', 'OFFICER'].includes(user.role) ? <ReviewerReports /> : <StatePanel title="Reviewer access required" message="Full PDF reports contain reviewer findings and are available to Officer and Admin accounts."><Link to="/applications" className="btn btn-outline-primary mt-3">View your applications</Link></StatePanel>}
 </section>;
}
