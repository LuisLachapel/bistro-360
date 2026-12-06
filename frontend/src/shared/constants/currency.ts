/**
 * Configuración de moneda (Peso Dominicano - DOP)
 */
export const CURRENCY = {
  code: 'DOP' as const,
  symbol: 'RD$',
  locale: 'es-DO',
  decimals: 2,
  // 1 peso = 100 centavos
  centsPerUnit: 100,
} as const;

export type CurrencyCode = typeof CURRENCY.code;

/**
 * Convierte pesos a centavos (para almacenar en BD)
 */
export function toCents(pesos: number): number {
  return Math.round(pesos * CURRENCY.centsPerUnit);
}

/**
 * Convierte centavos a pesos (para mostrar)
 */
export function toPesos(cents: number): number {
  return cents / CURRENCY.centsPerUnit;
}

/**
 * Formatea centavos como string con símbolo
 */
export function fmtCents(cents: number, options: { symbol?: boolean } = {}): string {
  const { symbol = true } = options;
  const pesos = toPesos(cents);
  return new Intl.NumberFormat(CURRENCY.locale, {
    style: 'currency',
    currency: CURRENCY.code,
    minimumFractionDigits: CURRENCY.decimals,
    maximumFractionDigits: CURRENCY.decimals,
    currencyDisplay: symbol ? 'symbol' : 'code',
  }).format(pesos);
}