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

  if (symbol) {
    // Custom formatting to match expected "RD$ 150.00" format (with space)
    const formatter = new Intl.NumberFormat('es-DO', {
      style: 'currency',
      currency: 'DOP',
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
      currencyDisplay: 'symbol',
      notation: compact ? 'compact' : 'standard',
      compactDisplay: 'short',
    });
    // Add space between symbol and amount
    return formatter.format(value).replace('RD$', 'RD$ ');
  } else {
    // No symbol - format as plain number with es-DO locale
    const formatter = new Intl.NumberFormat('es-DO', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    });
    return formatter.format(value);
  }
}

/**
 * Formatea una fecha como string local (es-DO)
 * Si se pasa string YYYY-MM-DD, se interpreta como fecha local (sin timezone)
 * Nota: En Node.js, `new Date('YYYY-MM-DD')` se parsea como UTC, no como local.
 * Esta función detecta fechas a medianoche UTC y las ajusta para el timezone objetivo.
 */
export function fmtDate(date: Date | string, options: Intl.DateTimeFormatOptions = {}): string {
  let d: Date;
  const targetTimeZone = options.timeZone;
  
  if (typeof date === 'string') {
    // Parse YYYY-MM-DD as local date (not UTC)
    if (/^\d{4}-\d{2}-\d{2}$/.test(date)) {
      const [year, month, day] = date.split('-').map(Number);
      d = new Date(year, month - 1, day);
    } else {
      d = new Date(date);
    }
  } else {
    d = date;
    // Detect if Date is at midnight UTC (likely created from date-only string in Node.js)
    // In Node.js, `new Date('2024-12-15')` creates 2024-12-15T00:00:00.000Z
    // We want to treat this as the same date in the target timezone
    const isMidnightUTC = d.getUTCHours() === 0 && d.getUTCMinutes() === 0 && d.getUTCSeconds() === 0 && d.getUTCMilliseconds() === 0;
    if (isMidnightUTC) {
      // Get UTC date parts (the intended date)
      const utcParts = new Intl.DateTimeFormat('en-CA', {
        timeZone: 'UTC',
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
      }).formatToParts(d);
      const year = Number(utcParts.find(p => p.type === 'year')?.value ?? '1970');
      const month = Number(utcParts.find(p => p.type === 'month')?.value ?? '1') - 1;
      const day = Number(utcParts.find(p => p.type === 'day')?.value ?? '1');
      
      if (targetTimeZone) {
        // For specific timezone, create Date at midnight in that timezone
        // Midnight in target timezone = noon UTC for that date (avoids boundary issues)
        d = new Date(Date.UTC(year, month, day, 12, 0, 0));
      } else {
        // For local formatting, adjust by system timezone offset (ADD offset to get local midnight)
        const offsetMs = d.getTimezoneOffset() * 60 * 1000;
        d = new Date(d.getTime() + offsetMs);
      }
    }
  }
  
  // If timeZone option is provided, use it; otherwise use local timezone
  const formatOptions: Intl.DateTimeFormatOptions = {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    ...options,
  };
  // Remove timeZone if not provided to use local timezone
  if (!options.timeZone) {
    delete (formatOptions as any).timeZone;
  }
  return d.toLocaleDateString('es-DO', formatOptions);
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
 * Si se pasa string YYYY-MM-DD, se interpreta en timezone local
 */
export function fmtDateTime(date: Date | string, options: Intl.DateTimeFormatOptions = {}): string {
  let d: Date;
  if (typeof date === 'string') {
    if (/^\d{4}-\d{2}-\d{2}$/.test(date)) {
      const [year, month, day] = date.split('-').map(Number);
      d = new Date(year, month - 1, day);
    } else {
      d = new Date(date);
    }
  } else {
    d = date;
  }
  const formatted = d.toLocaleString('es-DO', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
    ...options,
  });
  // Replace comma with space for expected format
  return formatted.replace(', ', ' ');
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
 * Formatea número con separadores de miles (formato es-DO: punto para miles, coma para decimales)
 */
export function fmtNumber(num: number, decimals = 0): string {
  // es-DO usa punto como separador de miles y coma como decimal
  const parts = num.toFixed(decimals).split('.');
  const integerPart = parts[0].replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  if (decimals > 0 && parts[1]) {
    return `${integerPart},${parts[1]}`;
  }
  return integerPart;
}

/**
 * Formatea porcentaje (formato es-DO: coma para decimales)
 */
export function fmtPercent(value: number, decimals = 1): string {
  const formatted = fmtNumber(value, decimals);
  return `${formatted}%`;
}