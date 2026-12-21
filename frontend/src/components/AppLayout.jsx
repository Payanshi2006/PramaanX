import { Outlet } from 'react-router-dom';
import Navbar from './Navbar.jsx';
import Sidebar from './Sidebar.jsx';

export default function AppLayout() {
  return <>
    <a className="skip-link" href="#main-content">Skip to main content</a>
    <Navbar />
    <div className="app-layout"><Sidebar /><main id="main-content" tabIndex={-1} className="main-content"><Outlet /><footer className="app-footer">PramaanX / AICTE SmartVerify &middot; Frontend foundation &middot; M5</footer></main></div>
  </>;
}
