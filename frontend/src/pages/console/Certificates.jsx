import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { RefreshCw, ScrollText, Search } from 'lucide-react';
import { certificatesApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useAsync } from '../../utils/useAsync';
import { EmptyState, ErrorNote, Mono, PageHeader, Pager, Spinner, StatusBadge } from '../../components/ui';
import { formatDate, initials } from '../../utils/format';

export default function Certificates() {
  const { isAdmin } = useAuth();
  const [params, setParams] = useSearchParams();
  const q = params.get('q') || '';
  const status = params.get('status') || '';
  const page = Number(params.get('page') || 0);
  const [search, setSearch] = useState(q);
  useEffect(() => setSearch(q), [q]);

  const { data, error, loading, reload } = useAsync(
    () => (isAdmin ? certificatesApi.all({ q, status, page }) : certificatesApi.mine({ q, page })),
    [isAdmin, q, status, page],
  );

  const go = (next) => {
    const p = new URLSearchParams();
    const merged = { q, status, page: 0, ...next };
    if (merged.q) p.set('q', merged.q);
    if (merged.status) p.set('status', merged.status);
    if (merged.page) p.set('page', merged.page);
    setParams(p);
  };

  return (
    <>
      <PageHeader
        eyebrow={isAdmin ? 'Admin' : 'Institution'}
        title={isAdmin ? 'Issued certificates' : 'My certificates'}
        subtitle="Every certificate here is digitally signed and can be verified publicly."
        actions={
          <button className="btn btn-ghost" onClick={reload} aria-label="Refresh">
            <RefreshCw size={15} />
          </button>
        }
      />
      <form
        className="toolbar"
        onSubmit={(e) => {
          e.preventDefault();
          go({ q: search.trim() });
        }}
      >
        <div className="search-box">
          <Search size={16} />
          <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search by ID, recipient, title or institution" />
        </div>
        {isAdmin && (
          <select value={status} onChange={(e) => go({ status: e.target.value })} aria-label="Status">
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="REVOKED">Revoked</option>
          </select>
        )}
        <button className="btn btn-primary" type="submit">Search</button>
      </form>

      {loading && <Spinner />}
      <ErrorNote error={error} onRetry={reload} />

      {data && data.content.length === 0 && (
        <EmptyState
          icon={ScrollText}
          title={q || status ? 'No matching certificates' : 'No certificates yet'}
          text={q || status ? 'Try a different search.' : 'Certificates appear here after an administrator approves an application.'}
        />
      )}

      {data && data.content.length > 0 && (
        <>
          <div className="cert-grid">
            {data.content.map((c) => (
              <Link key={c.certificateId} to={`/app/certificates/${c.certificateId}`} className="cert-tile">
                <div className="cert-tile-top">
                  <span className="avatar lg">{initials(c.recipientName)}</span>
                  <StatusBadge status={c.status} />
                </div>
                <h3>{c.recipientName}</h3>
                <p className="cert-tile-ach">{c.certificateTitle}</p>
                <p className="muted small">
                  {c.achievement}
                  {isAdmin ? ` · ${c.institutionName}` : ''}
                </p>
                <div className="cert-tile-foot">
                  <Mono>{c.certificateId}</Mono>
                  <span>{formatDate(c.issuedAt)}</span>
                </div>
              </Link>
            ))}
          </div>
          <Pager data={data} onPage={(p) => go({ page: p })} />
        </>
      )}
    </>
  );
}
