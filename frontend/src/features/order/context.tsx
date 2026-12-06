import { createContext, useContext, useReducer, type ReactNode } from 'react';

export interface OrderFilters {
  status?: string;
  channel?: string;
  tableId?: number;
  businessDate?: string;
  page: number;
  size: number;
}

interface OrderState {
  filters: OrderFilters;
  activeOrderId: number | null;
}

type OrderAction =
  | { type: 'SET_FILTERS'; payload: Partial<OrderFilters> }
  | { type: 'SET_ACTIVE_ORDER'; payload: number | null }
  | { type: 'RESET_FILTERS' };

const initialState: OrderState = {
  filters: { page: 0, size: 20 },
  activeOrderId: null,
};

function orderReducer(state: OrderState, action: OrderAction): OrderState {
  switch (action.type) {
    case 'SET_FILTERS':
      return { ...state, filters: { ...state.filters, ...action.payload, page: 0 } };
    case 'SET_ACTIVE_ORDER':
      return { ...state, activeOrderId: action.payload };
    case 'RESET_FILTERS':
      return { ...state, filters: initialState.filters };
    default:
      return state;
  }
}

interface OrderContextValue {
  state: OrderState;
  dispatch: React.Dispatch<OrderAction>;
}

const OrderContext = createContext<OrderContextValue | null>(null);

export function OrderProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(orderReducer, initialState);
  return <OrderContext.Provider value={{ state, dispatch }}>{children}</OrderContext.Provider>;
}

export function useOrderState<T>(selector: (state: OrderState) => T): T {
  const { state } = useContext(OrderContext)!;
  return selector(state);
}

export function useOrderDispatch() {
  return useContext(OrderContext)!.dispatch;
}