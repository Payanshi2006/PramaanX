import { Link } from 'react-router-dom';

import useAuth from '../hooks/useAuth.js';

export default function Navbar() {
  const { user } = useAuth();
  return <header className="topbar">
    <Link to="/" className="brand" aria-label="PramaanX home"><span className="brand-mark" aria-hidden="true">P</span><span>Pramaan<span className="brand-accent">X</span><small>AICTE SMARTVERIFY</small></span></Link>
    <div className="d-flex align-items-center gap-3"><span className="preview-badge">Day 1 preview</span>{user ? <span className="small">{user.fullName}</span> : <Link className="btn btn-sm btn-outline-secondary" to="/login">Sign in</Link>}</div>
  </header>;
}
