import { Navigate, Outlet, useLocation } from 'react-router-dom';
import useAuth from '../../hooks/useAuth.js';
import { getReturnPath } from '../../auth/returnPath.js';
import SessionNotice from './SessionNotice.jsx';

export default function PublicRoute() {
  const { status, isAuthenticated } = useAuth();
  const location = useLocation();
  if (status === 'loading' || status === 'unavailable') return <SessionNotice />;
  if (isAuthenticated) return <Navigate to={getReturnPath(location.state?.from)} replace />;
  return <Outlet />;
}
