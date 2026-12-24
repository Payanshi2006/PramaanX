import AnomalyList from './AnomalyList.jsx';
import useAuth from '../../hooks/useAuth.js';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useCallback } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import applicationApi from '../../api/applicationApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';
import { displayDate } from '../../utils/display.js';
import StatePanel from '../../components/StatePanel.jsx';

export default function ApplicationDetailPage() {
  const { applicationId } = useParams();
  const { user } = useAuth();
  const location = useLocation();
  const load = useCallback((signal) => applicationApi.get(applicationId, { signal }), [applicationId]);
  const result = useResource(load);
  const listSearch = typeof location.state?.listSearch === 'string' && location.state.listSearch.startsWith('?') ? location.state.listSearch : '';
  const back = <Link to={`/applications${listSearch}`} className="small">&larr; Back to applications</Link>;
  if (result.status === 'loading') return <>{back}<div className="mt-4"><StatePanel title="Loading application" message="Getting the application details..." loading /></div></>;
  if (result.status === 'error') return <>{back}<div className="mt-4"><StatePanel title={result.error.response?.status === 404 ? 'Application not found' : 'Application could not be loaded'} message={getResourceError(result.error).message} error onRetry={result.retry} /></div></>;
  const application = result.data;

  return <section aria-labelledby="page-title">
    {back}<p className="eyebrow mt-4">APPLICATION #{application.id}</p>
    <div className="d-flex flex-wrap align-items-center gap-3 mb-3"><h1 id="page-title" className="mb-0">{application.title}</h1><StatusBadge status={application.status} /></div>
    {location.state?.created && <div className="alert alert-success" role="status">Application draft created.</div>}
    <div className="surface p-4 mb-4"><h2 className="h5 mb-3">Application overview</h2>
      <dl className="row application-metadata mb-0">
        <div className="col-md-6"><dt>Institution</dt><dd>{application.institutionName || `Institution #${application.institutionId ?? '-'}`}</dd></div>
        <div className="col-md-6"><dt>Academic year</dt><dd>{application.academicYear || 'Not available'}</dd></div>
        <div className="col-md-6"><dt>Created</dt><dd>{displayDate(application.createdAt)}</dd></div>
        <div className="col-md-6"><dt>Last updated</dt><dd>{displayDate(application.updatedAt)}</dd></div>
        <div className="col-12"><dt>Description</dt><dd className="application-description">{application.description || 'No description provided.'}</dd></div>
      </dl>
    </div>
    {['ADMIN', 'OFFICER'].includes(user.role) && <AnomalyList key={application.id} id={application.id} />}
    <div className="row g-3">{[
      ['Documents', 'Document upload and preview will be connected here.'],
      ['Extracted fields', 'Extracted data and correction tools will be connected here.'],
      ['Verification and compliance', 'Verification history and review results will be connected here.'],
    ].map(([title, message]) => <div className="col-lg-4" key={title}><div className="surface p-4 h-100"><h2 className="h5">{title}</h2><span className="badge text-bg-light border mb-3">Integration pending</span><p className="text-secondary small mb-0">{message}</p></div></div>)}</div>
  </section>;
}
