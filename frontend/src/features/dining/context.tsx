import { createContext, useContext, useReducer, type ReactNode } from 'react';

export interface TableFilters {
  zone?: string;
  status?: string;
}

interface DiningState {
  filters: TableFilters;
  activeZone: string;
}

type DiningAction =
  | { type: 'SET_FILTERS'; payload: Partial<TableFilters> }
  | { type: 'SET_ACTIVE_ZONE'; payload: string }
  | { type: 'RESET_FILTERS' };

const initialState: DiningState = {
  filters: {},
  activeZone: 'all',
};

function diningReducer(state: DiningState, action: DiningAction): DiningState {
  switch (action.type) {
    case 'SET_FILTERS':
      return { ...state, filters: { ...state.filters, ...action.payload } };
    case 'SET_ACTIVE_ZONE':
      return { ...state, activeZone: action.payload, filters: { ...state.filters, zone: action.payload } };
    case 'RESET_FILTERS':
      return initialState;
    default:
      return state;
  }
}

interface DiningContextValue {
  state: DiningState;
  dispatch: React.Dispatch<DiningAction>;
}

const DiningContext = createContext<DiningContextValue | null>(null);

export function DiningProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(diningReducer, initialState);
  return <DiningContext.Provider value={{ state, dispatch }}>{children}</DiningContext.Provider>;
}

export function useDiningState<T>(selector: (state: DiningState) => T): T {
  const { state } = useContext(DiningContext)!;
  return selector(state);
}

export function useDiningDispatch() {
  return useContext(DiningContext)!.dispatch;
}