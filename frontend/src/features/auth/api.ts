import { api } from '@/features/common/api/client';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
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

export interface RefreshRequest {
  refreshToken: string;
}

export interface RefreshResponse {
  accessToken: string;
  expiresIn: number;
}

export const authApi = {
  login: (data: LoginRequest) =>
    api.post<LoginResponse>('auth/login', data),

  refresh: (refreshToken: string) =>
    api.post<RefreshResponse>('auth/refresh', { refreshToken }),

  logout: (refreshToken: string) =>
    api.post('auth/logout', { refreshToken }),

  logoutAll: () =>
    api.post('auth/logout-all', {}),

  me: () =>
    api.get<UserResponse>('auth/me'),
};