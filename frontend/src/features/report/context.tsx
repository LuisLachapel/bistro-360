import { createContext, useContext, useReducer, type ReactNode } from 'react';

export interface ReportFilters {
  from?: string;
  to?: string;
  groupBy?: string;
}

interface ReportState {
  filters: ReportFilters;
}

type ReportAction =
  | { type: 'SET_FILTERS'; payload: Partial<ReportFilters> }
  | { type: 'RESET_FILTERS' };

const initialState: ReportState = {
  filters: {},
};

function reportReducer(state: ReportState, action: ReportAction): ReportState {
  switch (action.type) {
    case 'SET_FILTERS':
      return { ...state, filters: { ...state.filters, ...action.payload } };
    case 'RESET_FILTERS':
      return initialState;
    default:
      return state;
  }
}

interface ReportContextValue {
  state: ReportState;
  dispatch: React.Dispatch<ReportAction>;
}

const ReportContext = createContext<ReportContextValue | null>(null);

export function ReportProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(reportReducer, initialState);
  return <ReportContext.Provider value={{ state, dispatch }}>{children}</ReportContext.Provider>;
}

export function useReportState<T>(selector: (state: ReportState) => T): T {
  const { state } = useContext(ReportContext)!;
  return selector(state);
}

export function useReportDispatch() {
  return useContext(ReportContext)!.dispatch;
}