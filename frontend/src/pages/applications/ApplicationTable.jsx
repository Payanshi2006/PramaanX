import StatusBadge from '../../components/StatusBadge.jsx';
import { Link } from 'react-router-dom';
import { displayDate } from '../../utils/display.js';

export default function ApplicationTable({ applications, listSearch = '' }) {
  return <><p id="application-table-help" className="small text-secondary mb-2">On smaller screens, scroll the table horizontally to see every column.</p><div className="surface overflow-hidden"><div className="table-responsive application-table-region" role="region" aria-label="Applications table" aria-describedby="application-table-help" tabIndex={0}>
    <table className="table align-middle mb-0 application-table">
      <caption className="visually-hidden">Institutional applications and their current review status</caption>
      <thead><tr><th scope="col">Application</th><th scope="col">Institution</th><th scope="col">Academic year</th><th scope="col">Status</th><th scope="col">Created</th><th scope="col"><span className="visually-hidden">Open application</span></th></tr></thead>
      <tbody>{applications.map((application) => <tr key={application.id}>
        <td><Link to={`/applications/${application.id}`} state={{ listSearch }} className="application-title">{application.title}</Link><small className="d-block text-secondary">#{application.id}</small></td>
        <td>{application.institutionName || `Institution #${application.institutionId ?? '-'}`}</td><td>{application.academicYear || 'Not available'}</td>
        <td><StatusBadge status={application.status} /></td><td className="text-nowrap">{displayDate(application.createdAt)}</td>
        <td><Link to={`/applications/${application.id}`} state={{ listSearch }} aria-label={`Open application ${application.title}`}>Open <span aria-hidden="true">&rarr;</span></Link></td>
      </tr>)}</tbody>
    </table>
  </div></div></>;
}
