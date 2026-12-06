/**
 * Estados de reserva (valores exactos del backend)
 */
export type ReservationStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'SEATED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'NO_SHOW';

export const RESERVATION_STATUSES: ReservationStatus[] = [
  'PENDING',
  'CONFIRMED',
  'SEATED',
  'COMPLETED',
  'CANCELLED',
  'NO_SHOW',
];

export const RESERVATION_STATUS_LABELS: Record<ReservationStatus, string> = {
  PENDING: 'Pendiente',
  CONFIRMED: 'Confirmada',
  SEATED: 'Sentada',
  COMPLETED: 'Completada',
  CANCELLED: 'Cancelada',
  NO_SHOW: 'No se presentó',
};

export const RESERVATION_STATUS_DESCRIPTIONS: Record<ReservationStatus, string> = {
  PENDING: 'Reserva creada, pendiente confirmación',
  CONFIRMED: 'Reserva confirmada por el restaurante',
  SEATED: 'Cliente ya está en la mesa',
  COMPLETED: 'Servicio finalizado correctamente',
  CANCELLED: 'Reserva cancelada por cliente o restaurante',
  NO_SHOW: 'Cliente no llegó en el tiempo de cortesía',
};

export const RESERVATION_STATUS_COLORS: Record<ReservationStatus, { bg: string; text: string; border: string; dot: string }> = {
  PENDING: { bg: 'bg-warning/10', text: 'text-warning', border: 'border-warning/20', dot: 'bg-warning' },
  CONFIRMED: { bg: 'bg-primary/10', text: 'text-primary', border: 'border-primary/20', dot: 'bg-primary' },
  SEATED: { bg: 'bg-info/10', text: 'text-info', border: 'border-info/20', dot: 'bg-info' },
  COMPLETED: { bg: 'bg-success/10', text: 'text-success', border: 'border-success/20', dot: 'bg-success' },
  CANCELLED: { bg: 'bg-neutral/10', text: 'text-neutral', border: 'border-neutral/20', dot: 'bg-neutral' },
  NO_SHOW: { bg: 'bg-error/10', text: 'text-error', border: 'border-error/20', dot: 'bg-error' },
};

/**
 * Flujo de estados válido
 */
export const RESERVATION_STATUS_FLOW: Record<ReservationStatus, ReservationStatus[]> = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['SEATED', 'CANCELLED', 'NO_SHOW'],
  SEATED: ['COMPLETED', 'NO_SHOW'],
  COMPLETED: [],
  CANCELLED: [],
  NO_SHOW: [],
};

export function canTransitionReservationStatus(from: ReservationStatus, to: ReservationStatus): boolean {
  return RESERVATION_STATUS_FLOW[from]?.includes(to) ?? false;
}

export function isReservationActive(status: ReservationStatus): boolean {
  return ['PENDING', 'CONFIRMED', 'SEATED'].includes(status);
}

export function isReservationTerminal(status: ReservationStatus): boolean {
  return ['COMPLETED', 'CANCELLED', 'NO_SHOW'].includes(status);
}

export const RESERVATION_STATUS_PRIORITY: Record<ReservationStatus, number> = {
  PENDING: 1,
  CONFIRMED: 2,
  SEATED: 3,
  COMPLETED: 4,
  CANCELLED: 5,
  NO_SHOW: 6,
};