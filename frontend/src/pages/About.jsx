import { Link } from 'react-router-dom';
import { Mono } from '../components/ui';

export default function About() {
  return (
    <div className="doc-page">
      <section className="doc-hero">
        <p className="eyebrow">About CertiVerify</p>
        <h1>Credentials you can check, not just trust</h1>
        <p>
          Paper certificates and PDFs are easy to copy and edit. CertiVerify Global gives every certificate a digital
          signature, so its authenticity can be checked online by anyone, at any time.
        </p>
      </section>

      <section className="doc-section">
        <h2>Who uses it</h2>
        <div className="about-grid">
          <div className="card">
            <h3>🏛️ Institutions</h3>
            <p className="muted">Register, submit certificate applications for students, track their status, and share signed certificates.</p>
          </div>
          <div className="card">
            <h3>🛡️ Administrators</h3>
            <p className="muted">Review applications, approve or reject them with remarks, revoke certificates and manage institution accounts.</p>
          </div>
          <div className="card">
            <h3>🔍 Everyone else</h3>
            <p className="muted">Employers and universities verify a certificate by ID or QR code. No account is needed.</p>
          </div>
        </div>
      </section>

      <section className="doc-section">
        <h2>How authenticity is proven</h2>
        <ol className="plain-steps">
          <li>When a certificate is approved, the Certificate Service puts its important fields into one fixed text line.</li>
          <li>It signs that text with a secret <strong>Ed25519 private key</strong>. Only this service has the key.</li>
          <li>A trusted copy and the signature are stored in the Verification Service.</li>
          <li>
            When someone verifies <Mono>CV-…</Mono>, the Verification Service rebuilds the text and checks the signature
            with the <strong>public key</strong>.
          </li>
          <li>If even one letter was changed, the check fails and the result is <strong>INVALID</strong>. A revoked certificate shows <strong>REVOKED</strong>.</li>
        </ol>
        <p className="muted">
          The QR code only opens the verification page. It is never trusted on its own — the signature check decides.
        </p>
      </section>

      <section className="doc-section">
        <h2>Architecture</h2>
        <div className="arch-diagram">
          <div className="arch-node client">React frontend<small>:5173</small></div>
          <div className="arch-arrow">→</div>
          <div className="arch-node gateway">API Gateway<small>:8080 · JWT check</small></div>
          <div className="arch-arrow">→</div>
          <div className="arch-stack">
            <div className="arch-node">Auth Service<small>:8081 · users, JWT</small></div>
            <div className="arch-node">Application Service<small>:8082 · review</small></div>
            <div className="arch-node">Certificate Service<small>:8083 · signing, QR</small></div>
            <div className="arch-node">Verification Service<small>:8084 · VALID / INVALID / REVOKED</small></div>
          </div>
        </div>
        <div className="arch-registry">
          All services register with <strong>Eureka :8761</strong>. Each service has its own PostgreSQL database.
        </div>
      </section>

      <div className="cta-inline">
        <Link to="/verify" className="btn btn-primary">Verify a certificate</Link>
        <Link to="/register" className="btn btn-ghost">Register institution</Link>
      </div>
    </div>
  );
}
