import NotificationBell from './NotificationBell.jsx';
import { Link, useNavigate } from 'react-router-dom';
import useAuth from '../hooks/useAuth.js';

export default function Navbar() {
  const { user, signOut } = useAuth();
  const navigate = useNavigate();

  function logout() {
    signOut();
    navigate('/login', { replace: true });
  }

  return <header className="topbar">
    <Link to="/" className="brand" aria-label="PramaanX home"><span className="brand-mark" aria-hidden="true">P</span><span>Pramaan<span className="brand-accent">X</span><small>AICTE SMARTVERIFY</small></span></Link>
    <div className="d-flex flex-wrap align-items-center gap-3">
      {user && <><NotificationBell /><div className="account-summary"><span className="account-name">{user.fullName}</span><span className="account-role">{user.role}</span></div><button className="btn btn-sm btn-outline-secondary" onClick={logout}>Sign out</button></>}
    </div>
  </header>;
}
