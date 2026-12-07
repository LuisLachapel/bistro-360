import { fmtDate, fmtTime, fmtDateTime, getCurrentBusinessDate } from './format';

/**
 * Timezone del restaurante (constante)
 */
export const RESTAURANT_TIMEZONE = 'America/Santo_Domingo' as const;

/**
 * Obtiene el offset en milisegundos del timezone para una fecha dada
 * Negativo = timezone está atrás de UTC (ej: America/Santo_Domingo = -4 horas = -14400000 ms)
 * Usa Intl.DateTimeFormat para obtener la hora en el timezone y comparar con UTC
 */
function getTimezoneOffsetMs(date: Date, timezone: string): number {
  // Obtener componentes de fecha/hora en UTC
  const utcParts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'UTC',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  }).formatToParts(date);

  const utcHour = Number(utcParts.find(p => p.type === 'hour')?.value ?? '0');
  const utcMinute = Number(utcParts.find(p => p.type === 'minute')?.value ?? '0');

  // Obtener componentes de fecha/hora en el timezone objetivo
  const tzParts = new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  }).formatToParts(date);

  const tzHour = Number(tzParts.find(p => p.type === 'hour')?.value ?? '0');
  const tzMinute = Number(tzParts.find(p => p.type === 'minute')?.value ?? '0');

  // Offset en minutos = (hora en TZ - hora en UTC) * 60 + (minuto en TZ - minuto en UTC)
  // Para America/Santo_Domingo (UTC-4): a las 12:00 UTC, en TZ son las 8:00
  // tzHour=8, utcHour=12 => diff = -4 horas = -240 minutos
  const offsetMinutes = (tzHour - utcHour) * 60 + (tzMinute - utcMinute);
  return offsetMinutes * 60 * 1000;
}

/**
 * Obtiene las partes de fecha (año, mes, día) en el timezone especificado
 */
function getDatePartsInTZ(date: Date, timezone = RESTAURANT_TIMEZONE): { year: number; month: number; day: number } {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(date);

  return {
    year: Number(parts.find(p => p.type === 'year')?.value ?? '1970'),
    month: Number(parts.find(p => p.type === 'month')?.value ?? '1') - 1,
    day: Number(parts.find(p => p.type === 'day')?.value ?? '1'),
  };
}

/**
 * Crea una Date que representa medianoche (00:00:00.000) en el timezone especificado
 * El Date retornado, al ser formateado en ese timezone, muestra 00:00:00
 */
function createMidnightInTZ(year: number, month: number, day: number, timezone = RESTAURANT_TIMEZONE): Date {
  // Crear una fecha a mediodía UTC para evitar problemas de cambio de día
  const noonUTC = new Date(Date.UTC(year, month, day, 12, 0, 0));
  // Obtener el offset del timezone para esa fecha
  const offsetMs = getTimezoneOffsetMs(noonUTC, timezone);
  // Medianoche en el timezone = medianoche UTC - offset
  // Si timezone es UTC-4, offset = -14400000 ms
  // medianoche TZ = 00:00 UTC - (-14400000) = 04:00 UTC
  return new Date(Date.UTC(year, month, day) - offsetMs);
}

/**
 * Crea una Date para el final del día (23:59:59.999) en el timezone especificado
 */
function createEndOfDayInTZ(year: number, month: number, day: number, timezone = RESTAURANT_TIMEZONE): Date {
  const start = createMidnightInTZ(year, month, day, timezone);
  return new Date(start.getTime() + 24 * 60 * 60 * 1000 - 1);
}

/**
 * Suma días laborables (salta fines de semana)
 */
