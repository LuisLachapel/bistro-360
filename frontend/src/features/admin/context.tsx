import { createContext, useContext, useReducer, type ReactNode } from 'react';

export interface AdminFilters {
  q?: string;
  enabled?: boolean;
  role?: string;
  page: number;
  size: number;
}

interface AdminState {
  userFilters: AdminFilters;
}

type AdminAction =
  | { type: 'SET_USER_FILTERS'; payload: Partial<AdminFilters> }
  | { type: 'RESET_USER_FILTERS' };

const initialState: AdminState = {
  userFilters: { page: 0, size: 20 },
};

function adminReducer(state: AdminState, action: AdminAction): AdminState {
  switch (action.type) {
    case 'SET_USER_FILTERS':
      return { ...state, userFilters: { ...state.userFilters, ...action.payload, page: 0 } };
    case 'RESET_USER_FILTERS':
      return { ...state, userFilters: initialState.userFilters };
    default:
      return state;
  }
}

interface AdminContextValue {
  state: AdminState;
  dispatch: React.Dispatch<AdminAction>;
}

const AdminContext = createContext<AdminContextValue | null>(null);

export function AdminProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(adminReducer, initialState);
  return <AdminContext.Provider value={{ state, dispatch }}>{children}</AdminContext.Provider>;
}

export function useAdminState<T>(selector: (state: AdminState) => T): T {
  const { state } = useContext(AdminContext)!;
  return selector(state);
}

export function useAdminDispatch() {
  return useContext(AdminContext)!.dispatch;
}