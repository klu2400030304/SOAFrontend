import { useState } from 'react';
import { Link } from 'react-router-dom';
import { RefreshCw, ScanSearch } from 'lucide-react';
import { verificationApi } from '../../api/services';
import { useAsync } from '../../utils/useAsync';
import { EmptyState, ErrorNote, PageHeader, Pager, Spinner, StatCard, StatusBadge } from '../../components/ui';
import { formatDate } from '../../utils/format';

const REASONS = {
  SIGNATURE_VALID: 'Signature valid',
  SIGNATURE_MISMATCH: 'Signature did not match',
  NOT_FOUND: 'Unknown certificate ID',
  REVOKED: 'Certificate revoked',
};

export default function VerificationLog() {
  const [page, setPage] = useState(0);
  const { data, error, loading, reload } = useAsync(
    async () => {
      const [stats, logs] = await Promise.all([verificationApi.stats(), verificationApi.logs({ page })]);
      return { stats, logs };
    },
    [page],
  );

  return (
    <>
      <PageHeader
        eyebrow="Admin"
        title="Verification log"
        subtitle="Every public verification is recorded here. No IP addresses or personal data are stored."
        actions={
          <button className="btn btn-ghost" onClick={reload} aria-label="Refresh">
            <RefreshCw size={15} />
          </button>
        }
      />
      {loading && !data && <Spinner />}
      <ErrorNote error={error} onRetry={reload} />
      {data && (
        <>
          <div className="stat-grid">
            <StatCard icon={ScanSearch} label="Total checks" value={data.stats.total} />
            <StatCard icon={ScanSearch} label="VALID" value={data.stats.valid} tone="green" />
            <StatCard icon={ScanSearch} label="INVALID" value={data.stats.invalid} tone="red" />
            <StatCard icon={ScanSearch} label="REVOKED" value={data.stats.revoked} tone="gold" />
          </div>
          {data.logs.content.length === 0 ? (
            <EmptyState icon={ScanSearch} title="No verifications yet" text="Checks made on the public verification page appear here." />
          ) : (
            <div className="card no-pad">
              <div className="table-wrap">
                <table className="table">
                  <thead>
                    <tr>
                      <th>Checked at</th>
                      <th>Certificate ID</th>
                      <th>Result</th>
                      <th>Reason</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.logs.content.map((l) => (
                      <tr key={l.id}>
                        <td className="nowrap">{formatDate(l.checkedAt, true)}</td>
                        <td>
                          <Link className="cert-id-link" to={`/verify/${l.certificateId}`} target="_blank">
                            {l.certificateId}
                          </Link>
                        </td>
                        <td>
                          <StatusBadge status={l.result} />
                        </td>
                        <td className="muted">{REASONS[l.reason] || l.reason}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <Pager data={data.logs} onPage={setPage} />
            </div>
          )}
        </>
      )}
    </>
  );
}
