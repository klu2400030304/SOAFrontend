import { useState } from 'react';
import { RefreshCw, ShieldPlus, Users as UsersIcon } from 'lucide-react';
import { authApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useAsync } from '../../utils/useAsync';
import { EmptyState, ErrorNote, Field, PageHeader, Pager, Spinner, StatusBadge } from '../../components/ui';
import { formatDate, initials } from '../../utils/format';

export default function Users() {
  const { user: me } = useAuth();
  const toast = useToast();
  const [role, setRole] = useState('INSTITUTION');
  const [page, setPage] = useState(0);
  const { data, error, loading, reload } = useAsync(() => authApi.listUsers({ role, page }), [role, page]);
  const [busyId, setBusyId] = useState(null);
  const [rowError, setRowError] = useState(null);

  const [form, setForm] = useState({ institutionName: '', email: '', password: '' });
  const [creating, setCreating] = useState(false);
  const [formError, setFormError] = useState(null);

  const toggle = async (u) => {
    const next = u.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    setBusyId(u.id);
    setRowError(null);
    try {
      await authApi.setUserStatus(u.id, next);
      toast(`${u.institutionName} is now ${next.toLowerCase()}`, 'success');
      reload();
    } catch (e) {
      setRowError(e);
    } finally {
      setBusyId(null);
    }
  };

  const createAdmin = async (e) => {
    e.preventDefault();
    setCreating(true);
    setFormError(null);
    try {
      const created = await authApi.createAdmin({ ...form, institutionName: form.institutionName.trim(), email: form.email.trim() });
      toast(`Administrator ${created.email} created`, 'success');
      setForm({ institutionName: '', email: '', password: '' });
      if (role === 'ADMIN') reload();
    } catch (err) {
      setFormError(err);
    } finally {
      setCreating(false);
    }
  };

  return (
    <>
      <PageHeader
        eyebrow="Admin"
        title="Institutions & administrators"
        subtitle="Suspend or re-activate institution accounts, and add administrators."
        actions={
          <button className="btn btn-ghost" onClick={reload} aria-label="Refresh">
            <RefreshCw size={15} />
          </button>
        }
      />
      <div className="grid-2-1">
        <div>
          <div className="tabs">
            {['INSTITUTION', 'ADMIN'].map((r) => (
              <button key={r} className={role === r ? 'on' : ''} onClick={() => { setRole(r); setPage(0); }}>
                {r === 'INSTITUTION' ? 'Institutions' : 'Administrators'}
              </button>
            ))}
          </div>
          {loading && !data && <Spinner />}
          <ErrorNote error={error || rowError} onRetry={reload} />
          {data && data.content.length === 0 && <EmptyState icon={UsersIcon} title="No accounts yet" />}
          {data && data.content.length > 0 && (
            <div className="card no-pad">
              <div className="table-wrap">
                <table className="table">
                  <thead>
                    <tr>
                      <th>Account</th>
                      <th>Registered</th>
                      <th>Status</th>
                      <th />
                    </tr>
                  </thead>
                  <tbody>
                    {data.content.map((u) => (
                      <tr key={u.id}>
                        <td>
                          <span className="user-cell">
                            <span className="avatar">{initials(u.institutionName)}</span>
                            <span>
                              <strong>{u.institutionName}</strong>
                              <br />
                              <span className="muted small">{u.email}</span>
                            </span>
                          </span>
                        </td>
                        <td className="nowrap">{formatDate(u.createdAt)}</td>
                        <td>
                          <StatusBadge status={u.status} />
                        </td>
                        <td className="right">
                          {u.id !== me?.id && (
                            <button
                              className={`btn btn-sm ${u.status === 'ACTIVE' ? 'btn-ghost' : 'btn-accent'}`}
                              disabled={busyId === u.id}
                              onClick={() => toggle(u)}
                            >
                              {u.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <Pager data={data} onPage={setPage} />
            </div>
          )}
        </div>

        <form className="card form-stack" onSubmit={createAdmin}>
          <h3>
            <ShieldPlus size={18} /> Add administrator
          </h3>
          <p className="small muted">Only administrators can create other administrators. Public registration always creates institution accounts.</p>
          <Field label="Name" htmlFor="a-name">
            <input id="a-name" required value={form.institutionName} onChange={(e) => setForm({ ...form, institutionName: e.target.value })} />
          </Field>
          <Field label="Email" htmlFor="a-email">
            <input id="a-email" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </Field>
          <Field label="Temporary password" htmlFor="a-pass" hint="8-64 characters, letters and numbers">
            <input id="a-pass" type="password" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
          </Field>
          <ErrorNote error={formError} />
          <button className="btn btn-primary" disabled={creating}>
            {creating ? 'Creating…' : 'Create administrator'}
          </button>
        </form>
      </div>
    </>
  );
}
