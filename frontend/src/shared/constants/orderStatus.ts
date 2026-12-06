/**
 * Estados de comanda (valores exactos del backend)
 */
export type OrderStatus =
  | 'OPEN'
  | 'IN_PROGRESS'
  | 'READY_TO_PAY'
  | 'CLOSED'
  | 'CANCELLED';

export const ORDER_STATUSES: OrderStatus[] = [
  'OPEN',
  'IN_PROGRESS',
  'READY_TO_PAY',
  'CLOSED',
  'CANCELLED',
];

export const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  OPEN: 'Abierta',
  IN_PROGRESS: 'En preparación',
  READY_TO_PAY: 'Lista para cobrar',
  CLOSED: 'Cerrada',
  CANCELLED: 'Cancelada',
};

export const ORDER_STATUS_DESCRIPTIONS: Record<OrderStatus, string> = {
  OPEN: 'Comanda creada, pendiente de items',
  IN_PROGRESS: 'Cocina preparando items',
  READY_TO_PAY: 'Todos los items listos, pendiente cobro',
  CLOSED: 'Comanda pagada y finalizada',
  CANCELLED: 'Comanda anulada',
};

export const ORDER_STATUS_COLORS: Record<OrderStatus, { bg: string; text: string; border: string; dot: string }> = {
  OPEN: { bg: 'bg-primary/10', text: 'text-primary', border: 'border-primary/20', dot: 'bg-primary' },
  IN_PROGRESS: { bg: 'bg-warning/10', text: 'text-warning', border: 'border-warning/20', dot: 'bg-warning' },
  READY_TO_PAY: { bg: 'bg-success/10', text: 'text-success', border: 'border-success/20', dot: 'bg-success' },
  CLOSED: { bg: 'bg-neutral/10', text: 'text-neutral', border: 'border-neutral/20', dot: 'bg-neutral' },
  CANCELLED: { bg: 'bg-error/10', text: 'text-error', border: 'border-error/20', dot: 'bg-error' },
};

/**
 * Canales de pedido
 */
export type OrderChannel = 'DINE_IN' | 'TAKEOUT' | 'DELIVERY';

export const ORDER_CHANNELS: OrderChannel[] = ['DINE_IN', 'TAKEOUT', 'DELIVERY'];

export const ORDER_CHANNEL_LABELS: Record<OrderChannel, string> = {
  DINE_IN: 'En local',
  TAKEOUT: 'Para llevar',
  DELIVERY: 'Delivery',
};

export const ORDER_CHANNEL_ICONS: Record<OrderChannel, string> = {
  DINE_IN: 'table_restaurant',
  TAKEOUT: 'shopping_bag',
  DELIVERY: 'delivery_dining',
};

/**
 * Flujo de estados válido (para validaciones UI)
 */
export const ORDER_STATUS_FLOW: Record<OrderStatus, OrderStatus[]> = {
  OPEN: ['IN_PROGRESS', 'CANCELLED'],
  IN_PROGRESS: ['READY_TO_PAY', 'CANCELLED'],
  READY_TO_PAY: ['CLOSED', 'CANCELLED'],
  CLOSED: [],
  CANCELLED: [],
};

/**
 * Verifica si una transición de estado es válida
 */
export function canTransitionOrderStatus(from: OrderStatus, to: OrderStatus): boolean {
  return ORDER_STATUS_FLOW[from]?.includes(to) ?? false;
}

/**
 * Verifica si la comanda puede ser editada (agregar/quitar items)
 */
export function isOrderEditable(status: OrderStatus): boolean {
  return status === 'OPEN' || status === 'IN_PROGRESS';
}

/**
 * Verifica si la comanda está en estado terminal
 */
export function isOrderTerminal(status: OrderStatus): boolean {
  return status === 'CLOSED' || status === 'CANCELLED';
}

/**
 * Orden de prioridad para sorting (activos primero)
 */
export const ORDER_STATUS_PRIORITY: Record<OrderStatus, number> = {
  OPEN: 1,
  IN_PROGRESS: 2,
  READY_TO_PAY: 3,
  CLOSED: 4,
  CANCELLED: 5,
};