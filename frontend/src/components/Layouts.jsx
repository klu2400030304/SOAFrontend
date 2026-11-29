import { useEffect, useState } from 'react';
import { Link, NavLink, Navigate, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  BadgeCheck,
  Building2,
  ClipboardCheck,
  ClipboardList,
  FilePlus2,
  LayoutDashboard,
  LogOut,
  Menu,
  ScrollText,
  ScanSearch,
  ShieldCheck,
  UserCog,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { initials } from '../utils/format';
import { Seal } from './CertificateDocument';
import { Forbidden } from '../pages/NotFound';

export function Brand({ to = '/' }) {
  return (
    <Link to={to} className="brand">
      <Seal small />
      <span>
        <strong>CertiVerify</strong>
        <em>Global</em>
      </span>
    </Link>
  );
}

/* ------------------------------ Public website ------------------------------ */
export function PublicLayout() {
  const { isAuthenticated } = useAuth();
  const [open, setOpen] = useState(false);
  const location = useLocation();
  useEffect(() => setOpen(false), [location.pathname]);

  return (
    <div className="public-shell">
      <header className="public-nav">
        <Brand />
        <nav className={`public-links ${open ? 'open' : ''}`}>
          <NavLink to="/" end>
            Home
          </NavLink>
          <NavLink to="/verify">Verify a certificate</NavLink>
          <NavLink to="/about">About</NavLink>
          {isAuthenticated ? (
            <Link className="btn btn-primary btn-sm" to="/app">
              Open dashboard
            </Link>
          ) : (
            <>
              <NavLink to="/login">Sign in</NavLink>
              <Link className="btn btn-primary btn-sm" to="/register">
                Register institution
              </Link>
            </>
          )}
        </nav>
        <button className="icon-btn nav-toggle" onClick={() => setOpen((o) => !o)} aria-label="Menu">
          {open ? <X size={20} /> : <Menu size={20} />}
        </button>
      </header>
      <main>
        <Outlet />
      </main>
      <footer className="public-footer">
        <div>
          <Brand />
          <p>Digitally signed credentials. Public verification in seconds.</p>
        </div>
        <div className="footer-cols">
          <div>
            <h4>Platform</h4>
            <Link to="/verify">Verify a certificate</Link>
            <Link to="/about">How it works</Link>
            <Link to="/register">Register institution</Link>
            <Link to="/login">Sign in</Link>
          </div>
          <div>
            <h4>Security</h4>
            <span>Ed25519 digital signatures</span>
            <span>JWT authentication</span>
            <span>Admin-approved issuance</span>
            <span>Instant revocation</span>
          </div>
        </div>
        <p className="footer-note">© CertiVerify Global · PS028 Verifiable Digital Credentials &amp; Certificate Issuance Engine</p>
      </footer>
    </div>
  );
}

/* ------------------------------ Dashboard (logged in) ------------------------------ */
const INSTITUTION_NAV = [
  { to: '/app', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/app/applications/new', label: 'New application', icon: FilePlus2 },
  { to: '/app/applications', label: 'My applications', icon: ClipboardList, end: true },
  { to: '/app/certificates', label: 'My certificates', icon: ScrollText },
];

const ADMIN_NAV = [
  { to: '/app', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/app/applications', label: 'Review applications', icon: ClipboardCheck },
  { to: '/app/certificates', label: 'Certificates', icon: ScrollText },
  { to: '/app/verification-log', label: 'Verification log', icon: ScanSearch },
  { to: '/app/users', label: 'Institutions & admins', icon: Building2 },
];

export function ConsoleLayout() {
  const { user, isAdmin, logout, expiresAt } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [open, setOpen] = useState(false);
  useEffect(() => setOpen(false), [location.pathname]);

  const nav = isAdmin ? ADMIN_NAV : INSTITUTION_NAV;
  const minutesLeft = expiresAt ? Math.max(0, Math.round((expiresAt - Date.now()) / 60000)) : null;

  return (
    <div className={`console-shell ${open ? 'nav-open' : ''}`}>
      <aside className="sidebar">
        <div className="sidebar-top">
          <Brand to="/app" />
          <button className="icon-btn sidebar-close" onClick={() => setOpen(false)} aria-label="Close menu">
            <X size={18} />
          </button>
        </div>
        <p className="sidebar-role">{isAdmin ? 'Administrator' : 'Institution'}</p>
        <nav className="sidebar-nav">
          {nav.map(({ to, label, icon: Icon, end }) => (
            <NavLink key={to} to={to} end={end} className="nav-item">
              <Icon size={17} />
              <span>{label}</span>
            </NavLink>
          ))}
          <NavLink to="/app/profile" className="nav-item">
            <UserCog size={17} />
            <span>Profile & password</span>
          </NavLink>
        </nav>
        <Link to="/verify" className="sidebar-public" target="_blank" rel="noreferrer">
          <ShieldCheck size={16} />
          <span>Public verification page</span>
        </Link>
      </aside>

      <div className="console-main">
        <header className="topbar">
          <button className="icon-btn nav-toggle-console" onClick={() => setOpen(true)} aria-label="Open menu">
            <Menu size={20} />
          </button>
          <div className="topbar-session">
            <BadgeCheck size={16} />
            <span>Signed in{minutesLeft !== null ? ` · session ends in ${minutesLeft} min` : ''}</span>
          </div>
          <div className="topbar-user">
            <Link to="/app/profile" className="user-chip">
              <span className="avatar">{initials(user?.institutionName)}</span>
              <span className="user-meta">
                <strong>{user?.institutionName}</strong>
                <small>{user?.email}</small>
              </span>
            </Link>
            <button
              className="icon-btn"
              title="Sign out"
              aria-label="Sign out"
              onClick={() => {
                logout();
                navigate('/login');
              }}
            >
              <LogOut size={18} />
            </button>
          </div>
        </header>
        <main className="console-content">
          <Outlet />
        </main>
      </div>
      <div className="scrim" onClick={() => setOpen(false)} />
    </div>
  );
}

/** Must be logged in. */
export function ProtectedRoute({ children }) {
  const { isAuthenticated } = useAuth();
  const location = useLocation();
  if (!isAuthenticated) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return children;
}

/** Must have one of the roles, otherwise a 403 message. (The backend checks this again.) */
export function RoleRoute({ roles, children }) {
  const { role } = useAuth();
  if (!roles.includes(role)) return <Forbidden />;
  return children;
}
