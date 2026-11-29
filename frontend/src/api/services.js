// One function per backend endpoint. Paths and bodies match the Spring controllers exactly.
import { http, query } from './client';

/* ---------- Auth Service (/auth/**) ---------- */
export const authApi = {
  register: ({ institutionName, email, password }) =>
    http.post('/auth/register', { institutionName, email, password }, { auth: false }),
  login: (email, password) => http.post('/auth/login', { email, password }, { auth: false }),
  me: () => http.get('/auth/me'),
  changePassword: (currentPassword, newPassword) =>
    http.put('/auth/me/password', { currentPassword, newPassword }),
  // ADMIN
  listUsers: ({ role, page = 0, size = 20 } = {}) => http.get(`/auth/admin/users${query({ role, page, size })}`),
  createAdmin: ({ institutionName, email, password }) =>
    http.post('/auth/admin/users', { institutionName, email, password }),
  setUserStatus: (id, status) => http.patch(`/auth/admin/users/${id}/status`, { status }),
};

/* ---------- Application Service (/applications/**) ---------- */
export const applicationsApi = {
  // INSTITUTION
  submit: (payload) => http.post('/applications', payload),
  mine: ({ status, page = 0, size = 10 } = {}) => http.get(`/applications/my${query({ status, page, size })}`),
  // INSTITUTION (own) or ADMIN (all)
  stats: () => http.get('/applications/stats'),
  get: (id) => http.get(`/applications/${id}`),
  // ADMIN
  all: ({ status, page = 0, size = 10 } = {}) => http.get(`/applications${query({ status, page, size })}`),
  approve: (id, remarks) => http.post(`/applications/${id}/approve`, { remarks: remarks || null }),
  reject: (id, remarks) => http.post(`/applications/${id}/reject`, { remarks }),
  retryIssuance: (id) => http.post(`/applications/${id}/retry-issuance`),
};

/* ---------- Certificate Service (/certificates/**) ---------- */
export const certificatesApi = {
  mine: ({ q, page = 0, size = 12 } = {}) => http.get(`/certificates/my${query({ q, page, size })}`),
  all: ({ q, status, page = 0, size = 12 } = {}) => http.get(`/certificates${query({ q, status, page, size })}`),
  get: (certificateId) => http.get(`/certificates/${encodeURIComponent(certificateId)}`),
  // Returns an object URL for the PNG made by the backend (ZXing).
  qrImageUrl: async (certificateId, size = 300) => {
    const res = await http.raw(`/certificates/${encodeURIComponent(certificateId)}/qr?size=${size}`);
    return URL.createObjectURL(await res.blob());
  },
  revoke: (certificateId, reason) => http.post(`/certificates/${encodeURIComponent(certificateId)}/revoke`, { reason }),
};

/* ---------- Verification Service (/verify/**, /verifications/**) ---------- */
export const verificationApi = {
  // PUBLIC: { certificateId, status: VALID|INVALID|REVOKED, reason, message, checkedAt, certificate, revokedAt, revocationReason }
  verify: (certificateId) => http.get(`/verify/${encodeURIComponent(certificateId.trim())}`, { auth: false }),
  // ADMIN
  logs: ({ page = 0, size = 20 } = {}) => http.get(`/verifications/logs${query({ page, size })}`),
  stats: () => http.get('/verifications/stats'),
};