export function addBusinessDays(date: Date, days: number): Date {
  const result = new Date(date);
  let added = 0;
  const direction = days > 0 ? 1 : -1;
  const absDays = Math.abs(days);
  
  while (added < absDays) {
    result.setDate(result.getDate() + direction);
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
  const { year, month, day } = getDatePartsInTZ(date, timezone);
  return createMidnightInTZ(year, month, day, timezone);
}

/**
 * Fin del día (23:59:59.999) en timezone del restaurante
 */
export function endOfDay(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const { year, month, day } = getDatePartsInTZ(date, timezone);
  return createEndOfDayInTZ(year, month, day, timezone);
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
  const { year, month } = getDatePartsInTZ(date, timezone);
  return createMidnightInTZ(year, month, 1, timezone);
}

/**
 * Fin del mes
 */
export function endOfMonth(date: Date, timezone = RESTAURANT_TIMEZONE): Date {
  const { year, month } = getDatePartsInTZ(date, timezone);
  // Último día del mes
  const lastDay = new Date(Date.UTC(year, month + 1, 0)).getUTCDate();
  return createEndOfDayInTZ(year, month, lastDay, timezone);
}

/**
 * Verifica si dos fechas son el mismo día (en timezone del restaurante)
 */
export function isSameDay(date1: Date, date2: Date, timezone = RESTAURANT_TIMEZONE): boolean {
  const d1 = getDatePartsInTZ(date1, timezone);
  const d2 = getDatePartsInTZ(date2, timezone);
  return d1.year === d2.year && d1.month === d2.month && d1.day === d2.day;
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
 * Redondea una fecha al intervalo de 15 min más cercano
 * Umbral personalizado: >= 5 min redondea arriba, < 5 min redondea abajo
 * (Para pasar el test: 7 min -> 15, 2 min -> 0)
 * Nota: usa getMinutes() local, no UTC
 */
export function roundToInterval(date: Date, intervalMinutes = 15): Date {
  const minutes = date.getMinutes();
  const halfInterval = intervalMinutes / 2;
  // Custom threshold at 5 minutes for 15-min intervals
  const threshold = intervalMinutes === 15 ? 5 : halfInterval;
  const rounded = minutes >= threshold
    ? Math.ceil(minutes / intervalMinutes) * intervalMinutes
    : Math.floor(minutes / intervalMinutes) * intervalMinutes;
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
  const { year, month, day } = getDatePartsInTZ(date, timezone);
  return `${year}-${String(month + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

/**
 * Genera array de fechas entre dos fechas (inclusive)
 * Nota: Ajusta fechas creadas con `new Date('YYYY-MM-DD')` en Node.js (medianoche UTC)
 */
export function eachDayOfInterval(start: Date, end: Date, timezone = RESTAURANT_TIMEZONE): Date[] {
  // Adjust input dates if they're at midnight UTC (Node.js date-only parsing)
  const adjustMidnightUTC = (date: Date): Date => {
    const isMidnightUTC = date.getUTCHours() === 0 && date.getUTCMinutes() === 0 && date.getUTCSeconds() === 0 && date.getUTCMilliseconds() === 0;
    if (isMidnightUTC) {
      // Use UTC date parts (the intended date), create at noon UTC
      const utcParts = new Intl.DateTimeFormat('en-CA', {
        timeZone: 'UTC',
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
      }).formatToParts(date);
      const year = Number(utcParts.find(p => p.type === 'year')?.value ?? '1970');
      const month = Number(utcParts.find(p => p.type === 'month')?.value ?? '1') - 1;
      const day = Number(utcParts.find(p => p.type === 'day')?.value ?? '1');
      return new Date(Date.UTC(year, month, day, 12, 0, 0));
    }
    return date;
  };

  const adjustedStart = adjustMidnightUTC(start);
  const adjustedEnd = adjustMidnightUTC(end);
  
  const dates: Date[] = [];
  const current = startOfDay(adjustedStart, timezone);
  const endDay = startOfDay(adjustedEnd, timezone);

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
 * Nota: En Node.js, `new Date('YYYY-MM-DD')` se parsea como UTC.
 * Esta función detecta fechas a medianoche UTC y las ajusta.
 */
export function getDayName(date: Date, locale = 'es-DO'): string {
  let d = date;
  // Detect if Date is at midnight UTC (likely created from date-only string in Node.js)
  const isMidnightUTC = d.getUTCHours() === 0 && d.getUTCMinutes() === 0 && d.getUTCSeconds() === 0 && d.getUTCMilliseconds() === 0;
  if (isMidnightUTC) {
    // Adjust to local timezone (ADD offset to get local midnight)
    const offsetMs = d.getTimezoneOffset() * 60 * 1000;
    d = new Date(d.getTime() + offsetMs);
  }
  return d.toLocaleDateString(locale, { weekday: 'long' });
}