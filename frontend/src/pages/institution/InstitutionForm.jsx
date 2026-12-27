import { focusFirstError } from '../../utils/formFocus.js';
import { validateInstitution } from '../../utils/workspaceValidation.js';
import { useState } from 'react';
import { getResourceError } from '../../api/resourceData.js';
import FormField from '../../components/auth/FormField.jsx';

const fields = [
  ['name', 'Institution name', 180], ['aicteCode', 'AICTE code', 50],
  ['state', 'State / Union territory', 80], ['city', 'City', 80], ['email', 'Institution email', 180],
];

export default function InstitutionForm({ institution, onSave }) {
  const initial = Object.fromEntries(fields.map(([name]) => [name, institution?.[name] || '']));
  const [values, setValues] = useState(initial);
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState('');
  const [pending, setPending] = useState(false);

  function update(event) {
    const { name, value } = event.target;
    setValues((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined }));
    setMessage('');
  }

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    if (pending || !onSave) return;
    setMessage('');
    const nextErrors = validateInstitution(values);
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      event.currentTarget.elements.namedItem(Object.keys(nextErrors)[0])?.focus();
      return;
    }
    setPending(true);
    try { await onSave(values); }
    catch (error) {
      const failure = getResourceError(error, fields.map(([name]) => name));
      setMessage(failure.message);
      setErrors(failure.fields);
      requestAnimationFrame(() => focusFirstError(form, failure.fields));
    }
    finally { setPending(false); }
  }

  return <form className="surface p-4" noValidate onSubmit={submit} aria-busy={pending}>
    <h2 className="h5 mb-3">{institution ? 'Edit institution profile' : 'Add institution profile'}</h2>
    {message && <div className="alert alert-danger" role="alert">{message}</div>}
    <div className="row g-3">{fields.map(([name, label, maxLength]) => <div key={name} className={name === 'name' ? 'col-12' : 'col-md-6'}>
      <FormField name={name} label={label} type={name === 'email' ? 'email' : 'text'} maxLength={maxLength} required value={values[name]} onChange={update} error={errors[name]} disabled={pending} />
    </div>)}</div>
    <div className="d-flex flex-wrap gap-2 mt-2">
      <button className="btn btn-primary" type="submit" disabled={pending || !onSave}>{pending ? 'Saving...' : 'Save institution'}</button>
      <button className="btn btn-outline-secondary" type="button" disabled={pending} onClick={() => { setValues(initial); setErrors({}); setMessage(''); }}>Reset changes</button>
    </div>
  </form>;
}
