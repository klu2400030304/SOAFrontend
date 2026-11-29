// Small fetch wrapper used by every API module. All calls go to the API Gateway.
import { API_BASE_URL } from '../config';

const TOKEN_KEY = 'cv_token';

export function getToken() {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setToken(token) {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else localStorage.removeItem(TOKEN_KEY);
  } catch {
    /* storage not available */
  }
}

export class ApiError extends Error {
  constructor(message, status, data) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.data = data;
    this.fieldErrors = data?.fieldErrors || null;
  }
}

function defaultMessage(status) {
  if (status === 0) return 'Cannot reach the server. Make sure the API Gateway is running on port 8080.';
  if (status === 401) return 'Your session has expired. Please log in again.';
  if (status === 403) return 'You do not have permission to do this.';
  if (status === 404) return 'Not found.';
  if (status === 502 || status === 503 || status === 504) return 'A backend service is not available right now. Please try again.';
  if (status >= 500) return 'Something went wrong on the server.';
  return `Request failed (${status}).`;
}

async function send(path, { method = 'GET', body, auth = true, raw = false } = {}) {
  const headers = {};
  if (!raw) headers.Accept = 'application/json';
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const token = auth ? getToken() : null;
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(defaultMessage(0), 0, null);
  }

  if (raw && response.ok) return response;

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }

  if (!response.ok) {
    // Token rejected -> end the session everywhere in the app.
    if (response.status === 401 && token) {
      window.dispatchEvent(new CustomEvent('cv:unauthorized'));
    }
    const message = (data && data.message) || defaultMessage(response.status);
    throw new ApiError(message, response.status, data);
  }
  return data;
}

export const http = {
  get: (path, opts) => send(path, { ...opts, method: 'GET' }),
  post: (path, body, opts) => send(path, { ...opts, method: 'POST', body }),
  put: (path, body, opts) => send(path, { ...opts, method: 'PUT', body }),
  patch: (path, body, opts) => send(path, { ...opts, method: 'PATCH', body }),
  raw: (path) => send(path, { raw: true }),
};

export function query(params) {
  const q = new URLSearchParams();
  Object.entries(params || {}).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') q.set(k, v);
  });
  const s = q.toString();
  return s ? `?${s}` : '';
}
