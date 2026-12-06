import { createContext, useContext, useReducer, type ReactNode } from 'react';

export interface ReservationWizardState {
  currentStep: 1 | 2 | 3 | 4 | 5;
  partySize: number;
  date: string;
  startTime: string;
  endTime: string;
  allergies: string[];
  notes: string;
  fullName: string;
  email: string;
  phone: string;
  selectedZone: string;
  idempotencyKey: string;
}

type ReservationAction =
  | { type: 'SET_STEP'; payload: number }
  | { type: 'SET_PARTY_SIZE'; payload: number }
  | { type: 'SET_DATETIME'; payload: { date: string; startTime: string; endTime: string } }
  | { type: 'SET_ALLERGIES'; payload: string[] }
  | { type: 'SET_NOTES'; payload: string }
  | { type: 'SET_CONTACT'; payload: { fullName: string; email?: string; phone?: string } }
  | { type: 'SET_ZONE'; payload: string }
  | { type: 'RESET' }
  | { type: 'GENERATE_IDEMPOTENCY_KEY' };

const initialState: ReservationWizardState = {
  currentStep: 1,
  partySize: 1,
  date: '',
  startTime: '',
  endTime: '',
  allergies: [],
  notes: '',
  fullName: '',
  email: '',
  phone: '',
  selectedZone: '',
  idempotencyKey: '',
};

function reservationReducer(state: ReservationWizardState, action: ReservationAction): ReservationWizardState {
  switch (action.type) {
    case 'SET_STEP':
      return { ...state, currentStep: action.payload as ReservationWizardState['currentStep'] };
    case 'SET_PARTY_SIZE':
      return { ...state, partySize: action.payload };
    case 'SET_DATETIME':
      return { ...state, date: action.payload.date, startTime: action.payload.startTime, endTime: action.payload.endTime };
    case 'SET_ALLERGIES':
      return { ...state, allergies: action.payload };
    case 'SET_NOTES':
      return { ...state, notes: action.payload };
    case 'SET_CONTACT':
      return { ...state, fullName: action.payload.fullName, email: action.payload.email ?? '', phone: action.payload.phone ?? '' };
    case 'SET_ZONE':
      return { ...state, selectedZone: action.payload };
    case 'RESET':
      return { ...initialState, idempotencyKey: crypto.randomUUID() };
    case 'GENERATE_IDEMPOTENCY_KEY':
      return { ...state, idempotencyKey: crypto.randomUUID() };
    default:
      return state;
  }
}

interface ReservationContextValue {
  state: ReservationWizardState;
  dispatch: React.Dispatch<ReservationAction>;
  canProceed: (step: number) => boolean;
}

const ReservationContext = createContext<ReservationContextValue | null>(null);

export function ReservationProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(reservationReducer, initialState, () => ({
    ...initialState,
    idempotencyKey: crypto.randomUUID(),
  }));

  const canProceed = (step: number): boolean => {
    switch (step) {
      case 1:
        return state.partySize >= 1;
      case 2:
        return !!state.date && !!state.startTime;
      case 3:
        return state.allergies.length >= 0; // opcional
      case 4:
        return !!state.fullName && (!!state.email || !!state.phone);
      case 5:
        return true;
      default:
        return false;
    }
  };

  return (
    <ReservationContext.Provider value={{ state, dispatch, canProceed }}>
      {children}
    </ReservationContext.Provider>
  );
}

export function useReservationState<T>(selector: (state: ReservationWizardState) => T): T {
  const { state } = useContext(ReservationContext)!;
  return selector(state);
}

export function useReservationDispatch() {
  return useContext(ReservationContext)!.dispatch;
}