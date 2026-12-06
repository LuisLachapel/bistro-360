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

export const ORDER_CHANNEL_COLORS: Record<OrderChannel, { bg: string; text: string; dot: string }> = {
  DINE_IN: { bg: 'bg-primary/10', text: 'text-primary', dot: 'bg-primary' },
  TAKEOUT: { bg: 'bg-warning/10', text: 'text-warning', dot: 'bg-warning' },
  DELIVERY: { bg: 'bg-info/10', text: 'text-info', dot: 'bg-info' },
};

/**
 * Canales de reserva (fuente)
 */
export type ReservationSource = 'WALK_IN' | 'PHONE' | 'WEB' | 'APP' | 'THIRD_PARTY';

export const RESERVATION_SOURCES: ReservationSource[] = [
  'WALK_IN',
  'PHONE',
  'WEB',
  'APP',
  'THIRD_PARTY',
];

export const RESERVATION_SOURCE_LABELS: Record<ReservationSource, string> = {
  WALK_IN: 'Walk-in',
  PHONE: 'Teléfono',
  WEB: 'Web',
  APP: 'App móvil',
  THIRD_PARTY: 'Terceros',
};

/**
 * Canales de pago
 */
export type PaymentMethod = 'CASH' | 'CARD' | 'TRANSFER' | 'MIXED' | 'VOUCHER';

export const PAYMENT_METHODS: PaymentMethod[] = ['CASH', 'CARD', 'TRANSFER', 'MIXED', 'VOUCHER'];

export const PAYMENT_METHOD_LABELS: Record<PaymentMethod, string> = {
  CASH: 'Efectivo',
  CARD: 'Tarjeta',
  TRANSFER: 'Transferencia',
  MIXED: 'Mixto',
  VOUCHER: 'Voucher',
};

export const PAYMENT_METHOD_ICONS: Record<PaymentMethod, string> = {
  CASH: 'attach_money',
  CARD: 'credit_card',
  TRANSFER: 'account_balance',
  MIXED: 'swap_horiz',
  VOUCHER: 'confirmation_number',
};