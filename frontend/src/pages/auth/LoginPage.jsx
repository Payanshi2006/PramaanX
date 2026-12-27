import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import useAuth from '../../hooks/useAuth.js';
import { validateLogin, getFormError } from '../../auth/formValidation.js';
import FormField from '../../components/auth/FormField.jsx';
import { getReturnPath } from '../../auth/returnPath.js';

export default function LoginPage() {
  const { signIn } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [values, setValues] = useState({ email: location.state?.email || '', password: '' });
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const [errors, setErrors] = useState({});

  const update = (event) => {
    const { name, value } = event.target;
    setValues((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined }));
    setMessage('');
  };
  async function submit(event) {
    event.preventDefault();
    if (pending) return;
    setMessage('');
    const nextErrors = validateLogin(values);
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      event.currentTarget.elements.namedItem(Object.keys(nextErrors)[0])?.focus();
      return;
    }
    setPending(true);
    try {
      await signIn(values);
      navigate(getReturnPath(location.state?.from), { replace: true });
    } catch (error) {
      const failure = getFormError(error, ['email', 'password']);
      setMessage(failure.message);
      setErrors(failure.fields);
    } finally { setPending(false); }
  }

  return <>
    <p className="eyebrow">WELCOME BACK</p><h2 className="h2 fw-bold">Sign in to PramaanX</h2>
    <p className="text-secondary mb-4">Use your institution or assigned staff account.</p>
    {location.state?.sessionExpired && <p className="alert alert-warning" role="status">Your session has expired. Sign in again to continue.</p>}
    {location.state?.registered && <div className="alert alert-success" role="status">Account created. Sign in to continue.</div>}
    {message && <div className="alert alert-danger" role="alert">{message}</div>}
    <form onSubmit={submit} noValidate aria-busy={pending}>
      <FormField name="email" label="Email address" type="email" autoComplete="username" required error={errors.email} value={values.email} onChange={update} disabled={pending} />
      <FormField name="password" label="Password" type="password" autoComplete="current-password" required error={errors.password} value={values.password} onChange={update} disabled={pending} />
      <button className="btn btn-primary w-100 mt-2" disabled={pending} type="submit">{pending ? 'Signing in...' : 'Sign in'}</button>
    </form>
    <p className="small text-secondary mt-4">New institution? <Link to="/register" state={{ from: location.state?.from }}>Create an account</Link></p>
  </>;
}
