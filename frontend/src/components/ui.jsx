import { useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, Check, Copy, Inbox, Loader2, RefreshCw } from 'lucide-react';

export function PageHeader({ eyebrow, title, subtitle, actions }) {
  return (
    <header className="page-header">
      <div>
        {eyebrow && <p className="eyebrow">{eyebrow}</p>}
        <h1>{title}</h1>
        {subtitle && <p className="page-subtitle">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </header>
  );
}

export function Spinner({ label = 'Loading…' }) {
  return (
    <div className="spinner-row">
      <Loader2 className="spin" size={20} />
      <span>{label}</span>
    </div>
  );
}

export function EmptyState({ icon: Icon = Inbox, title, text, action }) {
  return (
    <div className="empty-state">
      <div className="empty-icon">
        <Icon size={26} />
      </div>
      <h3>{title}</h3>
      {text && <p>{text}</p>}
      {action}
    </div>
  );
}

export function ErrorNote({ error, onRetry }) {
  if (!error) return null;
  return (
    <div className="alert alert-error" role="alert">
      <AlertTriangle size={18} />
      <div>
        <strong>{error.message}</strong>
        {error.status === 0 && (
          <p>Start the backend with scripts\start-all.bat (or check the service windows for errors).</p>
        )}
      </div>
      {onRetry && (
        <button className="btn btn-ghost btn-sm" onClick={onRetry}>
          <RefreshCw size={14} /> Retry
        </button>
      )}
    </div>
  );
}

export function CopyButton({ value, label, className = '' }) {
  const [done, setDone] = useState(false);
  const copy = async () => {
    try {
      await navigator.clipboard.writeText(value);
    } catch {
      const ta = document.createElement('textarea');
      ta.value = value;
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      ta.remove();
    }
    setDone(true);
    setTimeout(() => setDone(false), 1500);
  };
  return (
    <button type="button" className={`btn btn-ghost btn-sm ${className}`} onClick={copy} title="Copy">
      {done ? <Check size={14} /> : <Copy size={14} />}
      {label && <span>{done ? 'Copied' : label}</span>}
    </button>
  );
}

const BADGE_TONES = {
  PENDING: 'warn',
  APPROVED: 'info',
  REJECTED: 'bad',
  CERTIFICATE_ISSUED: 'ok',
  ACTIVE: 'ok',
  REVOKED: 'bad',
  VALID: 'ok',
  INVALID: 'bad',
  SUSPENDED: 'bad',
  UP: 'ok',
  DOWN: 'bad',
};

export function StatusBadge({ status }) {
  const s = String(status || 'UNKNOWN').toUpperCase();
  return <span className={`badge badge-${BADGE_TONES[s] || 'neutral'}`}>{s.replace(/_/g, ' ')}</span>;
}

export function StatCard({ icon: Icon, label, value, hint, tone = 'ink' }) {
  return (
    <div className={`stat-card tone-${tone}`}>
      <div className="stat-icon">{Icon && <Icon size={20} />}</div>
      <div>
        <p className="stat-label">{label}</p>
        <p className="stat-value">{value}</p>
        {hint && <p className="stat-hint">{hint}</p>}
      </div>
    </div>
  );
}

export function Field({ label, hint, error, children, htmlFor }) {
  return (
    <div className={`field ${error ? 'has-error' : ''}`}>
      {label && <label htmlFor={htmlFor}>{label}</label>}
      {children}
      {error ? <p className="field-error">{error}</p> : hint ? <p className="field-hint">{hint}</p> : null}
    </div>
  );
}

export function Mono({ children, className = '' }) {
  return <code className={`mono ${className}`}>{children}</code>;
}

export function CertIdLink({ id, to }) {
  if (!id || id === 'null') return <span className="muted">—</span>;
  return (
    <Link className="cert-id-link" to={to || `/app/certificates/${id}`}>
      {id}
    </Link>
  );
}

/** Simple vertical bar chart drawn with divs (no chart library). */
export function BarChart({ data, emptyText = 'No data yet' }) {
  const max = Math.max(1, ...data.map((d) => d.value));
  if (!data.length || data.every((d) => d.value === 0)) {
    return <p className="muted small">{emptyText}</p>;
  }
  return (
    <div className="bar-chart">
      {data.map((d) => (
        <div className="bar-col" key={d.label} title={`${d.label}: ${d.value}`}>
          <span className="bar-value">{d.value}</span>
          <div className="bar-track">
            <div className="bar-fill" style={{ height: `${(d.value / max) * 100}%` }} />
          </div>
          <span className="bar-label">{d.label}</span>
        </div>
      ))}
    </div>
  );
}

/** Horizontal ranked bars. */
export function RankList({ data, emptyText = 'No data yet' }) {
  const max = Math.max(1, ...data.map((d) => d.value));
  if (!data.length) return <p className="muted small">{emptyText}</p>;
  return (
    <ul className="rank-list">
      {data.map((d) => (
        <li key={d.label}>
          <div className="rank-head">
            <span>{d.label}</span>
            <strong>{d.value}</strong>
          </div>
          <div className="rank-track">
            <div className="rank-fill" style={{ width: `${(d.value / max) * 100}%` }} />
          </div>
        </li>
      ))}
    </ul>
  );
}

/** Previous / next buttons for paginated lists ({ page, totalPages, totalElements }). */
export function Pager({ data, onPage }) {
  if (!data || data.totalPages <= 1) return null;
  return (
    <div className="pager">
      <button className="btn btn-ghost btn-sm" disabled={data.page <= 0} onClick={() => onPage(data.page - 1)}>
        ← Previous
      </button>
      <span className="muted small">
        Page {data.page + 1} of {data.totalPages} · {data.totalElements} total
      </span>
      <button
        className="btn btn-ghost btn-sm"
        disabled={data.page + 1 >= data.totalPages}
        onClick={() => onPage(data.page + 1)}
      >
        Next →
      </button>
    </div>
  );
}
