import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, Circle, RotateCcw, ScrollText, ThumbsDown, ThumbsUp, XCircle } from 'lucide-react';
import { applicationsApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useAsync } from '../../utils/useAsync';
import { ErrorNote, Field, Mono, PageHeader, Spinner, StatusBadge } from '../../components/ui';
import { formatDate, formatLocalDate } from '../../utils/format';

export default function ApplicationDetail() {
  const { id } = useParams();
  const { isAdmin } = useAuth();
  const toast = useToast();
  const { data: app, error, loading, reload, setData } = useAsync(() => applicationsApi.get(id), [id]);
  const [remarks, setRemarks] = useState('');
  const [busy, setBusy] = useState(null);
  const [actionError, setActionError] = useState(null);

  const act = async (kind) => {
    setBusy(kind);
    setActionError(null);
    try {
      let updated;
      if (kind === 'approve') updated = await applicationsApi.approve(id, remarks.trim());
      if (kind === 'reject') updated = await applicationsApi.reject(id, remarks.trim());
      if (kind === 'retry') updated = await applicationsApi.retryIssuance(id);
      setData(updated);
      setRemarks('');
      toast(
        updated.status === 'CERTIFICATE_ISSUED'
          ? `Approved — certificate ${updated.certificateId} issued`
          : `Application ${updated.status.toLowerCase()}`,
        'success',
      );
    } catch (err) {
      setActionError(err);
      reload(); // show the real saved state (e.g. APPROVED with an issue error)
    } finally {
      setBusy(null);
    }
  };

  const steps = app
    ? [
        { label: 'Submitted', sub: formatDate(app.createdAt, true), done: true },
        {
          label: app.status === 'REJECTED' ? 'Rejected' : 'Approved by admin',
          sub: app.processedAt ? formatDate(app.processedAt, true) : 'Waiting for review',
          done: app.status !== 'PENDING',
          bad: app.status === 'REJECTED',
        },
        {
          label: 'Certificate issued & signed',
          sub: app.certificateId || (app.issueError ? 'Issuance failed — retry needed' : '—'),
          done: app.status === 'CERTIFICATE_ISSUED',
        },
      ]
    : [];

  return (
    <>
      <Link to="/app/applications" className="back-link">
        <ArrowLeft size={15} /> Applications
      </Link>
      <PageHeader
        eyebrow={`Application #${id}`}
        title={app?.recipientName || 'Application'}
        subtitle={app ? `${app.certificateTitle} · ${app.achievement}` : null}
        actions={app && <StatusBadge status={app.status} />}
      />
      {loading && !app && <Spinner />}
      <ErrorNote error={error} onRetry={reload} />

      {app && (
        <div className="grid-2-1">
          <div className="card">
            <h3>Application details</h3>
            <dl className="facts two-col">
              <dt>Institution</dt>
              <dd>{app.institutionName}</dd>
              <dt>Recipient</dt>
              <dd>{app.recipientName}</dd>
              <dt>Recipient email</dt>
              <dd>{app.recipientEmail || '—'}</dd>
              <dt>Student ID</dt>
              <dd>{app.recipientIdentifier || '—'}</dd>
              <dt>Certificate title</dt>
              <dd>{app.certificateTitle}</dd>
              <dt>Achievement</dt>
              <dd>{app.achievement}</dd>
              <dt>Achievement date</dt>
              <dd>{formatLocalDate(app.achievementDate)}</dd>
              <dt>Description</dt>
              <dd>{app.description || '—'}</dd>
              <dt>Submitted</dt>
              <dd>{formatDate(app.createdAt, true)}</dd>
              {app.certificateId && (
                <>
                  <dt>Certificate</dt>
                  <dd>
                    <Mono>{app.certificateId}</Mono>
                  </dd>
                </>
              )}
            </dl>

            {app.adminRemarks && (
              <div className={`alert ${app.status === 'REJECTED' ? 'alert-error' : 'alert-ok'}`}>
                <div>
                  <strong>Administrator remarks</strong>
                  <p>{app.adminRemarks}</p>
                </div>
              </div>
            )}
            {app.issueError && app.status === 'APPROVED' && (
              <div className="alert alert-warn">
                <div>
                  <strong>Approved, but the certificate is not issued yet</strong>
                  <p>{app.issueError}</p>
                </div>
              </div>
            )}

            {app.certificateId && (
              <div className="form-actions">
                <Link className="btn btn-primary" to={`/app/certificates/${app.certificateId}`}>
                  <ScrollText size={15} /> Open certificate
                </Link>
              </div>
            )}

            {isAdmin && app.status === 'PENDING' && (
              <div className="review-box">
                <h3>Admin review</h3>
                <Field label="Remarks" htmlFor="remarks" hint="Required when rejecting. Shown to the institution.">
                  <textarea id="remarks" rows={3} maxLength={500} value={remarks} onChange={(e) => setRemarks(e.target.value)} />
                </Field>
                <ErrorNote error={actionError} />
                <div className="form-actions">
                  <button className="btn btn-danger" disabled={!!busy || !remarks.trim()} onClick={() => act('reject')}
                    title={!remarks.trim() ? 'Write remarks to reject' : undefined}>
                    <ThumbsDown size={15} /> {busy === 'reject' ? 'Rejecting…' : 'Reject'}
                  </button>
                  <button className="btn btn-accent" disabled={!!busy} onClick={() => act('approve')}>
                    <ThumbsUp size={15} /> {busy === 'approve' ? 'Approving & issuing…' : 'Approve & issue certificate'}
                  </button>
                </div>
              </div>
            )}

            {isAdmin && app.status === 'APPROVED' && (
              <div className="review-box">
                <ErrorNote error={actionError} />
                <div className="form-actions">
                  <button className="btn btn-primary" disabled={!!busy} onClick={() => act('retry')}>
                    <RotateCcw size={15} /> {busy === 'retry' ? 'Issuing…' : 'Retry issuance'}
                  </button>
                </div>
              </div>
            )}
          </div>

          <div className="card">
            <h3>Progress</h3>
            <ol className="timeline">
              {steps.map((s) => (
                <li key={s.label} className={s.bad ? 'bad' : s.done ? 'done' : ''}>
                  {s.bad ? <XCircle size={18} /> : s.done ? <CheckCircle2 size={18} /> : <Circle size={18} />}
                  <div>
                    <strong>{s.label}</strong>
                    <span>{s.sub}</span>
                  </div>
                </li>
              ))}
            </ol>
          </div>
        </div>
      )}
    </>
  );
}
