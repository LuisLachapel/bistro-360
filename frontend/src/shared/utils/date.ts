import { fmtDate, fmtTime, fmtDateTime, getCurrentBusinessDate } from './format';

/**
 * Timezone del restaurante (constante)
 */
export const RESTAURANT_TIMEZONE = 'America/Santo_Domingo' as const;

/**
 * Suma días laborables (salta fines de semana)
 */
export function addBusinessDays(date: Date, days: number): Date {
  const result = new Date(date);
  let added = 0;
  while (added < days) {
    result.setDate(result.getDate() + 1);
    const day = result.getDay();
    if (day !== 0 && day !== 6) added++; // 0=Domingo, 6=Sábado
  }
  return result;
}

/**
 * Resta días laborables
 */
export function subBusinessDays(date: Date, days: number): Date {
  return addBusinessDays(date, -days);
}

/**
 * Inicio del día (00:00:00.000) en timezone del restaurante
 */
export function startOfDay(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(date);

  const year = Number(parts.find(p => p.type === 'year')?.value);
  const month = Number(parts.find(p => p.type === 'month')?.value) - 1;
  const day = Number(parts.find(p => p.type === 'day')?.value);

  return new Date(Date.UTC(year, month, day));
}

/**
 * Fin del día (23:59:59.999) en timezone del restaurante
 */
export function endOfDay(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const start = startOfDay(date, timezone);
  return new Date(start.getTime() + 24 * 60 * 60 * 1000 - 1);
}

/**
 * Inicio de la semana (lunes) en timezone del restaurante
 */
export function startOfWeek(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const start = startOfDay(date, timezone);
  const day = start.getUTCDay(); // 0=Domingo
  const diff = day === 0 ? -6 : 1 - day; // Lunes = 1
  return new Date(start.getTime() + diff * 24 * 60 * 60 * 1000);
}

/**
 * Fin de la semana (domingo)
 */
export function endOfWeek(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const start = startOfWeek(date, timezone);
  return new Date(start.getTime() + 6 * 24 * 60 * 60 * 1000 + 24 * 60 * 60 * 1000 - 1);
}

/**
 * Inicio del mes
 */
export function startOfMonth(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
  }).formatToParts(date);

  const year = Number(parts.find(p => p.type === 'year')?.value);
  const month = Number(parts.find(p => p.type === 'month')?.value) - 1;

  return new Date(Date.UTC(year, month, 1));
}

/**
 * Fin del mes
 */
export function endOfMonth(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const start = startOfMonth(date, timezone);
  return new Date(Date.UTC(start.getUTCFullYear(), start.getUTCMonth() + 1, 0, 23, 59, 59, 999));
}

/**
 * Verifica si dos fechas son el mismo día (en timezone del restaurante)
 */
