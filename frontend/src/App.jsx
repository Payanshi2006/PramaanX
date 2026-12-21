import { Route, Routes } from 'react-router-dom';
import AppLayout from './components/AppLayout.jsx';
import Dashboard from './pages/dashboard/Dashboard.jsx';
import Documents from './pages/documents/Documents.jsx';
import Verification from './pages/verification/Verification.jsx';
import Compliance from './pages/compliance/Compliance.jsx';
import Reports from './pages/reports/Reports.jsx';
import Login from './pages/auth/Login.jsx';
import NotFound from './pages/NotFound.jsx';

export default function App() {
  return <Routes><Route element={<AppLayout />}>
    <Route index element={<Dashboard />} />
    <Route path="documents" element={<Documents />} />
    <Route path="verification" element={<Verification />} />
    <Route path="compliance" element={<Compliance />} />
    <Route path="reports" element={<Reports />} />
    <Route path="login" element={<Login />} />
    <Route path="*" element={<NotFound />} />
  </Route></Routes>;
}
