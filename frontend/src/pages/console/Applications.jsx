import { useSearchParams, Link } from 'react-router-dom';
import { ClipboardList, FilePlus2, RefreshCw } from 'lucide-react';
import { applicationsApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useAsync } from '../../utils/useAsync';
import { EmptyState, ErrorNote, PageHeader, Pager, Spinner } from '../../components/ui';
import { ApplicationsTable } from './Dashboard';

const TABS = [
  { value: '', label: 'All' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'CERTIFICATE_ISSUED', label: 'Issued' },
  { value: 'REJECTED', label: 'Rejected' },
];

export default function Applications() {
  const { isAdmin } = useAuth();
  const [params, setParams] = useSearchParams();
  const status = params.get('status') || '';
  const page = Number(params.get('page') || 0);

  const { data, error, loading, reload } = useAsync(
    () => (isAdmin ? applicationsApi.all({ status, page }) : applicationsApi.mine({ status, page })),
    [isAdmin, status, page],
  );

  const go = (next) => {
    const p = new URLSearchParams();
    if (next.status) p.set('status', next.status);
    if (next.page) p.set('page', next.page);
    setParams(p);
  };

  return (
    <>
      <PageHeader
        eyebrow={isAdmin ? 'Admin' : 'Institution'}
        title={isAdmin ? 'Review applications' : 'My applications'}
        subtitle={
          isAdmin
            ? 'Open an application to approve or reject it. Approval issues a signed certificate.'
            : 'Track every certificate request you have submitted.'
        }
        actions={
          <>
            <button className="btn btn-ghost" onClick={reload} aria-label="Refresh">
              <RefreshCw size={15} />
            </button>
            {!isAdmin && (
              <Link className="btn btn-primary" to="/app/applications/new">
                <FilePlus2 size={15} /> New application
              </Link>
            )}
          </>
        }
      />

      <div className="tabs" role="tablist">
        {TABS.map((t) => (
          <button
            key={t.value}
            role="tab"
            aria-selected={status === t.value}
            className={status === t.value ? 'on' : ''}
            onClick={() => go({ status: t.value, page: 0 })}
          >
            {t.label}
          </button>
        ))}
      </div>

      {loading && <Spinner />}
      <ErrorNote error={error} onRetry={reload} />

      {data && data.content.length === 0 && (
        <EmptyState
          icon={ClipboardList}
          title="No applications here"
          text={status ? 'No applications have this status.' : isAdmin ? 'No institution has applied yet.' : 'You have not submitted any application yet.'}
          action={
            !isAdmin && !status && (
              <Link className="btn btn-primary btn-sm" to="/app/applications/new">New application</Link>
            )
          }
        />
      )}

      {data && data.content.length > 0 && (
        <div className="card no-pad">
          <ApplicationsTable rows={data.content} showInstitution={isAdmin} />
          <Pager data={data} onPage={(p) => go({ status, page: p })} />
        </div>
      )}
    </>
  );
}
