import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Ban, FileSignature, KeyRound, QrCode, ScanSearch, ShieldCheck, UserCheck } from 'lucide-react';
import CertificateDocument from '../components/CertificateDocument';

export default function Home() {
  const [id, setId] = useState('');
  const navigate = useNavigate();

  const submit = (e) => {
    e.preventDefault();
    if (id.trim()) navigate(`/verify/${id.trim().toUpperCase()}`);
  };

  return (
    <>
      <section className="hero">
        <div className="hero-copy">
          <p className="eyebrow light">Verifiable Digital Credentials</p>
          <h1>
            Certificates that <span className="accent-text">prove themselves</span>.
          </h1>
          <p className="hero-lead">
            CertiVerify Global helps institutions issue tamper-resistant digital certificates. Every certificate is
            digitally signed, so anyone can check in seconds that it is genuine — no login needed.
          </p>
          <form className="hero-verify" onSubmit={submit}>
            <ScanSearch size={20} />
            <input
              value={id}
              onChange={(e) => setId(e.target.value)}
              placeholder="Enter a certificate ID, e.g. CV-1A2B3C4D5E6F7A8B"
              aria-label="Certificate ID"
            />
            <button className="btn btn-accent" type="submit">
              Verify <ArrowRight size={16} />
            </button>
          </form>
          <div className="hero-links">
            <Link to="/register">Register your institution →</Link>
            <Link to="/login">Sign in →</Link>
          </div>
        </div>
        <div className="hero-visual">
          <div className="hero-cert">
            <CertificateDocument preview />
          </div>
          <div className="hero-chip">
            <ShieldCheck size={18} />
            <div>
              <strong>Digitally signed</strong>
              <span>Checked with Ed25519 on every scan</span>
            </div>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="section-head">
          <p className="eyebrow">How it works</p>
          <h2>From application to verified credential</h2>
        </div>
        <ol className="flow-steps">
          <li>
            <span className="flow-num">1</span>
            <h4>Institution applies</h4>
            <p>A registered institution signs in and submits a certificate application for a student.</p>
          </li>
          <li>
            <span className="flow-num">2</span>
            <h4>Admin reviews</h4>
            <p>A CertiVerify administrator checks the request and approves or rejects it with remarks.</p>
          </li>
          <li>
            <span className="flow-num">3</span>
            <h4>Certificate is signed</h4>
            <p>On approval the certificate gets a unique ID, a QR code and an Ed25519 digital signature.</p>
          </li>
          <li>
            <span className="flow-num">4</span>
            <h4>Anyone verifies</h4>
            <p>Employers scan the QR code or type the ID. The result is VALID, INVALID or REVOKED.</p>
          </li>
        </ol>
      </section>

      <section className="section section-tint">
        <div className="section-head">
          <p className="eyebrow">Why CertiVerify</p>
          <h2>Built for trust</h2>
        </div>
        <div className="feature-grid">
          <Feature icon={FileSignature} title="Secure issuance 🔏"
            text="Only approved applications receive certificates. The signing key never leaves the Certificate Service." />
          <Feature icon={ScanSearch} title="Instant verification"
            text="Verification checks the digital signature every time, so a changed record is detected immediately." />
          <Feature icon={QrCode} title="QR verification"
            text="Each certificate carries a QR code that opens its public verification page. The QR code itself is never trusted — the signature is." />
          <Feature icon={UserCheck} title="Admin-approved"
            text="Institutions cannot approve their own requests. Every certificate passes an administrator review." />
          <Feature icon={Ban} title="Revocation"
            text="A certificate issued by mistake can be revoked. Verification then shows REVOKED with the reason." />
          <Feature icon={KeyRound} title="Secure accounts"
            text="Passwords are stored as BCrypt hashes and every request is protected with a JWT." />
        </div>
      </section>

      <section className="section">
        <div className="cta-band">
          <div>
            <h3>Issue your first verifiable certificate</h3>
            <p>Create an institution account, submit an application, and share a link that proves itself.</p>
          </div>
          <div className="cta-actions">
            <Link to="/register" className="btn btn-accent">
              Register institution <ArrowRight size={16} />
            </Link>
            <Link to="/verify" className="btn btn-ghost-light">
              Verify a certificate
            </Link>
          </div>
        </div>
      </section>
    </>
  );
}

function Feature({ icon: Icon, title, text }) {
  return (
    <div className="feature">
      <div className="feature-icon">
        <Icon size={22} />
      </div>
      <h3>{title}</h3>
      <p>{text}</p>
    </div>
  );
}
