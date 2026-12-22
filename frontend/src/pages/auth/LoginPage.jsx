import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import useAuth from '../../hooks/useAuth.js';
import FormField from '../../components/auth/FormField.jsx';
import { getReturnPath } from '../../auth/returnPath.js';

export default function LoginPage() {
  const { signIn } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [values, setValues] = useState({ email: location.state?.email || '', password: '' });
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');

  const update = (event) => setValues((current) => ({ ...current, [event.target.name]: event.target.value }));
  async function submit(event) {
    event.preventDefault();
    if (pending) return;
    setMessage('');
    setPending(true);
    try {
      await signIn(values);
      navigate(getReturnPath(location.state?.from), { replace: true });
    } catch {
      setMessage('Sign-in failed. Check your credentials and try again.');
    } finally { setPending(false); }
  }

  return <>
    <p className="eyebrow">WELCOME BACK</p><h2 className="h2 fw-bold">Sign in to PramaanX</h2>
    <p className="text-secondary mb-4">Use your institution or assigned staff account.</p>
    {location.state?.registered && <div className="alert alert-success" role="status">Account created. Sign in to continue.</div>}
    {message && <div className="alert alert-danger" role="alert">{message}</div>}
    <form onSubmit={submit} aria-busy={pending}>
      <FormField name="email" label="Email address" type="email" autoComplete="username" required value={values.email} onChange={update} disabled={pending} />
      <FormField name="password" label="Password" type="password" autoComplete="current-password" required value={values.password} onChange={update} disabled={pending} />
      <button className="btn btn-primary w-100 mt-2" disabled={pending} type="submit">{pending ? 'Signing in...' : 'Sign in'}</button>
    </form>
    <p className="small text-secondary mt-4">New institution? <Link to="/register" state={{ from: location.state?.from }}>Create an account</Link></p>
  </>;
}
