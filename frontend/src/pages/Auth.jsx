import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ArrowRight, Eye, EyeOff, KeyRound, ShieldCheck, UserPlus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { authApi } from '../api/services';
import { ErrorNote, Field } from '../components/ui';
import { Brand } from '../components/Layouts';

function AuthShell({ title, subtitle, children, side }) {
  return (
    <div className="auth-page">
      <div className="auth-side">
        <Brand />
        <div className="auth-side-copy">{side}</div>
        <p className="auth-side-foot">JWT sessions · BCrypt password hashing · Ed25519 signed certificates</p>
      </div>
      <div className="auth-main">
        <div className="auth-card">
          <h1>{title}</h1>
          <p className="muted">{subtitle}</p>
          {children}
        </div>
      </div>
    </div>
  );
}

function PasswordInput({ value, onChange, id, autoComplete }) {
  const [show, setShow] = useState(false);
  return (
    <div className="input-with-btn">
      <input
        id={id}
        type={show ? 'text' : 'password'}
        value={value}
        onChange={onChange}
        autoComplete={autoComplete}
        required
      />
      <button type="button" className="icon-btn" onClick={() => setShow((s) => !s)} aria-label="Show password">
        {show ? <EyeOff size={16} /> : <Eye size={16} />}
      </button>
    </div>
  );
}

export function Login() {
  const { login, isAuthenticated, sessionExpired, clearExpired } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  if (isAuthenticated) return <Navigate to={location.state?.from || '/app'} replace />;

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const user = await login(form.email.trim(), form.password);
      toast(`Welcome, ${user.institutionName}`, 'success');
      navigate(location.state?.from || '/app', { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      title="Sign in"
      subtitle="For institutions and CertiVerify administrators."
      side={
        <>
          <ShieldCheck size={34} />
          <h2>Issue credentials that cannot be quietly changed.</h2>
          <p>Institutions submit and track applications. Administrators review, approve and revoke.</p>
        </>
      }
    >
      {sessionExpired && (
        <div className="alert alert-warn">
          <KeyRound size={16} />
          <span>Your session expired. Please sign in again.</span>
          <button className="btn btn-ghost btn-sm" onClick={clearExpired}>
            OK
          </button>
        </div>
      )}
      <form onSubmit={submit} className="form-stack">
        <Field label="Email" htmlFor="email">
          <input
            id="email"
            type="email"
            value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })}
            autoComplete="email"
            required
            autoFocus
          />
        </Field>
        <Field label="Password" htmlFor="password">
          <PasswordInput
            id="password"
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
            autoComplete="current-password"
          />
        </Field>
        <ErrorNote error={error} />
        <button className="btn btn-primary btn-block" disabled={busy}>
          {busy ? 'Signing in…' : 'Sign in'} <ArrowRight size={16} />
        </button>
      </form>
      <p className="auth-switch">
        New institution? <Link to="/register">Create an account</Link>
      </p>
      <p className="auth-switch">
        Only checking a certificate? <Link to="/verify">Verify without login</Link>
      </p>
    </AuthShell>
  );
}

export function Register() {
  const { login, isAuthenticated } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [form, setForm] = useState({ institutionName: '', email: '', password: '', confirm: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [fieldErrors, setFieldErrors] = useState({});

  if (isAuthenticated) return <Navigate to="/app" replace />;

  const validate = () => {
    const fe = {};
    if (!form.institutionName.trim()) fe.institutionName = 'Institution name is required.';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) fe.email = 'Enter a valid email address.';
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(form.password))
      fe.password = 'Use 8-64 characters with at least one letter and one number.';
    if (form.password !== form.confirm) fe.confirm = 'Passwords do not match.';
    setFieldErrors(fe);
    return Object.keys(fe).length === 0;
  };

  const submit = async (e) => {
    e.preventDefault();
    if (!validate()) return;
    setBusy(true);
    setError(null);
    try {
      await authApi.register({
        institutionName: form.institutionName.trim(),
        email: form.email.trim(),
        password: form.password,
      });
      await login(form.email.trim(), form.password);
      toast('Account created. Welcome to CertiVerify!', 'success');
      navigate('/app', { replace: true });
    } catch (err) {
      setError(err);
      if (err.fieldErrors) setFieldErrors(err.fieldErrors);
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      title="Register your institution"
      subtitle="Create an institution account to request certificates."
      side={
        <>
          <UserPlus size={34} />
          <h2>One account for your whole credential office.</h2>
          <p>Submit applications, follow their review, and share signed certificates with your students.</p>
        </>
      }
    >
      <form onSubmit={submit} className="form-stack" noValidate>
        <Field label="Institution name" htmlFor="r-name" error={fieldErrors.institutionName}>
          <input
            id="r-name"
            value={form.institutionName}
            onChange={(e) => setForm({ ...form, institutionName: e.target.value })}
            autoComplete="organization"
            autoFocus
          />
        </Field>
        <Field label="Official email" htmlFor="r-email" error={fieldErrors.email}>
          <input
            id="r-email"
            type="email"
            value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })}
            autoComplete="email"
          />
        </Field>
        <Field label="Password" htmlFor="r-password" error={fieldErrors.password} hint="8-64 characters, letters and numbers">
          <PasswordInput
            id="r-password"
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
            autoComplete="new-password"
          />
        </Field>
        <Field label="Confirm password" htmlFor="r-confirm" error={fieldErrors.confirm}>
          <PasswordInput
            id="r-confirm"
            value={form.confirm}
            onChange={(e) => setForm({ ...form, confirm: e.target.value })}
            autoComplete="new-password"
          />
        </Field>
        <div className="role-pill">
          <ShieldCheck size={15} /> Account type: <strong>Institution</strong>
        </div>
        <ErrorNote error={error} />
        <button className="btn btn-primary btn-block" disabled={busy}>
          {busy ? 'Creating account…' : 'Create account'} <ArrowRight size={16} />
        </button>
      </form>
      <p className="auth-switch">
        Already registered? <Link to="/login">Sign in</Link>
      </p>
    </AuthShell>
  );
}
