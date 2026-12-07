import { createContext, useContext, useReducer, type ReactNode, useEffect } from 'react';
import { authApi, type UserResponse, type Role } from './api';
import { api } from '@/features/common/api/client';

interface User {
  id: number;
  email: string;
  fullName: string;
  roles: Role[];
}

interface AuthState {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  isHydrating: boolean;
}

type AuthAction =
  | { type: 'LOGIN_START' }
  | { type: 'LOGIN_SUCCESS'; payload: User }
  | { type: 'LOGIN_ERROR'; payload: string }
  | { type: 'LOGOUT' }
  | { type: 'SET_LOADING'; payload: boolean }
  | { type: 'HYDRATE_START' }
  | { type: 'HYDRATE_SUCCESS'; payload: User }
  | { type: 'HYDRATE_ERROR' };

const initialState: AuthState = {
  user: null,
  isAuthenticated: false,
  isLoading: false,
  isHydrating: true,
};

function authReducer(state: AuthState, action: AuthAction): AuthState {
  switch (action.type) {
    case 'LOGIN_START':
      return { ...state, isLoading: true };
    case 'LOGIN_SUCCESS':
      return {
        ...state,
        isLoading: false,
        isAuthenticated: true,
        user: action.payload,
        isHydrating: false,
      };
    case 'LOGIN_ERROR':
      return { ...state, isLoading: false, isAuthenticated: false, isHydrating: false };
    case 'LOGOUT':
      return { ...initialState, isHydrating: false };
    case 'SET_LOADING':
      return { ...state, isLoading: action.payload };
    case 'HYDRATE_START':
      return { ...state, isLoading: true, isHydrating: true };
    case 'HYDRATE_SUCCESS':
      return {
        ...state,
        isLoading: false,
        isAuthenticated: true,
        user: action.payload,
        isHydrating: false,
      };
    case 'HYDRATE_ERROR':
      return { ...state, isLoading: false, isAuthenticated: false, isHydrating: false };
    default:
      return state;
  }
}

interface AuthContextValue {
  state: AuthState;
  dispatch: React.Dispatch<AuthAction>;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  hydrate: () => Promise<void>;
  hasRole: (roles: Role[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(authReducer, initialState);

  const login = async (email: string, password: string) => {
    dispatch({ type: 'LOGIN_START' });
    try {
      const data = await authApi.login({ email, password });
      // accessToken en memoria; refreshToken viene en cookie httpOnly (automático)
      api.setAccessToken(data.accessToken);
      dispatch({
        type: 'LOGIN_SUCCESS',
        payload: {
          id: data.user.id,
          email: data.user.email,
          fullName: data.user.fullName,
          roles: data.user.roles as Role[],
        },
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Error al iniciar sesión';
      dispatch({ type: 'LOGIN_ERROR', payload: message });
      throw err;
    }
  };

  const logout = async () => {
    try {
      await authApi.logout(); // No necesita token - usa cookie httpOnly
    } catch {
      // Ignorar errores de logout - siempre limpiar estado local
    } finally {
      api.clearTokens();
      dispatch({ type: 'LOGOUT' });
    }
  };

  const hydrate = async () => {
    dispatch({ type: 'HYDRATE_START' });
    try {
      // Llamar a /auth/me con access token en memoria (client.ts lo añade automáticamente)
      const userData = await authApi.me();
      dispatch({
        type: 'HYDRATE_SUCCESS',
        payload: {
          id: userData.id,
          email: userData.email,
          fullName: userData.fullName,
          roles: userData.roles as Role[],
        },
      });
    } catch {
      // Si falla hydrate (token expirado, sin cookies, etc.)
      dispatch({ type: 'HYDRATE_ERROR' });
    }
  };

  // Hydrate al montar el provider
  useEffect(() => {
    hydrate();
  }, []);

  const hasRole = (requiredRoles: Role[]): boolean => {
    if (!state.user) return false;
    return state.user.roles.some((r) => requiredRoles.includes(r));
  };

  return (
    <AuthContext.Provider
      value={{
        state,
        dispatch,
        login,
        logout,
        hydrate,
        hasRole,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}

export function useAuthState<T>(selector: (state: AuthState) => T): T {
  const { state } = useAuth();
  return selector(state);
}