const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api/v1';
const TIMEOUT = parseInt(import.meta.env.VITE_API_TIMEOUT_MS || '30000', 10);

export interface ApiError extends Error {
  status: number;
  code: string;
  details?: Record<string, string[]>;
}

export interface RequestOptions extends RequestInit {
  params?: Record<string, string | number | boolean | undefined>;
  timeout?: number;
}

function buildUrl(path: string, params?: RequestOptions['params']): string {
  const url = new URL(path, API_BASE);
  if (params) {
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null) url.searchParams.set(k, String(v));
    });
  }
  return url.toString();
}

async function fetchWithTimeout(url: string, options: RequestInit, timeout: number): Promise<Response> {
  const controller = new AbortController();
  const id = setTimeout(() => controller.abort(), timeout);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(id);
  }
}

function parseError(response: Response): Promise<ApiError> {
  return response.json().then((body) => {
    const error = new Error(body.detail || body.title || 'Error desconocido') as ApiError;
    error.status = response.status;
    error.code = body.code || 'INTERNAL_ERROR';
    error.details = body.errors;
    return error;
  }).catch(() => {
    const error = new Error('Error desconocido') as ApiError;
    error.status = response.status;
    error.code = 'INTERNAL_ERROR';
    return error;
  });
}

let refreshPromise: Promise<string> | null = null;

function getStoredTokens(): { accessToken: string | null; refreshToken: string | null } {
  if (typeof window === 'undefined') return { accessToken: null, refreshToken: null };
  return {
    accessToken: localStorage.getItem('accessToken'),
    refreshToken: localStorage.getItem('refreshToken'),
  };
}

async function attemptRefresh(): Promise<string | null> {
  const { refreshToken } = getStoredTokens();
  if (!refreshToken) return null;

  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const res = await fetch(`${API_BASE}/auth/refresh`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken }),
        });
        if (!res.ok) throw new Error('Refresh failed');
        const data = await res.json();
        localStorage.setItem('accessToken', data.accessToken);
        return data.accessToken;
      } finally {
        refreshPromise = null;
      }
    })();
  }
  return refreshPromise;
}

export async function apiFetch<T>(
  path: string,
  options: RequestOptions = {}
): Promise<T> {
  const { params, timeout = TIMEOUT, headers = {}, ...fetchOptions } = options;
  const url = buildUrl(path, params);

  const { accessToken } = getStoredTokens();
  const requestHeaders: HeadersInit = {
    'Content-Type': 'application/json',
    ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
    ...headers,
  };

  let response = await fetchWithTimeout(url, { ...fetchOptions, headers: requestHeaders }, timeout);

  // Rate limit -> disparar evento global
  if (response.status === 429) {
    const retryAfter = response.headers.get('Retry-After');
    if (retryAfter) {
      window.dispatchEvent(
        new CustomEvent('rate-limited', { detail: { seconds: parseInt(retryAfter, 10) } })
      );
    }
  }

  // 401 -> intentar refresh una vez
  if (response.status === 401) {
    const newToken = await attemptRefresh();
    if (newToken) {
      const newHeaders: HeadersInit = {
        ...requestHeaders,
        Authorization: `Bearer ${newToken}`,
      };
      response = await fetchWithTimeout(url, { ...fetchOptions, headers: newHeaders }, timeout);
    } else {
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
      localStorage.removeItem('user');
      window.location.href = '/auth/login';
      throw new Error('Session expired');
    }
  }

  if (!response.ok) {
    throw await parseError(response);
  }

  if (response.status === 204) return undefined as T;
  return response.json();
}

function makeApiCall<T>(
  method: string,
  path: string,
  body?: unknown,
  params?: RequestOptions['params']
): Promise<T> {
  return apiFetch<T>(path, { method, body: body ? JSON.stringify(body) : null, params: params ?? {} });
}

export const api = {
  get: <T>(path: string, params?: RequestOptions['params']) => makeApiCall<T>('GET', path, undefined, params),
  post: <T>(path: string, body: unknown, params?: RequestOptions['params']) =>
    makeApiCall<T>('POST', path, body, params),
  put: <T>(path: string, body: unknown, params?: RequestOptions['params']) =>
    makeApiCall<T>('PUT', path, body, params),
  patch: <T>(path: string, body: unknown, params?: RequestOptions['params']) =>
    makeApiCall<T>('PATCH', path, body, params),
  delete: <T>(path: string, params?: RequestOptions['params']) => makeApiCall<T>('DELETE', path, undefined, params),
};