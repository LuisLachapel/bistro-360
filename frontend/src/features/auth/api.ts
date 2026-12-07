import { api } from '@/features/common/api/client';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserResponse;
}

export interface UserResponse {
  id: number;
  email: string;
  fullName: string;
  roles: string[];
}

export interface RefreshResponse {
  accessToken: string;
  expiresIn: number;
}

export type Role = 'ADMIN' | 'MANAGER' | 'HOST' | 'WAITER';

export const authApi = {
  /**
   * Login con email y password.
   * Backend retorna accessToken en body + setea refreshToken en cookie httpOnly.
   */
  login: (data: LoginRequest) =>
    api.post<LoginResponse>('auth/login', data),

  /**
   * Refresh token usando cookie httpOnly (no se envía en body).
   * Backend lee refresh token de cookie httpOnly y retorna nuevo accessToken.
   */
  refresh: () =>
    api.post<RefreshResponse>('auth/refresh', {}),

  /**
   * Logout: backend limpia cookie httpOnly refreshToken.
   * No se envía refreshToken en body (se lee de cookie).
   */
  logout: () =>
    api.post('auth/logout', {}),

  /**
   * Logout desde todos los dispositivos.
   */
  logoutAll: () =>
    api.post('auth/logout-all', {}),

  /**
   * Obtiene usuario actual (para hydrate al cargar app).
   * Requiere accessToken válido en header Authorization.
   */
  me: () =>
    api.get<UserResponse>('auth/me'),
};

/**
 * Helper para mapear roles del backend a tipos del frontend.
 * Backend devuelve strings: "ADMIN", "MANAGER", "HOST", "WAITER"
 */
export function mapRoles(roles: string[]): Role[] {
  return roles as Role[];
}

/**
 * Verifica si el usuario tiene alguno de los roles requeridos.
 */
export function hasRole(userRoles: string[], requiredRoles: Role[]): boolean {
  return userRoles.some((r) => requiredRoles.includes(r as Role));
}