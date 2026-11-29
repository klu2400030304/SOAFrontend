import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowRight, Ban, Printer, ScanSearch, ShieldCheck, ShieldX } from 'lucide-react';
import { verificationApi } from '../api/services';
import CertificateDocument from '../components/CertificateDocument';
import { CopyButton, ErrorNote, Mono, Spinner } from '../components/ui';
import { formatDate, formatLocalDate } from '../utils/format';

const VERDICT = {
  VALID: { cls: 'verdict-ok', icon: ShieldCheck, title: '✅ Authentic certificate' },
  REVOKED: { cls: 'verdict-missing', icon: Ban, title: '⛔ Certificate revoked' },
  INVALID: { cls: 'verdict-bad', icon: ShieldX, title: '❌ Not a valid certificate' },
};

export default function Verify() {
  const { certificateId } = useParams();
  const navigate = useNavigate();
  const [input, setInput] = useState(certificateId || '');
  const [state, setState] = useState({ loading: false, result: null, error: null });

  useEffect(() => {
    setInput(certificateId || '');
    if (!certificateId) {
      setState({ loading: false, result: null, error: null });
      return undefined;
    }
    let alive = true;
    setState({ loading: true, result: null, error: null });
    verificationApi
      .verify(certificateId)
      .then((result) => alive && setState({ loading: false, result, error: null }))
      .catch((error) => alive && setState({ loading: false, result: null, error }));
    return () => {
      alive = false;
    };
  }, [certificateId]);

  const submit = (e) => {
    e.preventDefault();
    const id = input.trim().toUpperCase();
    if (id) navigate(`/verify/${id}`);
  };

  const { loading, result, error } = state;
  const verdict = result ? VERDICT[result.status] || VERDICT.INVALID : null;
  const VerdictIcon = verdict?.icon;

  return (
    <div className="verify-page">
      <section className="verify-hero">
        <p className="eyebrow light">Public verification · no login required</p>
        <h1>Verify a certificate</h1>
        <p>Enter the certificate ID printed on the certificate, or scan its QR code.</p>
        <form className="hero-verify wide" onSubmit={submit}>
          <ScanSearch size={20} />
          <input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="CV-XXXXXXXXXXXXXXXX"
            aria-label="Certificate ID"
            autoFocus={!certificateId}
          />
          <button className="btn btn-accent" type="submit" disabled={loading}>
            Verify <ArrowRight size={16} />
          </button>
        </form>
      </section>

      <section className="verify-body">
        {loading && <Spinner label="Checking the digital signature…" />}
        <ErrorNote error={error} />

        {!loading && !error && !result && (
          <div className="verify-help">
            <div>
              <h3>What is checked?</h3>
              <p>
                The Verification Service finds its trusted copy of the certificate and checks the Ed25519 digital
                signature. If any detail was changed, the signature no longer matches.
              </p>
            </div>
            <div>
              <h3>What do the results mean?</h3>
              <p>
                <strong>VALID</strong> – genuine and unchanged. <strong>REVOKED</strong> – genuine, but withdrawn by
                CertiVerify. <strong>INVALID</strong> – unknown ID or the record was changed.
              </p>
            </div>
          </div>
        )}

        {result && (
          <>
            <div className={`verdict ${verdict.cls}`}>
              <VerdictIcon size={38} />
              <div>
                <h2>{verdict.title}</h2>
                <p>{result.message}</p>
                {result.status === 'REVOKED' && (
                  <p className="small">
                    Revoked on {formatDate(result.revokedAt, true)}
                    {result.revocationReason ? ` — reason: ${result.revocationReason}` : ''}
                  </p>
                )}
              </div>
              {result.certificate && (
                <div className="verdict-actions no-print">
                  <CopyButton value={window.location.href} label="Copy link" />
                  <button className="btn btn-ghost btn-sm" onClick={() => window.print()}>
                    <Printer size={14} /> Print
                  </button>
                </div>
              )}
            </div>

            {result.certificate && (
              <div className="verify-grid">
                <div className="print-area">
                  <CertificateDocument
                    cert={{ ...result.certificate, certificateId: result.certificateId }}
                    revoked={result.status === 'REVOKED'}
                  />
                </div>
                <aside className="card verify-facts">
                  <h3>Verification details</h3>
                  <dl className="facts">
                    <dt>Result</dt>
                    <dd>
                      <span className={`badge badge-${result.status === 'VALID' ? 'ok' : 'bad'}`}>{result.status}</span>
                    </dd>
                    <dt>Certificate ID</dt>
                    <dd>
                      <Mono>{result.certificateId}</Mono>
                    </dd>
                    <dt>Recipient</dt>
                    <dd>{result.certificate.recipientName}</dd>
                    <dt>Institution</dt>
                    <dd>{result.certificate.institutionName}</dd>
                    <dt>Achievement date</dt>
                    <dd>{formatLocalDate(result.certificate.achievementDate)}</dd>
                    <dt>Issued</dt>
                    <dd>{formatDate(result.certificate.issuedAt, true)}</dd>
                    <dt>Issuer</dt>
                    <dd>{result.certificate.issuer}</dd>
                    <dt>Checked at</dt>
                    <dd>{formatDate(result.checkedAt, true)}</dd>
                  </dl>
                  <p className="small muted mt">
                    Signature check: <strong>{result.reason === 'SIGNATURE_VALID' || result.reason === 'REVOKED' ? 'passed' : 'failed'}</strong>
                  </p>
                </aside>
              </div>
            )}

            {!result.certificate && (
              <div className="card">
                <h3>What should I do?</h3>
                <p className="muted">
                  Check that you typed the ID exactly as printed (it starts with <Mono>CV-</Mono> and has 16 more
                  characters). If it is correct and still INVALID, the certificate should not be trusted.
                </p>
              </div>
            )}
          </>
        )}

        <p className="verify-footnote">
          Issuing institution? <Link to="/login">Sign in</Link> to issue and manage certificates.
        </p>
      </section>
    </div>
  );
}
