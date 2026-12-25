import { useState } from 'react';
import CreateApplicationModal from '../../components/applications/CreateApplicationModal.jsx';
import { useNavigate, useSearchParams } from 'react-router-dom';
import StatusFilter from '../../components/applications/StatusFilter.jsx';
import applicationApi from '../../api/applicationApi.js';
import { getResourceError } from '../../api/resourceData.js';
import { filterApplications, listOptions, pageApplications } from '../../utils/applicationFilters.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../../components/StatePanel.jsx';
import ApplicationTable from './ApplicationTable.jsx';

const loadApplications = (signal) => applicationApi.list({ signal });

export default function ApplicationListPage() {
  const applications = useResource(loadApplications);
  const [creating, setCreating] = useState(false);
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const options = listOptions(params);
  const records = applications.data || [];
  const filtered = filterApplications(records, options);
  const page = pageApplications(filtered, options.page);

  function change(key, value) {
    setParams((current) => {
      const next = new URLSearchParams(current);
      if (value) next.set(key, value); else next.delete(key);
      if (key !== 'page') next.delete('page');
      return next;
    }, { replace: true });
  }

  function clear() {
    setParams((current) => {
      const next = new URLSearchParams(current);
      ['q', 'status', 'page'].forEach((key) => next.delete(key));
      return next;
    }, { replace: true });
  }

  return <section aria-labelledby="page-title">
    <p className="eyebrow">APPLICATIONS</p>
    <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-4"><div><h1 id="page-title">Applications</h1><p className="text-secondary mb-0">Track institutional submissions and review progress.</p></div><button type="button" className="btn btn-primary" onClick={() => setCreating(true)}>Create application</button></div>
    <div className="surface p-3 mb-4 application-filters">
      <div className="application-search"><label className="form-label small fw-semibold" htmlFor="applicationSearch">Search applications</label><input className="form-control" id="applicationSearch" type="search" value={options.query} placeholder="Title, institution, year or ID" onChange={(event) => change('q', event.target.value)} /></div>
      <StatusFilter value={options.status} onChange={(value) => change('status', value)} />
      {(options.query || options.status) && <button type="button" className="btn btn-outline-secondary" onClick={clear}>Clear filters</button>}
    </div>
    {applications.status === 'loading' ? <StatePanel title="Loading applications" message="Getting the latest application records..." loading />
      : applications.status === 'error' ? <StatePanel title="Applications could not be loaded" message={getResourceError(applications.error).message} error onRetry={applications.retry} />
        : records.length === 0 ? <StatePanel title="No applications yet" message="Your institution's applications will appear here." />
          : <>
            <p className="small text-secondary" role="status">{filtered.length} of {records.length} applications match</p>
            {filtered.length === 0 ? <StatePanel title="No matching applications" message="Try a different search or status, or clear your filters."><button type="button" className="btn btn-outline-secondary mt-3" onClick={clear}>Show all applications</button></StatePanel>
              : <><ApplicationTable applications={page.items} listSearch={`?${params.toString()}`} />
                {page.pages > 1 && <nav aria-label="Application pages" className="d-flex justify-content-between align-items-center mt-3"><button type="button" className="btn btn-outline-secondary" disabled={page.current === 1} onClick={() => change('page', String(page.current - 1))}>Previous</button><span className="small">Page {page.current} of {page.pages}</span><button type="button" className="btn btn-outline-secondary" disabled={page.current === page.pages} onClick={() => change('page', String(page.current + 1))}>Next</button></nav>}
              </>}
          </>}
    {creating && <CreateApplicationModal onClose={() => setCreating(false)} onCreate={async (values) => {
      const saved = await applicationApi.create(values);
      navigate(`/applications/${saved.id}`, { state: { listSearch: `?${params.toString()}`, created: true } });
    }} />}
  </section>;
}
