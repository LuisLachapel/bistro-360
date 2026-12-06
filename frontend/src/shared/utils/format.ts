import type { Currency } from '@/shared/constants/currency';

/**
 * Formatea un número como moneda DOP (Peso Dominicano)
 * @param amount - Cantidad en centavos (ej: 15000 = RD$150.00) o en pesos
 * @param options - Opciones de formateo
 * @returns String formateado (ej: "RD$ 150.00")
 */
export function fmtRD(
  amount: number,
  options: { inCents?: boolean; symbol?: boolean; compact?: boolean } = {}
): string {
  const { inCents = true, symbol = true, compact = false } = options;

  const value = inCents ? amount / 100 : amount;

  const formatter = new Intl.NumberFormat('es-DO', {
    style: 'currency',
    currency: 'DOP',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
    currencyDisplay: symbol ? 'symbol' : 'code',
    notation: compact ? 'compact' : 'standard',
    compactDisplay: 'short',
  });

  return formatter.format(value);
}

/**
 * Formatea una fecha como string local (es-DO)
 */
export function fmtDate(date: Date | string, options: Intl.DateTimeFormatOptions = {}): string {
  const d = typeof date === 'string' ? new Date(date) : date;
  return d.toLocaleDateString('es-DO', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    ...options,
  });
}

/**
 * Formatea una hora como string local (es-DO)
 */
export function fmtTime(date: Date | string, options: Intl.DateTimeFormatOptions = {}): string {
  const d = typeof date === 'string' ? new Date(date) : date;
  return d.toLocaleTimeString('es-DO', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
    ...options,
  });
}

/**
 * Formatea fecha y hora combinadas
 */
export function fmtDateTime(date: Date | string, options: Intl.DateTimeFormatOptions = {}): string {
  const d = typeof date === 'string' ? new Date(date) : date;
  return d.toLocaleDateString('es-DO', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
    ...options,
  });
}

/**
 * Formatea business_date (YYYY-MM-DD) para mostrar
 * La business_date es la fecha operativa del restaurante (cierra a las 4am)
 */
export function fmtBusinessDate(businessDate: string): string {
  // businessDate viene como YYYY-MM-DD
  const [year, month, day] = businessDate.split('-').map(Number);
  const date = new Date(year, month - 1, day);
  return date.toLocaleDateString('es-DO', {
    weekday: 'short',
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

/**
 * Obtiene la business_date actual según timezone del restaurante
 * El día operativa cierra a las 4:00 AM
 */
export function getCurrentBusinessDate(timezone = 'America/Santo_Domingo'): string {
  const now = new Date();
  const formatter = new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });

  const parts = formatter.formatToParts(now);
  const hour = Number(parts.find(p => p.type === 'hour')?.value ?? '0');

  // Si es antes de las 4am, pertenece al día anterior
  const date = hour < 4
    ? new Date(now.getTime() - 24 * 60 * 60 * 1000)
    : now;

  const dateParts = new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(date);

  const year = dateParts.find(p => p.type === 'year')?.value;
  const month = dateParts.find(p => p.type === 'month')?.value;
  const day = dateParts.find(p => p.type === 'day')?.value;

  return `${year}-${month}-${day}`;
}

/**
 * Parse ISO string a Date manejando zona horaria
 */
export function parseISODate(isoString: string): Date {
  return new Date(isoString);
}

/**
 * Formatea duración en minutos a formato legible
 */
export function fmtDuration(minutes: number): string {
  if (minutes < 60) return `${minutes} min`;
  const hours = Math.floor(minutes / 60);
  const mins = minutes % 60;
  return mins > 0 ? `${hours}h ${mins}min` : `${hours}h`;
}

/**
 * Formatea número con separadores de miles
 */
export function fmtNumber(num: number, decimals = 0): string {
  return new Intl.NumberFormat('es-DO', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  }).format(num);
}

/**
 * Formatea porcentaje
 */
export function fmtPercent(value: number, decimals = 1): string {
  return new Intl.NumberFormat('es-DO', {
    style: 'percent',
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  }).format(value / 100);
}