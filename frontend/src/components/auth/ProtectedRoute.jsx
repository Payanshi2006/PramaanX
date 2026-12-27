import { Navigate, Outlet, useLocation } from 'react-router-dom';
import useAuth from '../../hooks/useAuth.js';
import SessionNotice from './SessionNotice.jsx';

export default function ProtectedRoute({ allowedRoles }) {
  const { status, isAuthenticated, user, sessionExpired } = useAuth();
  const location = useLocation();
  if (status === 'loading' || status === 'unavailable') return <SessionNotice />;
  if (!isAuthenticated) return <Navigate to="/login" replace state={{ from: location.pathname + location.search + location.hash, sessionExpired }} />;
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <main className="session-notice"><h1>Access denied</h1><p>Your account cannot open this page.</p></main>;
  }
  return <Outlet />;
}
