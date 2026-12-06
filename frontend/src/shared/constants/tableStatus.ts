/**
 * Estados de mesa (valores exactos del backend)
 */
export type TableStatus =
  | 'FREE'
  | 'OCCUPIED'
  | 'RESERVED'
  | 'NEEDS_CLEANING'
  | 'BLOCKED';

export const TABLE_STATUSES: TableStatus[] = [
  'FREE',
  'OCCUPIED',
  'RESERVED',
  'NEEDS_CLEANING',
  'BLOCKED',
];

export const TABLE_STATUS_LABELS: Record<TableStatus, string> = {
  FREE: 'Libre',
  OCCUPIED: 'Ocupada',
  RESERVED: 'Reservada',
  NEEDS_CLEANING: 'Pendiente limpieza',
  BLOCKED: 'Bloqueada',
};

export const TABLE_STATUS_DESCRIPTIONS: Record<TableStatus, string> = {
  FREE: 'Mesa disponible para nuevos clientes',
  OCCUPIED: 'Mesa con comanda activa',
  RESERVED: 'Mesa reservada para hora próxima',
  NEEDS_CLEANING: 'Mesa pendiente de limpieza tras uso',
  BLOCKED: 'Mesa fuera de servicio (mantenimiento, evento, etc.)',
};

export const TABLE_STATUS_COLORS: Record<TableStatus, { bg: string; text: string; border: string; dot: string }> = {
  FREE: { bg: 'bg-success/10', text: 'text-success', border: 'border-success/20', dot: 'bg-success' },
  OCCUPIED: { bg: 'bg-primary/10', text: 'text-primary', border: 'border-primary/20', dot: 'bg-primary' },
  RESERVED: { bg: 'bg-warning/10', text: 'text-warning', border: 'border-warning/20', dot: 'bg-warning' },
  NEEDS_CLEANING: { bg: 'bg-error/10', text: 'text-error', border: 'border-error/20', dot: 'bg-error' },
  BLOCKED: { bg: 'bg-neutral/10', text: 'text-neutral', border: 'border-neutral/20', dot: 'bg-neutral' },
};

/**
 * Estados de ocupación (derivados de TableStatus + occupancy info)
 */
export type TableOccupancy =
  | 'EMPTY'              // FREE sin reserva próxima
  | 'RESERVED_SOON'      // FREE con reserva en < 30 min
  | 'OCCUPIED'           // OCCUPIED con comanda activa
  | 'OCCUPIED_PAYING'    // OCCUPIED en READY_TO_PAY
  | 'NEEDS_CLEANING'     // NEEDS_CLEANING
  | 'BLOCKED';           // BLOCKED

export const TABLE_OCCUPANCY_LABELS: Record<TableOccupancy, string> = {
  EMPTY: 'Libre',
  RESERVED_SOON: 'Reserva pronto',
  OCCUPIED: 'Ocupada',
  OCCUPIED_PAYING: 'Pagando',
  NEEDS_CLEANING: 'Limpieza',
  BLOCKED: 'Bloqueada',
};

export const TABLE_OCCUPANCY_COLORS: Record<TableOccupancy, { bg: string; text: string; border: string; dot: string }> = {
  EMPTY: { bg: 'bg-success/10', text: 'text-success', border: 'border-success/20', dot: 'bg-success' },
  RESERVED_SOON: { bg: 'bg-warning/10', text: 'text-warning', border: 'border-warning/20', dot: 'bg-warning' },
  OCCUPIED: { bg: 'bg-primary/10', text: 'text-primary', border: 'border-primary/20', dot: 'bg-primary' },
  OCCUPIED_PAYING: { bg: 'bg-info/10', text: 'text-info', border: 'border-info/20', dot: 'bg-info' },
  NEEDS_CLEANING: { bg: 'bg-error/10', text: 'text-error', border: 'border-error/20', dot: 'bg-error' },
  BLOCKED: { bg: 'bg-neutral/10', text: 'text-neutral', border: 'border-neutral/20', dot: 'bg-neutral' },
};

/**
 * Deriva TableOccupancy desde TableStatus + info adicional
 */
export interface TableInfo {
  status: TableStatus;
  hasActiveOrder: boolean;
  orderStatus?: string; // OrderStatus
  hasUpcomingReservation: boolean;
  minutesUntilReservation?: number;
}

export function deriveTableOccupancy(table: TableInfo): TableOccupancy {
  switch (table.status) {
    case 'BLOCKED':
      return 'BLOCKED';
    case 'NEEDS_CLEANING':
      return 'NEEDS_CLEANING';
    case 'OCCUPIED':
      if (table.orderStatus === 'READY_TO_PAY') return 'OCCUPIED_PAYING';
      return 'OCCUPIED';
    case 'RESERVED':
      return 'RESERVED_SOON';
    case 'FREE':
      if (table.hasUpcomingReservation && (table.minutesUntilReservation ?? 60) <= 30) {
        return 'RESERVED_SOON';
      }
      return 'EMPTY';
    default:
      return 'EMPTY';
  }
}

/**
 * Verifica si la mesa está disponible para nueva comanda
 */
export function isTableAvailableForOrder(status: TableStatus): boolean {
  return status === 'FREE';
}

/**
 * Verifica si la mesa necesita atención (limpieza, pago pendiente)
 */
export function needsAttention(occupancy: TableOccupancy): boolean {
  return ['NEEDS_CLEANING', 'OCCUPIED_PAYING'].includes(occupancy);
}

/**
 * Prioridad visual para sorting (atención > ocupada > reservada > libre > bloqueada)
 */
export const TABLE_OCCUPANCY_PRIORITY: Record<TableOccupancy, number> = {
  NEEDS_CLEANING: 1,
  OCCUPIED_PAYING: 2,
  OCCUPIED: 3,
  RESERVED_SOON: 4,
  EMPTY: 5,
  BLOCKED: 6,
};