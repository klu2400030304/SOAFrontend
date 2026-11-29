import { useState } from 'react';
import { KeyRound } from 'lucide-react';
import { authApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useAsync } from '../../utils/useAsync';
import { ErrorNote, Field, PageHeader, Spinner, StatusBadge } from '../../components/ui';
import { formatDate, initials } from '../../utils/format';

export default function Profile() {
  const { expiresAt } = useAuth();
  const toast = useToast();
  const { data: me, error, loading } = useAsync(() => authApi.me(), []);
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', confirm: '' });
  const [busy, setBusy] = useState(false);
  const [pwError, setPwError] = useState(null);

  const change = async (e) => {
    e.preventDefault();
    setPwError(null);
    if (pw.newPassword !== pw.confirm) {
      setPwError({ message: 'New passwords do not match.' });
      return;
    }
    setBusy(true);
    try {
      const res = await authApi.changePassword(pw.currentPassword, pw.newPassword);
      toast(res.message, 'success');
      setPw({ currentPassword: '', newPassword: '', confirm: '' });
    } catch (err) {
      setPwError(err.fieldErrors?.newPassword ? { message: err.fieldErrors.newPassword } : err);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <PageHeader eyebrow="Account" title="Profile & password" />
      <div className="grid-2">
        <div className="card">
          {loading && <Spinner />}
          <ErrorNote error={error} />
          {me && (
            <>
              <div className="profile-head">
                <span className="avatar xl">{initials(me.institutionName)}</span>
                <div>
                  <h2>{me.institutionName}</h2>
                  <p className="muted">{me.email}</p>
                </div>
              </div>
              <dl className="facts">
                <dt>Role</dt>
                <dd>{me.role === 'ADMIN' ? 'Administrator' : 'Institution'}</dd>
                <dt>Status</dt>
                <dd>
                  <StatusBadge status={me.status} />
                </dd>
                <dt>Member since</dt>
                <dd>{formatDate(me.createdAt)}</dd>
                <dt>Session ends</dt>
                <dd>{expiresAt ? formatDate(expiresAt.toISOString(), true) : '—'}</dd>
              </dl>
            </>
          )}
        </div>
        <form className="card form-stack" onSubmit={change}>
          <h3>
            <KeyRound size={18} /> Change password
          </h3>
          <Field label="Current password" htmlFor="p-old">
            <input id="p-old" type="password" required autoComplete="current-password" value={pw.currentPassword}
              onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} />
          </Field>
          <Field label="New password" htmlFor="p-new" hint="8-64 characters, letters and numbers">
            <input id="p-new" type="password" required autoComplete="new-password" value={pw.newPassword}
              onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} />
          </Field>
          <Field label="Confirm new password" htmlFor="p-confirm">
            <input id="p-confirm" type="password" required autoComplete="new-password" value={pw.confirm}
              onChange={(e) => setPw({ ...pw, confirm: e.target.value })} />
          </Field>
          <ErrorNote error={pwError} />
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Update password'}</button>
        </form>
      </div>
    </>
  );
}
