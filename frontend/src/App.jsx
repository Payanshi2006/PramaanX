import { lazy, Suspense } from 'react';
import { Route, Routes } from 'react-router-dom';
import AppLayout from './components/AppLayout.jsx';
import AuthLayout from './components/auth/AuthLayout.jsx';
import ProtectedRoute from './components/auth/ProtectedRoute.jsx';
import PublicRoute from './components/auth/PublicRoute.jsx';
import InstitutionPage from './pages/institution/InstitutionPage.jsx';
import ApplicationListPage from './pages/applications/ApplicationListPage.jsx';
import ApplicationDetailPage from './pages/applications/ApplicationDetailPage.jsx';
import Documents from './pages/documents/Documents.jsx';
import Verification from './pages/verification/Verification.jsx';
import Compliance from './pages/compliance/Compliance.jsx';
import Reports from './pages/reports/Reports.jsx';
import LoginPage from './pages/auth/LoginPage.jsx';
import RegisterPage from './pages/auth/RegisterPage.jsx';
import NotFound from './pages/NotFound.jsx';

const Dashboard = lazy(() => import('./pages/dashboard/Dashboard.jsx'));

export default function App() {
  return <Routes>
    <Route element={<PublicRoute />}>
      <Route element={<AuthLayout />}>
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
      </Route>
    </Route>
    <Route element={<ProtectedRoute />}>
      <Route element={<AppLayout />}>
        <Route index element={<Suspense fallback={<p role="status">Loading dashboard...</p>}><Dashboard /></Suspense>} />
        <Route path="institution" element={<InstitutionPage />} />
        <Route path="applications" element={<ApplicationListPage />} />
        <Route path="applications/:applicationId" element={<ApplicationDetailPage />} />
        <Route path="documents" element={<Documents />} />
        <Route path="verification" element={<Verification />} />
        <Route path="compliance" element={<Compliance />} />
        <Route path="reports" element={<Reports />} />
        <Route path="*" element={<NotFound />} />
      </Route>
    </Route>
  </Routes>;
}
