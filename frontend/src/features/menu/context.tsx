import { createContext, useContext, useReducer, type ReactNode } from 'react';

export interface DishFilters {
  categoryId?: number;
  q?: string;
  page: number;
  size: number;
}

export interface OrderItem {
  id: number;
  dishId: number;
  dishName: string;
  unitPrice: string;
  quantity: number;
  notes?: string;
}

interface MenuState {
  filters: DishFilters;
  customerOrder: OrderItem[];
}

type MenuAction =
  | { type: 'SET_FILTERS'; payload: Partial<DishFilters> }
  | { type: 'RESET_FILTERS' }
  | { type: 'ADD_TO_ORDER'; payload: OrderItem }
  | { type: 'UPDATE_ORDER_ITEM'; payload: { id: number; quantity: number } }
  | { type: 'REMOVE_FROM_ORDER'; payload: number }
  | { type: 'CLEAR_ORDER' };

const initialState: MenuState = {
  filters: { page: 0, size: 20 },
  customerOrder: [],
};

function menuReducer(state: MenuState, action: MenuAction): MenuState {
  switch (action.type) {
    case 'SET_FILTERS':
      return { ...state, filters: { ...state.filters, ...action.payload, page: 0 } };
    case 'RESET_FILTERS':
      return { ...state, filters: initialState.filters };
    case 'ADD_TO_ORDER':
      return { ...state, customerOrder: [...state.customerOrder, action.payload] };
    case 'UPDATE_ORDER_ITEM':
      return {
        ...state,
        customerOrder: state.customerOrder.map((item) =>
          item.id === action.payload.id ? { ...item, quantity: action.payload.quantity } : item
        ),
      };
    case 'REMOVE_FROM_ORDER':
      return { ...state, customerOrder: state.customerOrder.filter((i) => i.id !== action.payload) };
    case 'CLEAR_ORDER':
      return { ...state, customerOrder: [] };
    default:
      return state;
  }
}

interface MenuContextValue {
  state: MenuState;
  dispatch: React.Dispatch<MenuAction>;
}

const MenuContext = createContext<MenuContextValue | null>(null);

export function MenuProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(menuReducer, initialState);
  return <MenuContext.Provider value={{ state, dispatch }}>{children}</MenuContext.Provider>;
}

export function useMenuState<T>(selector: (state: MenuState) => T): T {
  const { state } = useContext(MenuContext)!;
  return selector(state);
}

export function useMenuDispatch() {
  return useContext(MenuContext)!.dispatch;
}