import { createContext, useContext, useReducer, type ReactNode } from 'react';
import { authApi } from './api';

interface UserResponse {
  id: number;
  email: string;
  fullName: string;
  roles: string[];
}

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: UserResponse | null;
  roles: string[];
  isAuthenticated: boolean;
  isLoading: boolean;
}

type AuthAction =
  | { type: 'LOGIN_START' }
  | { type: 'LOGIN_SUCCESS'; payload: { accessToken: string; refreshToken: string; user: UserResponse } }
  | { type: 'LOGIN_ERROR'; payload: string }
  | { type: 'LOGOUT' }
  | { type: 'REFRESH_TOKEN'; payload: string }
  | { type: 'SET_LOADING'; payload: boolean };

const initialState: AuthState = {
  accessToken: null,
  refreshToken: null,
  user: null,
  roles: [],
  isAuthenticated: false,
  isLoading: true,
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
        accessToken: action.payload.accessToken,
        refreshToken: action.payload.refreshToken,
        user: action.payload.user,
        roles: action.payload.user.roles,
      };
    case 'LOGIN_ERROR':
      return { ...state, isLoading: false, isAuthenticated: false };
    case 'LOGOUT':
      return initialState;
    case 'REFRESH_TOKEN':
      return { ...state, accessToken: action.payload };
    case 'SET_LOADING':
      return { ...state, isLoading: action.payload };
    default:
      return state;
  }
}

function initAuth(): AuthState {
  if (typeof window === 'undefined') return initialState;

  const storedAccess = localStorage.getItem('accessToken');
  const storedRefresh = localStorage.getItem('refreshToken');
  const storedUser = localStorage.getItem('user');

  if (storedAccess && storedRefresh && storedUser) {
    try {
      return {
        ...initialState,
        isLoading: false,
        isAuthenticated: true,
        accessToken: storedAccess,
        refreshToken: storedRefresh,
        user: JSON.parse(storedUser),
        roles: JSON.parse(storedUser).roles,
      };
    } catch {
      return initialState;
    }
  }
  return initialState;
}

interface AuthContextValue {
  state: AuthState;
  dispatch: React.Dispatch<AuthAction>;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshAccessToken: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(authReducer, undefined, initAuth);

  const persistAuth = (accessToken: string, refreshToken: string, user: UserResponse) => {
    localStorage.setItem('accessToken', accessToken);
    localStorage.setItem('refreshToken', refreshToken);
    localStorage.setItem('user', JSON.stringify(user));
  };

  const clearAuth = () => {
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');
  };

  const login = async (email: string, password: string) => {
    dispatch({ type: 'LOGIN_START' });
    try {
      const data = await authApi.login({ email, password });
      dispatch({ type: 'LOGIN_SUCCESS', payload: data });
      persistAuth(data.accessToken, data.refreshToken, data.user);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Error al iniciar sesión';
      dispatch({ type: 'LOGIN_ERROR', payload: message });
      throw err;
    }
  };

  const logout = async () => {
    try {
      await authApi.logout(state.refreshToken!);
    } catch {
      // Ignorar errores de logout
    } finally {
      dispatch({ type: 'LOGOUT' });
      clearAuth();
    }
  };

  const refreshAccessToken = async () => {
    try {
      const data = await authApi.refresh(state.refreshToken!);
      dispatch({ type: 'REFRESH_TOKEN', payload: data.accessToken });
      localStorage.setItem('accessToken', data.accessToken);
    } catch {
      dispatch({ type: 'LOGOUT' });
      clearAuth();
      throw new Error('Session expired');
    }
  };

  return (
    <AuthContext.Provider value={{ state, dispatch, login, logout, refreshAccessToken }}>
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