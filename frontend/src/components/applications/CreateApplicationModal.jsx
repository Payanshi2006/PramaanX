import { focusFirstError } from '../../utils/formFocus.js';
import { validateApplication } from '../../utils/workspaceValidation.js';
import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import institutionApi from '../../api/institutionApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';
import FormField from '../auth/FormField.jsx';
import StatePanel from '../StatePanel.jsx';

const loadInstitutions = (signal) => institutionApi.list({ signal });

export default function CreateApplicationModal({ onClose, onCreate }) {
  const dialog = useRef(null);
  const institutions = useResource(loadInstitutions);
  const [values, setValues] = useState({ title: '', institutionId: '', academicYear: '', description: '' });
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState('');
  const [pending, setPending] = useState(false);

  useEffect(() => {
    const element = dialog.current;
    const previous = document.activeElement;
    element.showModal();
    return () => { element.close(); previous?.focus(); };
  }, []);

  function update(event) {
    const { name, value } = event.target;
    setValues((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined }));
    setMessage('');
  }

  function keepFocusInside(event) {
    if (event.key !== 'Tab') return;
    const focusable = [...event.currentTarget.querySelectorAll('button:not(:disabled), a[href], input:not(:disabled), select:not(:disabled), textarea:not(:disabled)')]
      .filter((element) => element.getClientRects().length > 0);
    const first = focusable[0];
    const last = focusable.at(-1);
    if (!first) {
      event.preventDefault();
    const form = event.currentTarget;
      event.currentTarget.focus();
    } else if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
    const form = event.currentTarget;
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
    const form = event.currentTarget;
      first.focus();
    }
  }

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    if (pending || !onCreate) return;
    setMessage('');
    const nextErrors = validateApplication(values, institutions.data || []);
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      event.currentTarget.elements.namedItem(Object.keys(nextErrors)[0])?.focus();
      return;
    }
    setPending(true);
    try { await onCreate(values); }
    catch (error) {
      const failure = getResourceError(error, ['title', 'institutionId', 'academicYear', 'description']);
      setMessage(failure.message);
      setErrors(failure.fields);
      requestAnimationFrame(() => focusFirstError(form, failure.fields));
    } finally { setPending(false); }
  }

  return <dialog ref={dialog} tabIndex={-1} onKeyDown={keepFocusInside} className="application-dialog" aria-labelledby="create-application-title" aria-describedby="create-application-help" onCancel={(event) => { event.preventDefault(); if (!pending) onClose(); }}>
    <div className="d-flex justify-content-between align-items-start gap-3 mb-2"><h2 id="create-application-title" className="h4 mb-0">Create application</h2><button type="button" className="btn-close" aria-label="Close create application" disabled={pending} onClick={onClose} /></div>
    <p className="text-secondary small mb-4" id="create-application-help">Prepare a draft for an institution. You can add documents in the next step.</p>
    {institutions.status === 'loading' ? <StatePanel title="Loading institutions" message="Getting available institutions..." loading />
      : institutions.status === 'error' ? <StatePanel title="Institutions could not be loaded" message={getResourceError(institutions.error).message} error onRetry={institutions.retry} />
        : institutions.data.length === 0 ? <StatePanel title="Add an institution first" message="An institution profile is required before creating an application."><Link className="btn btn-primary mt-3" to="/institution" onClick={onClose}>Add institution profile</Link></StatePanel>
          : <form noValidate onSubmit={submit} aria-busy={pending}>
            {message && <div className="alert alert-danger" role="alert">{message}</div>}
            <FormField name="title" label="Application title" maxLength={160} required value={values.title} onChange={update} error={errors.title} disabled={pending} />
            <div className="mb-3"><label className="form-label fw-semibold" htmlFor="institutionId">Institution</label><select className={`form-select${errors.institutionId ? ' is-invalid' : ''}`} name="institutionId" id="institutionId" required value={values.institutionId} onChange={update} disabled={pending} aria-invalid={errors.institutionId ? 'true' : undefined} aria-describedby={errors.institutionId ? 'institutionId-error' : undefined}>
              <option value="">Choose an institution</option>{institutions.data.map((institution) => <option value={institution.id} key={institution.id}>{institution.name}</option>)}
            </select>{errors.institutionId && <div id="institutionId-error" className="invalid-feedback">{errors.institutionId}</div>}</div>
            <FormField name="academicYear" label="Academic year" placeholder="2026-2027" required value={values.academicYear} onChange={update} error={errors.academicYear} hint="Use consecutive years, for example 2026-2027." disabled={pending} />
            <div className="mb-4"><label className="form-label fw-semibold" htmlFor="description">Description <span className="text-secondary fw-normal">(optional)</span></label><textarea className={`form-control${errors.description ? ' is-invalid' : ''}`} id="description" name="description" rows={3} maxLength={1000} value={values.description} onChange={update} disabled={pending} aria-invalid={errors.description ? 'true' : undefined} aria-describedby={errors.description ? 'description-error' : undefined} />{errors.description && <div id="description-error" className="invalid-feedback">{errors.description}</div>}</div>
            <div className="d-flex justify-content-end gap-2"><button type="button" className="btn btn-outline-secondary" disabled={pending} onClick={onClose}>Cancel</button><button type="submit" className="btn btn-primary" disabled={pending || !onCreate}>{pending ? 'Creating...' : 'Create draft'}</button></div>
          </form>}
  </dialog>;
}
