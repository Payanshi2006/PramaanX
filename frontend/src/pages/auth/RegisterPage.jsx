import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import RoleSelector from '../../components/auth/RoleSelector.jsx';
import authApi from '../../api/authApi.js';
import FormField from '../../components/auth/FormField.jsx';
import { validateRegistration, getFormError } from '../../auth/formValidation.js';

export default function RegisterPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const [values, setValues] = useState({ fullName: '', email: '', password: '', confirmPassword: '', role: 'INSTITUTION' });
  const [errors, setErrors] = useState({});
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');

  function update(event) {
    const { name, value } = event.target;
    setValues((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined }));
    setMessage('');
  }

  async function submit(event) {
    event.preventDefault();
    if (pending) return;
    setMessage('');
    const nextErrors = validateRegistration(values);
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      event.currentTarget.elements.namedItem(Object.keys(nextErrors)[0])?.focus();
      return;
    }
    setPending(true);
    try {
      await authApi.register(values);
      navigate('/login', { replace: true, state: { registered: true, email: values.email.trim().toLowerCase(), from: location.state?.from } });
    } catch (error) {
      const failure = getFormError(error, ['fullName', 'email', 'password', 'role']);
      setMessage(failure.message);
      setErrors(failure.fields);
    } finally { setPending(false); }
  }

  return <>
    <p className="eyebrow">GET STARTED</p><h2 className="h2 fw-bold">Create your institution account</h2>
    <p className="text-secondary mb-4">Register your account to start preparing institutional records.</p>
    {message && <div className="alert alert-danger" role="alert">{message}</div>}
    <form noValidate onSubmit={submit} aria-busy={pending}>
      <FormField name="fullName" label="Full name" autoComplete="name" maxLength={120} required value={values.fullName} onChange={update} error={errors.fullName} disabled={pending} />
      <FormField name="email" label="Email address" type="email" autoComplete="username" maxLength={180} required value={values.email} onChange={update} error={errors.email} disabled={pending} />
      <FormField name="password" label="Password" type="password" autoComplete="new-password" required value={values.password} onChange={update} error={errors.password} hint="Use 8-100 characters. Your password is never stored by this frontend." disabled={pending} />
      <FormField name="confirmPassword" label="Confirm password" type="password" autoComplete="new-password" required value={values.confirmPassword} onChange={update} error={errors.confirmPassword} disabled={pending} />
      <RoleSelector value={values.role} onChange={update} error={errors.role} disabled={pending} />
      <button type="submit" disabled={pending} className="btn btn-primary w-100 mt-2">{pending ? 'Creating account...' : 'Create account'}</button>
    </form>
    <p className="small text-secondary mt-4">Already registered? <Link to="/login" state={{ from: location.state?.from }}>Sign in</Link></p>
  </>;
}