export function isSameDay(date1: Date, date2: Date, timezone = RESTAURANT_TIMEZONE): boolean {
  const d1 = new Intl.DateTimeFormat('en-CA', { timeZone: timezone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(date1);
  const d2 = new Intl.DateTimeFormat('en-CA', { timeZone: timezone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(date2);
  return d1 === d2;
}

/**
 * Verifica si una fecha es hoy (en timezone del restaurante)
 */
export function isToday(date: Date, timezone = RESTAURANT_TIMEZONE): boolean {
  return isSameDay(date, new Date(), timezone);
}

/**
 * Verifica si una fecha es mañana
 */
export function isTomorrow(date: Date, timezone = RESTAURANT_TIMEZONE): boolean {
  const tomorrow = new Date();
  tomorrow.setDate(tomorrow.getDate() + 1);
  return isSameDay(date, tomorrow, timezone);
}

/**
 * Verifica si una fecha es ayer
 */
export function isYesterday(date: Date, timezone = RESTAURANT_TIMEZONE): boolean {
  const yesterday = new Date();
  yesterday.setDate(yesterday.getDate() - 1);
  return isSameDay(date, yesterday, timezone);
}

/**
 * Diferencia en días entre dos fechas (ignorando hora)
 */
export function diffInDays(date1: Date, date2: Date, timezone = RESTAURANT_TIMEZONE): number {
  const d1 = startOfDay(date1, timezone).getTime();
  const d2 = startOfDay(date2, timezone).getTime();
  return Math.round((d1 - d2) / (24 * 60 * 60 * 1000));
}

/**
 * Diferencia en minutos entre dos fechas
 */
export function diffInMinutes(date1: Date, date2: Date): number {
  return Math.round((date1.getTime() - date2.getTime()) / (60 * 1000));
}

/**
 * Diferencia en horas entre dos fechas
 */
export function diffInHours(date1: Date, date2: Date): number {
  return Math.round((date1.getTime() - date2.getTime()) / (60 * 60 * 1000));
}

/**
 * Añade minutos a una fecha
 */
export function addMinutes(date: Date, minutes: number): Date {
  return new Date(date.getTime() + minutes * 60 * 1000);
}

/**
 * Resta minutos a una fecha
 */
export function subMinutes(date: Date, minutes: number): Date {
  return new Date(date.getTime() - minutes * 60 * 1000);
}

/**
 * Añade horas a una fecha
 */
export function addHours(date: Date, hours: number): Date {
  return new Date(date.getTime() + hours * 60 * 60 * 1000);
}

/**
 * Redondea una fecha al intervalo más cercano (ej: 15 min)
 */
export function roundToInterval(date: Date, intervalMinutes = 15): Date {
  const minutes = date.getMinutes();
  const rounded = Math.round(minutes / intervalMinutes) * intervalMinutes;
  const result = new Date(date);
  result.setMinutes(rounded, 0, 0);
  return result;
}

/**
 * Obtiene el rango de fechas para un selector de rango (ej: última semana, mes, etc.)
 */
export type DateRangePreset = 'today' | 'yesterday' | 'last7days' | 'last30days' | 'thisMonth' | 'lastMonth' | 'thisWeek' | 'lastWeek';

export function getDateRange(preset: DateRangePreset, timezone = RESTAURANT_TIMEZONE): { start: Date; end: Date } {
  const now = new Date();
  const todayStart = startOfDay(now, timezone);
  const todayEnd = endOfDay(now, timezone);

  switch (preset) {
    case 'today':
      return { start: todayStart, end: todayEnd };
    case 'yesterday': {
      const yesterday = new Date(todayStart.getTime() - 24 * 60 * 60 * 1000);
      return { start: yesterday, end: new Date(todayStart.getTime() - 1) };
    }
    case 'last7days': {
      const start = new Date(todayStart.getTime() - 6 * 24 * 60 * 60 * 1000);
      return { start, end: todayEnd };
    }
    case 'last30days': {
      const start = new Date(todayStart.getTime() - 29 * 24 * 60 * 60 * 1000);
      return { start, end: todayEnd };
    }
    case 'thisMonth':
      return { start: startOfMonth(now, timezone), end: todayEnd };
    case 'lastMonth': {
      const lastMonthStart = startOfMonth(new Date(todayStart.getFullYear(), todayStart.getMonth() - 1, 1), timezone);
      const lastMonthEnd = endOfMonth(lastMonthStart, timezone);
      return { start: lastMonthStart, end: lastMonthEnd };
    }
    case 'thisWeek':
      return { start: startOfWeek(now, timezone), end: todayEnd };
    case 'lastWeek': {
      const lastWeekStart = new Date(startOfWeek(now, timezone).getTime() - 7 * 24 * 60 * 60 * 1000);
      const lastWeekEnd = new Date(todayStart.getTime() - 1);
      return { start: lastWeekStart, end: lastWeekEnd };
    }
    default:
      return { start: todayStart, end: todayEnd };
  }
}

/**
 * Convierte business_date string (YYYY-MM-DD) a Date al mediodía (evita problemas de TZ)
 */
export function parseBusinessDate(businessDate: string): Date {
  const [year, month, day] = businessDate.split('-').map(Number);
  return new Date(Date.UTC(year, month - 1, day, 12, 0, 0));
}

/**
 * Convierte Date a business_date string (YYYY-MM-DD) en timezone del restaurante
 */
export function toBusinessDate(date: Date, timezone = RESTAURANT_TIMEZONE): string {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(date);

  const year = parts.find(p => p.type === 'year')?.value;
  const month = parts.find(p => p.type === 'month')?.value;
  const day = parts.find(p => p.type === 'day')?.value;

  return `${year}-${month}-${day}`;
}

/**
 * Genera array de fechas entre dos fechas (inclusive)
 */
export function eachDayOfInterval(start: Date, end: Date, timezone = RESTAURANT_TIMEZONE): Date[] {
  const dates: Date[] = [];
  const current = startOfDay(start, timezone);
  const endDay = startOfDay(end, timezone);

  while (current <= endDay) {
    dates.push(new Date(current));
    current.setDate(current.getDate() + 1);
  }
  return dates;
}

/**
 * Genera array de meses entre dos fechas
 */
export function eachMonthOfInterval(start: Date, end: Date, timezone = RESTAURANT_TIMEZONE): Date[] {
  const months: Date[] = [];
  const current = startOfMonth(start, timezone);
  const endMonth = startOfMonth(end, timezone);

  while (current <= endMonth) {
    months.push(new Date(current));
    current.setUTCMonth(current.getUTCMonth() + 1);
  }
  return months;
}

/**
 * Formatea rango de fechas para mostrar
 */
export function formatDateRange(start: Date, end: Date, timezone = RESTAURANT_TIMEZONE): string {
  if (isSameDay(start, end, timezone)) {
    return fmtDate(start, { timeZone: timezone });
  }
  return `${fmtDate(start, { timeZone: timezone })} - ${fmtDate(end, { timeZone: timezone })}`;
}

/**
 * Verifica si una fecha está en el pasado (antes de hoy)
 */
export function isPast(date: Date, timezone = RESTAURANT_TIMEZONE): boolean {
  return date < startOfDay(new Date(), timezone);
}

/**
 * Verifica si una fecha está en el futuro (después de hoy)
 */
export function isFuture(date: Date, timezone = RESTAURANT_TIMEZONE): boolean {
  return date > endOfDay(new Date(), timezone);
}

/**
 * Obtiene la edad a partir de fecha de nacimiento
 */
export function getAge(birthDate: Date, referenceDate = new Date()): number {
  let age = referenceDate.getFullYear() - birthDate.getFullYear();
  const monthDiff = referenceDate.getMonth() - birthDate.getMonth();
  if (monthDiff < 0 || (monthDiff === 0 && referenceDate.getDate() < birthDate.getDate())) {
    age--;
  }
  return age;
}

/**
 * Convierte ISO string a Date de forma segura
 */
export function safeParseISO(isoString: string): Date | null {
  const date = new Date(isoString);
  return isNaN(date.getTime()) ? null : date;
}

/**
 * Obtiene el nombre del mes en español
 */
export function getMonthName(date: Date, locale = 'es-DO'): string {
  return date.toLocaleDateString(locale, { month: 'long' });
}

/**
 * Obtiene el nombre del día de la semana en español
 */
export function getDayName(date: Date, locale = 'es-DO'): string {
  return date.toLocaleDateString(locale, { weekday: 'long' });
}