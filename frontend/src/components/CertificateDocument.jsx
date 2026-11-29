import { formatDate, formatLocalDate } from '../utils/format';

/**
 * The printable certificate. Shows only data that came from the backend.
 * - qrSrc: PNG made by the Certificate Service (optional)
 * - preview: shows placeholders + a PREVIEW watermark (used before a certificate exists)
 */
export default function CertificateDocument({ cert = {}, qrSrc, preview = false, revoked = false }) {
  const {
    certificateId,
    recipientName,
    institutionName,
    certificateTitle,
    achievement,
    description,
    achievementDate,
    issuedAt,
    issuer,
    signature,
  } = cert;

  return (
    <div className={`certificate ${preview ? 'is-draft' : ''}`}>
      <div className="cert-frame">
        <div className="cert-top">
          <div className="cert-brand">
            <Seal small />
            <div>
              <p className="cert-org">{issuer || 'CertiVerify Global'}</p>
              <p className="cert-org-sub">Verifiable Digital Credential</p>
            </div>
          </div>
          <div className="cert-id-block">
            <span>Certificate ID</span>
            <strong>{certificateId || 'Assigned on issue'}</strong>
          </div>
        </div>

        <div className="cert-body">
          <p className="cert-kicker">{certificateTitle || 'Certificate title'}</p>
          <p className="cert-line">This is to certify that</p>
          <h2 className="cert-name">{recipientName || 'Recipient name'}</h2>
          <p className="cert-line">has successfully completed</p>
          <h3 className="cert-achievement">{achievement || 'Achievement / course'}</h3>
          <p className="cert-line">
            awarded by <strong>{institutionName || 'Institution'}</strong>
            {achievementDate ? (
              <>
                {' '}
                on <strong>{formatLocalDate(achievementDate)}</strong>
              </>
            ) : null}
            .
          </p>
          {description && <p className="cert-desc">{description}</p>}
        </div>

        <div className="cert-bottom">
          <div className="cert-meta">
            <div>
              <span>Issued on</span>
              <strong>{issuedAt ? formatDate(issuedAt, true) : 'On approval'}</strong>
            </div>
            <div className="cert-hash">
              <span>Ed25519 digital signature</span>
              <code>{signature || 'Created by the Certificate Service when issued'}</code>
            </div>
          </div>
          <Seal />
          {(qrSrc || preview) && (
            <div className="cert-qr">
              {qrSrc ? <img src={qrSrc} alt="QR code to verify this certificate" /> : <div className="cert-qr-placeholder">QR</div>}
              <span>Scan to verify</span>
            </div>
          )}
        </div>
      </div>
      {preview && <div className="cert-watermark">PREVIEW</div>}
      {revoked && <div className="cert-watermark revoked">REVOKED</div>}
    </div>
  );
}

export function Seal({ small = false }) {
  const s = small ? 40 : 96;
  return (
    <svg className="seal" width={s} height={s} viewBox="0 0 100 100" aria-hidden="true">
      <defs>
        <path id="sealCircle" d="M50,50 m-36,0 a36,36 0 1,1 72,0 a36,36 0 1,1 -72,0" />
      </defs>
      <circle cx="50" cy="50" r="47" fill="#C9A24A" />
      <circle cx="50" cy="50" r="42" fill="none" stroke="#FFF7E0" strokeWidth="1.2" strokeDasharray="2 2.5" />
      <circle cx="50" cy="50" r="27" fill="#0E1B2C" />
      {!small && (
        <text fontSize="8.4" fill="#FFF7E0" letterSpacing="2.2" fontFamily="IBM Plex Sans, sans-serif" fontWeight="600">
          <textPath href="#sealCircle">CERTIVERIFY • SIGNED • ED25519 •</textPath>
        </text>
      )}
      <path d="M38 50.5l8 8 16-17" fill="none" stroke="#3FD3A0" strokeWidth="6" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}
