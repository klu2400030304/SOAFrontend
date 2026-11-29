import { Link } from 'react-router-dom';
import {
  CheckCircle2,
  ClipboardCheck,
  ClipboardList,
  FilePlus2,
  Hourglass,
  RefreshCw,
  ScanSearch,
  ScrollText,
  ShieldX,
  XCircle,
} from 'lucide-react';
import { applicationsApi, certificatesApi, verificationApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useAsync } from '../../utils/useAsync';
import { EmptyState, ErrorNote, PageHeader, RankList, Spinner, StatCard, StatusBadge } from '../../components/ui';
import { formatDate } from '../../utils/format';

export default function Dashboard() {
  const { isAdmin } = useAuth();
  return isAdmin ? <AdminDashboard /> : <InstitutionDashboard />;
}

function InstitutionDashboard() {
  const { user } = useAuth();
  const { data, error, loading, reload } = useAsync(async () => {
    const [stats, recent, certs] = await Promise.all([
      applicationsApi.stats(),
      applicationsApi.mine({ size: 5 }),
      certificatesApi.mine({ size: 1 }),
    ]);
    return { stats, recent, certCount: certs.totalElements };
  }, []);

  return (
    <>
      <PageHeader
        eyebrow="Institution dashboard"
        title={`Welcome, ${user?.institutionName || ''} 👋`}
        subtitle="Submit certificate applications and follow their review."
        actions={
          <>
            <button className="btn btn-ghost" onClick={reload} aria-label="Refresh">
              <RefreshCw size={15} />
            </button>
            <Link className="btn btn-primary" to="/app/applications/new">
              <FilePlus2 size={15} /> New application
            </Link>
          </>
        }
      />
      {loading && <Spinner />}
      <ErrorNote error={error} onRetry={reload} />
      {data && (
        <>
          <div className="stat-grid">
            <StatCard icon={Hourglass} label="Waiting for review" value={data.stats.pending} tone="gold" />
            <StatCard icon={CheckCircle2} label="Certificates issued" value={data.stats.certificateIssued} tone="green" />
            <StatCard icon={XCircle} label="Rejected" value={data.stats.rejected} tone="red" />
            <StatCard icon={ClipboardList} label="All applications" value={data.stats.total} hint={`${data.certCount} certificate(s) available`} />
          </div>
          <div className="card">
            <div className="card-head">
              <h3>Latest applications</h3>
              <Link to="/app/applications" className="link-sm">View all →</Link>
            </div>
            {data.recent.content.length === 0 ? (
              <EmptyState
                icon={ClipboardList}
                title="No applications yet"
                text="Submit your first certificate application. An administrator will review it."
                action={<Link className="btn btn-primary btn-sm" to="/app/applications/new">New application</Link>}
              />
            ) : (
              <ApplicationsTable rows={data.recent.content} />
            )}
          </div>
        </>
      )}
    </>
  );
}

function AdminDashboard() {
  const { data, error, loading, reload } = useAsync(async () => {
    const [stats, pending, active, revoked, verifications] = await Promise.all([
      applicationsApi.stats(),
      applicationsApi.all({ status: 'PENDING', size: 5 }),
      certificatesApi.all({ status: 'ACTIVE', size: 1 }),
      certificatesApi.all({ status: 'REVOKED', size: 1 }),
      verificationApi.stats(),
    ]);
    return { stats, pending, active: active.totalElements, revoked: revoked.totalElements, verifications };
  }, []);

  return (
    <>
      <PageHeader
        eyebrow="Admin dashboard"
        title="Platform overview"
        subtitle="Review applications, watch issuance and verification activity."
        actions={
          <>
            <button className="btn btn-ghost" onClick={reload} aria-label="Refresh">
              <RefreshCw size={15} />
            </button>
            <Link className="btn btn-primary" to="/app/applications?status=PENDING">
              <ClipboardCheck size={15} /> Review queue
            </Link>
          </>
        }
      />
      {loading && <Spinner />}
      <ErrorNote error={error} onRetry={reload} />
      {data && (
        <>
          <div className="stat-grid">
            <StatCard icon={Hourglass} label="Pending review" value={data.stats.pending} tone="gold" />
            <StatCard icon={ScrollText} label="Active certificates" value={data.active} tone="green" />
            <StatCard icon={ShieldX} label="Revoked certificates" value={data.revoked} tone="red" />
            <StatCard icon={ScanSearch} label="Verifications" value={data.verifications.total}
              hint={`${data.verifications.valid} valid · ${data.verifications.invalid} invalid`} />
          </div>
          <div className="grid-2-1">
            <div className="card">
              <div className="card-head">
                <h3>Waiting for review</h3>
                <Link to="/app/applications?status=PENDING" className="link-sm">Open queue →</Link>
              </div>
              {data.pending.content.length === 0 ? (
                <EmptyState icon={ClipboardCheck} title="Nothing to review" text="All applications have been processed. 🎉" />
              ) : (
                <ApplicationsTable rows={data.pending.content} showInstitution />
              )}
            </div>
            <div className="card">
              <h3>Applications by status</h3>
              <RankList
                data={[
                  { label: 'Pending', value: data.stats.pending },
                  { label: 'Approved (issuing)', value: data.stats.approved },
                  { label: 'Certificate issued', value: data.stats.certificateIssued },
                  { label: 'Rejected', value: data.stats.rejected },
                ]}
              />
              <h3 className="mt">Verification results</h3>
              <RankList
                data={[
                  { label: 'VALID', value: data.verifications.valid },
                  { label: 'INVALID', value: data.verifications.invalid },
                  { label: 'REVOKED', value: data.verifications.revoked },
                ]}
              />
            </div>
          </div>
        </>
      )}
    </>
  );
}

export function ApplicationsTable({ rows, showInstitution = false }) {
  return (
    <div className="table-wrap">
      <table className="table hover">
        <thead>
          <tr>
            <th>#</th>
            <th>Recipient</th>
            <th>Certificate</th>
            {showInstitution && <th>Institution</th>}
            <th>Submitted</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((a) => (
            <tr key={a.id}>
              <td className="muted">
                <Link to={`/app/applications/${a.id}`}>{a.id}</Link>
              </td>
              <td>
                <Link to={`/app/applications/${a.id}`} className="row-link">{a.recipientName}</Link>
              </td>
              <td>{a.certificateTitle}</td>
              {showInstitution && <td>{a.institutionName}</td>}
              <td className="nowrap">{formatDate(a.createdAt)}</td>
              <td>
                <StatusBadge status={a.status} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
