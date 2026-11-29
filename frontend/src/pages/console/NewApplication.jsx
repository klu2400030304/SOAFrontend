import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, ArrowRight, Send } from 'lucide-react';
import { applicationsApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import CertificateDocument from '../../components/CertificateDocument';
import { ErrorNote, Field, PageHeader } from '../../components/ui';
import { formatLocalDate, todayIso } from '../../utils/format';

const EMPTY = {
  recipientName: '',
  recipientEmail: '',
  recipientIdentifier: '',
  certificateTitle: '',
  achievement: '',
  description: '',
  achievementDate: '',
};

export default function NewApplication() {
  const { user } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY);
  const [step, setStep] = useState(1);
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const validate = () => {
    const fe = {};
    if (!form.recipientName.trim()) fe.recipientName = 'Recipient name is required.';
    if (form.recipientEmail && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.recipientEmail)) fe.recipientEmail = 'Email is not valid.';
    if (!form.certificateTitle.trim()) fe.certificateTitle = 'Certificate title is required.';
    if (!form.achievement.trim()) fe.achievement = 'Achievement / course is required.';
    if (!form.achievementDate) fe.achievementDate = 'Achievement date is required.';
    else if (form.achievementDate > todayIso()) fe.achievementDate = 'Date cannot be in the future.';
    setErrors(fe);
    return Object.keys(fe).length === 0;
  };

  const payload = {
    recipientName: form.recipientName.trim(),
    recipientEmail: form.recipientEmail.trim() || null,
    recipientIdentifier: form.recipientIdentifier.trim() || null,
    certificateTitle: form.certificateTitle.trim(),
    achievement: form.achievement.trim(),
    description: form.description.trim() || null,
    achievementDate: form.achievementDate,
  };

  const submit = async () => {
    setBusy(true);
    setError(null);
    try {
      const created = await applicationsApi.submit(payload);
      toast(`Application #${created.id} submitted for review`, 'success');
      navigate(`/app/applications/${created.id}`);
    } catch (err) {
      setError(err);
      if (err.fieldErrors) {
        setErrors(err.fieldErrors);
        setStep(1);
      }
    } finally {
      setBusy(false);
    }
  };

  const preview = { ...payload, institutionName: user?.institutionName };

  return (
    <>
      <Link to="/app/applications" className="back-link">
        <ArrowLeft size={15} /> My applications
      </Link>
      <PageHeader
        eyebrow="New application"
        title="Request a certificate"
        subtitle="An administrator reviews every application. The certificate is issued and signed after approval."
      />

      <ol className="stepper">
        {['Details', 'Review & submit'].map((label, i) => (
          <li key={label} className={step === i + 1 ? 'active' : step > i + 1 ? 'done' : ''}>
            <span>{i + 1}</span>
            {label}
          </li>
        ))}
      </ol>

      <div className="grid-form-preview">
        {step === 1 ? (
          <form
            className="card form-stack"
            noValidate
            onSubmit={(e) => {
              e.preventDefault();
              if (validate()) setStep(2);
            }}
          >
            <h3>Recipient</h3>
            <Field label="Recipient full name *" htmlFor="recipientName" error={errors.recipientName}>
              <input id="recipientName" value={form.recipientName} onChange={set('recipientName')} autoFocus />
            </Field>
            <div className="field-row equal">
              <Field label="Recipient email" htmlFor="recipientEmail" error={errors.recipientEmail} hint="Optional">
                <input id="recipientEmail" type="email" value={form.recipientEmail} onChange={set('recipientEmail')} />
              </Field>
              <Field label="Student / roll number" htmlFor="recipientIdentifier" error={errors.recipientIdentifier} hint="Optional">
                <input id="recipientIdentifier" value={form.recipientIdentifier} onChange={set('recipientIdentifier')} />
              </Field>
            </div>
            <h3 className="mt">Achievement</h3>
            <Field label="Certificate title *" htmlFor="certificateTitle" error={errors.certificateTitle} hint="e.g. Certificate of Completion">
              <input id="certificateTitle" value={form.certificateTitle} onChange={set('certificateTitle')} />
            </Field>
            <Field label="Achievement / course name *" htmlFor="achievement" error={errors.achievement} hint="e.g. B.Tech Computer Science and Engineering">
              <input id="achievement" value={form.achievement} onChange={set('achievement')} />
            </Field>
            <Field label="Achievement date *" htmlFor="achievementDate" error={errors.achievementDate}>
              <input id="achievementDate" type="date" max={todayIso()} value={form.achievementDate} onChange={set('achievementDate')} />
            </Field>
            <Field label="Description" htmlFor="description" error={errors.description} hint="Optional, up to 1000 characters">
              <textarea id="description" rows={3} maxLength={1000} value={form.description} onChange={set('description')} />
            </Field>
            <div className="form-actions">
              <button className="btn btn-primary" type="submit">
                Review <ArrowRight size={15} />
              </button>
            </div>
          </form>
        ) : (
          <div className="card">
            <h3>Check the details</h3>
            <p className="muted small">These details will be signed into the certificate after approval and cannot be edited later.</p>
            <dl className="facts">
              <dt>Recipient</dt>
              <dd>{payload.recipientName}</dd>
              <dt>Recipient email</dt>
              <dd>{payload.recipientEmail || '—'}</dd>
              <dt>Student ID</dt>
              <dd>{payload.recipientIdentifier || '—'}</dd>
              <dt>Certificate title</dt>
              <dd>{payload.certificateTitle}</dd>
              <dt>Achievement</dt>
              <dd>{payload.achievement}</dd>
              <dt>Date</dt>
              <dd>{formatLocalDate(payload.achievementDate)}</dd>
              <dt>Description</dt>
              <dd>{payload.description || '—'}</dd>
            </dl>
            <ErrorNote error={error} />
            <div className="form-actions">
              <button className="btn btn-ghost" onClick={() => setStep(1)} disabled={busy}>
                <ArrowLeft size={15} /> Edit
              </button>
              <button className="btn btn-accent" onClick={submit} disabled={busy}>
                <Send size={15} /> {busy ? 'Submitting…' : 'Submit for review'}
              </button>
            </div>
          </div>
        )}
        <div className="preview-col">
          <p className="eyebrow">Preview</p>
          <CertificateDocument cert={preview} preview />
        </div>
      </div>
    </>
  );
}
