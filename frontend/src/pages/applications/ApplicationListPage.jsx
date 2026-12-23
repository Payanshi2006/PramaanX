import applicationApi from '../../api/applicationApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../../components/StatePanel.jsx';
import ApplicationTable from './ApplicationTable.jsx';

const loadApplications = (signal) => applicationApi.list({ signal });

export default function ApplicationListPage() {
  const applications = useResource(loadApplications);
  return <section aria-labelledby="page-title">
    <p className="eyebrow">APPLICATIONS</p><h1 id="page-title">Applications</h1>
    <p className="text-secondary mb-4">Track institutional submissions and review progress.</p>
    {applications.status === 'loading' ? <StatePanel title="Loading applications" message="Getting the latest application records..." loading />
      : applications.status === 'error' ? <StatePanel title="Applications could not be loaded" message={getResourceError(applications.error).message} error onRetry={applications.retry} />
        : applications.data.length === 0 ? <StatePanel title="No applications yet" message="Your institution's applications will appear here." />
          : <ApplicationTable applications={applications.data} />}
  </section>;
}
