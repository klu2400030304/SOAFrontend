import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Ban, ExternalLink, Printer, ShieldCheck } from 'lucide-react';
import { certificatesApi, verificationApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useAsync } from '../../utils/useAsync';
import CertificateDocument from '../../components/CertificateDocument';
import { CopyButton, ErrorNote, Field, Mono, PageHeader, Spinner, StatusBadge } from '../../components/ui';
import { formatDate, formatLocalDate } from '../../utils/format';

export default function CertificateView() {
  const { certificateId } = useParams();
  const { isAdmin } = useAuth();
  const toast = useToast();
  const { data: cert, error, loading, reload, setData } = useAsync(() => certificatesApi.get(certificateId), [certificateId]);
  const [qr, setQr] = useState(null);
  const [check, setCheck] = useState({ busy: false, result: null, error: null });
  const [reason, setReason] = useState('');
  const [revoking, setRevoking] = useState(false);
  const [revokeError, setRevokeError] = useState(null);

  // QR code PNG comes from the Certificate Service.
  useEffect(() => {
    if (!cert) return undefined;
    let url;
    certificatesApi
      .qrImageUrl(cert.certificateId)
      .then((u) => {
        url = u;
        setQr(u);
      })
      .catch(() => setQr(null));
    return () => url && URL.revokeObjectURL(url);
  }, [cert?.certificateId]); // eslint-disable-line react-hooks/exhaustive-deps

  const runCheck = async () => {
    setCheck({ busy: true, result: null, error: null });
    try {
      setCheck({ busy: false, result: await verificationApi.verify(certificateId), error: null });
    } catch (e) {
      setCheck({ busy: false, result: null, error: e });
    }
  };

  const revoke = async () => {
    if (!window.confirm('Revoke this certificate? Public verification will show REVOKED. This cannot be undone.')) return;
    setRevoking(true);
    setRevokeError(null);
    try {
      setData(await certificatesApi.revoke(certificateId, reason.trim()));
      setReason('');
      setCheck({ busy: false, result: null, error: null });
      toast('Certificate revoked', 'success');
    } catch (e) {
      setRevokeError(e);
    } finally {
      setRevoking(false);
    }
  };

  return (
    <>
      <Link to="/app/certificates" className="back-link no-print">
        <ArrowLeft size={15} /> Certificates
      </Link>
      <PageHeader
        eyebrow="Certificate"
        title={certificateId}
        subtitle={cert ? `${cert.recipientName} · ${cert.certificateTitle}` : null}
        actions={
          cert && (
            <>
              <StatusBadge status={cert.status} />
              <CopyButton value={cert.verificationUrl} label="Copy verification link" />
              <a className="btn btn-ghost btn-sm" href={cert.verificationUrl} target="_blank" rel="noreferrer">
                <ExternalLink size={14} /> Public page
              </a>
              <button className="btn btn-primary btn-sm" onClick={() => window.print()}>
                <Printer size={14} /> Download / print PDF
              </button>
            </>
          )
        }
      />
      {loading && !cert && <Spinner />}
      <ErrorNote error={error} onRetry={reload} />

      {cert && (
        <div className="verify-grid">
          <div className="print-area">
            <CertificateDocument cert={cert} qrSrc={qr} revoked={cert.status === 'REVOKED'} />
          </div>
          <aside className="card verify-facts no-print">
            <h3>Certificate record</h3>
            <dl className="facts">
              <dt>Status</dt>
              <dd>
                <StatusBadge status={cert.status} />
              </dd>
              <dt>Application</dt>
              <dd>
                <Link to={`/app/applications/${cert.applicationId}`}>#{cert.applicationId}</Link>
              </dd>
              <dt>Institution</dt>
              <dd>{cert.institutionName}</dd>
              <dt>Achievement date</dt>
              <dd>{formatLocalDate(cert.achievementDate)}</dd>
              <dt>Issued</dt>
              <dd>{formatDate(cert.issuedAt, true)}</dd>
              <dt>Issuer</dt>
              <dd>{cert.issuer}</dd>
              <dt>Verification URL</dt>
              <dd>
                <Mono>{cert.verificationUrl}</Mono>
              </dd>
            </dl>
            {cert.status === 'REVOKED' && (
              <div className="alert alert-error small">
                <div>
                  <strong>Revoked on {formatDate(cert.revokedAt, true)}</strong>
                  <p>{cert.revocationReason}</p>
                </div>
              </div>
            )}

            <h4>Digital signature ({cert.signatureAlgorithm})</h4>
            <code className="hash-block">{cert.signature}</code>
            <p className="small muted">
              Key ID <Mono>{cert.keyId}</Mono>
            </p>

            <button className="btn btn-ghost btn-block" onClick={runCheck} disabled={check.busy}>
              <ShieldCheck size={15} /> {check.busy ? 'Checking…' : 'Check with Verification Service'}
            </button>
            <ErrorNote error={check.error} />
            {check.result && (
              <div className={`alert ${check.result.status === 'VALID' ? 'alert-ok' : 'alert-error'} small`}>
                <div>
                  <strong>{check.result.status}</strong>
                  <p>{check.result.message}</p>
                </div>
              </div>
            )}

            {isAdmin && cert.status === 'ACTIVE' && (
              <div className="review-box">
                <h4>
                  <Ban size={14} /> Revoke certificate
                </h4>
                <Field label="Reason (required)" htmlFor="reason">
                  <textarea id="reason" rows={2} maxLength={300} value={reason} onChange={(e) => setReason(e.target.value)} />
                </Field>
                <ErrorNote error={revokeError} />
                <button className="btn btn-danger btn-block" disabled={revoking || !reason.trim()} onClick={revoke}>
                  {revoking ? 'Revoking…' : 'Revoke certificate'}
                </button>
              </div>
            )}
          </aside>
        </div>
      )}
    </>
  );
}
