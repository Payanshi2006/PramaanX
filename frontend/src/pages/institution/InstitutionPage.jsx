import { useCallback, useState } from 'react';
import institutionApi from '../../api/institutionApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../../components/StatePanel.jsx';
import InstitutionForm from './InstitutionForm.jsx';

const loadInstitutions = (signal) => institutionApi.list({ signal });

function InstitutionEditor({ id, onSaved }) {
  const load = useCallback((signal) => id ? institutionApi.get(id, { signal }) : Promise.resolve(null), [id]);
  const profile = useResource(load);
  if (profile.status === 'loading') return <StatePanel title="Loading profile" message="Getting the institution details..." loading />;
  if (profile.status === 'error') return <StatePanel title="Profile could not be loaded" message={getResourceError(profile.error).message} error onRetry={profile.retry} />;
  async function save(values) {
    const saved = id ? await institutionApi.update(id, values) : await institutionApi.create(values);
    onSaved(saved);
  }
  return <InstitutionForm institution={profile.data} onSave={save} />;
}

export default function InstitutionPage() {
  const institutions = useResource(loadInstitutions);
  const [selection, setSelection] = useState(null);
  const [notice, setNotice] = useState('');
  const records = institutions.data || [];
  const selected = selection === 'new' ? null : selection || (records[0] ? String(records[0].id) : null);

  function saved(record) {
    setNotice('Institution profile saved.');
    setSelection(String(record.id));
    institutions.retry();
  }

  return <section aria-labelledby="page-title">
    <p className="eyebrow">INSTITUTION</p><h1 id="page-title">Institution profile</h1>
    <p className="text-secondary mb-4">Keep institutional details ready for your applications.</p>
    {notice && <div className="alert alert-success" role="status">{notice}</div>}
    {institutions.status === 'loading' ? <StatePanel title="Loading institutions" message="Getting your available institution profiles..." loading />
      : institutions.status === 'error' ? <StatePanel title="Institutions could not be loaded" message={getResourceError(institutions.error).message} error onRetry={institutions.retry} />
        : <>
          {records.length > 0 && <div className="d-flex flex-wrap align-items-end gap-3 mb-4">
            <div className="profile-picker"><label className="form-label" htmlFor="institutionSelection">Choose institution</label><select className="form-select" id="institutionSelection" value={selected || 'new'} onChange={(event) => { setSelection(event.target.value); setNotice(''); }}>
              {records.map((record) => <option key={record.id} value={record.id}>{record.name}</option>)}<option value="new">Add a new institution</option>
            </select></div>
            <button type="button" className="btn btn-outline-secondary" onClick={() => { setSelection('new'); setNotice(''); }}>Add institution</button>
          </div>}
          {records.length === 0 && <p className="text-secondary">No institution profile yet. Add one below to prepare your first application.</p>}
          <InstitutionEditor key={selected || 'new'} id={selected} onSaved={saved} />
        </>}
  </section>;
}
