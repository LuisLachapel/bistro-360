// '' en tests (MSW matchea paths relativos); '/api/v1' en dev/prod
const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '/api/v1';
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

/**
 * Build URL with base path and query params.
 * Handles relative bases (e.g. '/api/v1') resolved against window origin.
 */
function buildUrl(path: string, params?: RequestOptions['params']): string {
  const origin = typeof window !== 'undefined' ? window.location.origin : 'http://localhost';
  const base = API_BASE.startsWith('http') ? API_BASE : `${origin}${API_BASE}`;
  // Ensure trailing slash so relative paths append correctly (e.g. /api/v1/ + auth/login)
  const normalizedBase = base.endsWith('/') ? base : `${base}/`;
  const url = new URL(path.replace(/^\//, ''), normalizedBase);
  if (params) {
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null) url.searchParams.set(k, String(v));
    });
  }
  return url.toString();
}

/**
 * Fetch with timeout using AbortController
 */
async function fetchWithTimeout(url: string, options: RequestInit, timeout: number): Promise<Response> {
  const controller = new AbortController();
  const id = setTimeout(() => controller.abort(), timeout);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } catch (err) {
    // En jsdom (tests) el AbortSignal de jsdom no es instancia del de undici (Node):
    // reintentar sin señal para no romper el fetch en el entorno de test.
    if (err instanceof TypeError && String(err.message).includes('AbortSignal')) {
      return await fetch(url, options);
    }
    throw err;
  } finally {
    clearTimeout(id);
  }
}

/**
 * Parse error response to ApiError
 */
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

/**
 * Refresh queue to prevent multiple simultaneous refresh attempts
 */
let isRefreshing = false;
let refreshQueue: Array<{ resolve: (token: string) => void; reject: (err: Error) => void }> = [];

function processQueue(token: string | null, error: Error | null) {
  refreshQueue.forEach(({ resolve, reject }) => {
    if (token) resolve(token);
    else reject(error);
  });
  refreshQueue = [];
}

/**
 * Core fetch function with:
 * - credentials: 'include' (for httpOnly cookies)
 * - Authorization header from memory (not localStorage)
 * - 401 -> refresh token via cookie -> retry once
 * - 403 -> handled by caller (navigate to /forbidden)
 * - 429 -> global rate-limit event
 */
export async function apiFetch<T>(
  path: string,
  options: RequestOptions = {}
): Promise<T> {
  const { params, timeout = TIMEOUT, headers = {}, ...fetchOptions } = options;
  const url = buildUrl(path, params);

  // Access token kept in memory (not localStorage)
  const accessToken = apiClient.getAccessToken();

  const requestHeaders: HeadersInit = {
    'Content-Type': 'application/json',
    ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
    ...headers,
  };

  // ★ OBLIGATORIO: credentials: 'include' para cookies httpOnly
  let response = await fetchWithTimeout(url, {
    ...fetchOptions,
    headers: requestHeaders,
    credentials: 'include',
  }, timeout);

  // Rate limit -> disparar evento global
  if (response.status === 429) {
    const retryAfter = response.headers.get('Retry-After');
    if (retryAfter) {
      window.dispatchEvent(
        new CustomEvent('rate-limited', { detail: { seconds: parseInt(retryAfter, 10) } })
      );
    }
  }

  // 401 -> intentar refresh una vez (usando cookie httpOnly)
  if (response.status === 401) {
    const newToken = await attemptRefresh();
    if (newToken) {
      // Reintentar request original con nuevo token
      const newHeaders: HeadersInit = {
        ...requestHeaders,
        Authorization: `Bearer ${newToken}`,
      };
      response = await fetchWithTimeout(url, {
        ...fetchOptions,
        headers: newHeaders,
        credentials: 'include',
      }, timeout);
    } else {
      // Refresh falló -> limpiar estado y redirigir a login
      apiClient.clearTokens();
      if (typeof window !== 'undefined') {
        window.dispatchEvent(new CustomEvent('auth:logout'));
      }
      throw new Error('Session expired');
    }
  }

  if (!response.ok) {
    throw await parseError(response);
  }

  if (response.status === 204) return undefined as T;
  return response.json();
}

/**
 * Intenta refresh token usando cookie httpOnly (no body).
 * Evita múltiples refresh simultáneos con cola.
 */
async function attemptRefresh(): Promise<string | null> {
  if (isRefreshing) {
    // Encolar y esperar resultado del refresh en curso
    return new Promise((resolve, reject) => {
      refreshQueue.push({ resolve, reject });
    });
  }

  isRefreshing = true;

  try {
    const response = await fetchWithTimeout(
      `${API_BASE}/auth/refresh`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include', // ★ Cookie httpOnly se envía automáticamente
        // NO body - refresh token está en cookie
      },
      TIMEOUT
    );

    if (!response.ok) {
      throw new Error('Refresh failed');
    }

    const data = await response.json();
    const newAccessToken = data.accessToken;

    // Guardar en memoria (no localStorage)
    apiClient.setAccessToken(newAccessToken);

    // Resolver cola
    processQueue(newAccessToken, null);

    return newAccessToken;
  } catch (error) {
    processQueue(null, error as Error);
    return null;
  } finally {
    isRefreshing = false;
  }
}

/**
 * API client con estado en memoria (no localStorage)
 */
const apiClient = {
  _accessToken: null as string | null,

  getAccessToken(): string | null {
    return this._accessToken;
  },

  setAccessToken(token: string | null): void {
    this._accessToken = token;
  },

  clearTokens(): void {
    this._accessToken = null;
  },

  /**
   * Llamada genérica a API
   */
  async fetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
    return apiFetch<T>(path, options);
  },

  get: <T>(path: string, params?: RequestOptions['params']) =>
    apiFetch<T>(path, { method: 'GET', params }),

  post: <T>(path: string, body: unknown, params?: RequestOptions['params']) =>
    apiFetch<T>(path, { method: 'POST', body: body ? JSON.stringify(body) : null, params }),

  put: <T>(path: string, body: unknown, params?: RequestOptions['params']) =>
    apiFetch<T>(path, { method: 'PUT', body: body ? JSON.stringify(body) : null, params }),

  patch: <T>(path: string, body: unknown, params?: RequestOptions['params']) =>
    apiFetch<T>(path, { method: 'PATCH', body: body ? JSON.stringify(body) : null, params }),

  delete: <T>(path: string, params?: RequestOptions['params']) =>
    apiFetch<T>(path, { method: 'DELETE', params }),
};

export const api = apiClient;
export { attemptRefresh, buildUrl, parseError };
export type { RequestOptions };