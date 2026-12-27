import { useCallback, useState } from 'react';
import api from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useAuth from '../../hooks/useAuth.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../StatePanel.jsx';

const SOURCE_TYPES = ['QR', 'API', 'PORTAL', 'DIGITAL_SIGNATURE', 'MANUAL'];

export default function SourceRegistryPanel() {
  const { user } = useAuth();
  const isAdmin = user.role === 'ADMIN';
  const load = useCallback((signal) => api.sources({ signal }), []);
  const result = useResource(load);

  const [name, setName] = useState('');
  const [sourceType, setSourceType] = useState('QR');
  const [allowedDomain, setAllowedDomain] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  async function handleAdd(event) {
    event.preventDefault();
    if (!name.trim()) {
      setError('Source name is required.');
      return;
    }
    setSaving(true); setError('');
    try {
      await api.createSource({
        name: name.trim(),
        sourceType,
        allowedDomain: allowedDomain.trim() || null,
        active: true,
      });
      setName('');
      setAllowedDomain('');
      result.retry();
    } catch (err) {
      setError(getResourceError(err).message);
    } finally {
      setSaving(false);
    }
  }

  async function handleDeactivate(id) {
    setError('');
    try {
      await api.deactivateSource(id);
      result.retry();
    } catch (err) {
      setError(getResourceError(err).message);
    }
  }

  return (
    <section aria-labelledby="source-registry-title" className="mt-5">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h2 className="h4 mb-1" id="source-registry-title">Verification source registry</h2>
          <p className="text-secondary small mb-0">Only active allowlisted domains are accepted for QR URL verification.</p>
        </div>
        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={result.retry}>Refresh sources</button>
      </div>

      {error && <div role="alert" className="alert alert-danger py-2">{error}</div>}

      {isAdmin && (
        <form className="surface p-3 mb-3" onSubmit={handleAdd}>
          <div className="row g-2 align-items-end">
            <div className="col-md-4">
              <label htmlFor="source-name" className="form-label small mb-1">Source name</label>
              <input
                id="source-name"
                type="text"
                className="form-control form-control-sm"
                maxLength={150}
                required
                value={name}
                onChange={(event) => setName(event.target.value)}
                placeholder="e.g. AICTE Approval Portal"
                disabled={saving}
              />
            </div>
            <div className="col-md-3">
              <label htmlFor="source-type" className="form-label small mb-1">Method</label>
              <select
                id="source-type"
                className="form-select form-select-sm"
                value={sourceType}
                onChange={(event) => setSourceType(event.target.value)}
                disabled={saving}
              >
                {SOURCE_TYPES.map((type) => <option key={type} value={type}>{type.replaceAll('_', ' ')}</option>)}
              </select>
            </div>
            <div className="col-md-3">
              <label htmlFor="source-domain" className="form-label small mb-1">Allowed domain</label>
              <input
                id="source-domain"
                type="text"
                className="form-control form-control-sm"
                maxLength={255}
                value={allowedDomain}
                onChange={(event) => setAllowedDomain(event.target.value)}
                placeholder="verify.example.gov.in"
                disabled={saving}
              />
            </div>
            <div className="col-md-2 d-grid">
              <button type="submit" className="btn btn-sm btn-primary" disabled={saving}>
                {saving ? 'Adding...' : 'Add source'}
              </button>
            </div>
          </div>
        </form>
      )}

      {result.status === 'loading' ? <StatePanel title="Loading source registry" message="Getting authorised verification sources..." loading />
        : result.status === 'error' ? <StatePanel title="Source registry unavailable" message={getResourceError(result.error).message} error onRetry={result.retry} />
          : result.data.length === 0 ? <StatePanel title="No verification sources registered" message="Add an authorised domain before QR URLs can match an allowlisted source." />
            : (
              <div className="table-responsive surface p-3">
                <table className="table align-middle mb-0">
                  <thead>
                    <tr>
                      <th>Name</th>
                      <th>Method</th>
                      <th>Allowed domain</th>
                      <th>Status</th>
                      {isAdmin && <th />}
                    </tr>
                  </thead>
                  <tbody>
                    {result.data.map((source) => (
                      <tr key={source.id}>
                        <td className="fw-medium">{source.name}</td>
                        <td>{source.sourceType?.replaceAll('_', ' ')}</td>
                        <td><code>{source.allowedDomain || '—'}</code></td>
                        <td>
                          <span className={`badge text-bg-${source.active ? 'success' : 'secondary'}`}>
                            {source.active ? 'Active' : 'Inactive'}
                          </span>
                        </td>
                        {isAdmin && (
                          <td className="text-end">
                            {source.active && (
                              <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => handleDeactivate(source.id)}>
                                Deactivate
                              </button>
                            )}
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
    </section>
  );
}
