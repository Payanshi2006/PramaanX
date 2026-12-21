import { NavLink } from 'react-router-dom';
import { navigation } from '../config/navigation.js';

export default function Sidebar() {
  return <aside className="sidebar">
    <p className="sidebar-heading">WORKSPACE</p>
    <nav aria-label="Workspace navigation" className="workspace-nav">
      {navigation.map(({ to, label, end }) => <NavLink key={to} to={to} end={end} className={({ isActive }) => `workspace-link${isActive ? ' active' : ''}`}>{label}</NavLink>)}
    </nav>
    <div className="sidebar-note"><strong>Built for trust.</strong><p>Document verification and compliance, in one workspace.</p></div>
  </aside>;
}
