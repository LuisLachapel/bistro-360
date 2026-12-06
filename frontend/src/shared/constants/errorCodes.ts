/**
 * Códigos de error del backend (mapeo exacto a ProblemDetails.code)
 * Ver spec: api-layer §5.1.2 - 28 códigos
 */
export type ErrorCode =
  | 'VALIDATION_ERROR'
  | 'BUSINESS_RULE_VIOLATION'
  | 'UNAUTHORIZED'
  | 'INVALID_CREDENTIALS'
  | 'REFRESH_TOKEN_INVALID'
  | 'REFRESH_TOKEN_REUSED'
  | 'FORBIDDEN'
  | 'NOT_FOUND'
  | 'USER_NOT_FOUND'
  | 'METHOD_NOT_ALLOWED'
  | 'SETTINGS_NOT_FOUND'
  | 'CONFLICT'
  | 'USER_EMAIL_TAKEN'
  | 'USER_VERSION_CONFLICT'
  | 'USER_CONFLICT'
  | 'LAST_ADMIN_PROTECTED'
  | 'SETTINGS_VERSION_CONFLICT'
  | 'SETTINGS_CONFLICT'
  | 'SLOT_TAKEN'
  | 'TABLE_OCCUPIED'
  | 'ORDER_ALREADY_OPEN'
  | 'INVALID_STATE_TRANSITION'
  | 'IDEMPOTENCY_IN_PROGRESS'
  | 'IDEMPOTENCY_KEY_REUSED'
  | 'HOLD_EXPIRED'
  | 'OUT_OF_OPERATING_HOURS'
  | 'RATE_LIMITED'
  | 'INTERNAL_ERROR'
  | 'SERVICE_UNAVAILABLE';

export const ERROR_CODES: ErrorCode[] = [
  'VALIDATION_ERROR',
  'BUSINESS_RULE_VIOLATION',
  'UNAUTHORIZED',
  'INVALID_CREDENTIALS',
  'REFRESH_TOKEN_INVALID',
  'REFRESH_TOKEN_REUSED',
  'FORBIDDEN',
  'NOT_FOUND',
  'USER_NOT_FOUND',
  'METHOD_NOT_ALLOWED',
  'SETTINGS_NOT_FOUND',
  'CONFLICT',
  'USER_EMAIL_TAKEN',
  'USER_VERSION_CONFLICT',
  'USER_CONFLICT',
  'LAST_ADMIN_PROTECTED',
  'SETTINGS_VERSION_CONFLICT',
  'SETTINGS_CONFLICT',
  'SLOT_TAKEN',
  'TABLE_OCCUPIED',
  'ORDER_ALREADY_OPEN',
  'INVALID_STATE_TRANSITION',
  'IDEMPOTENCY_IN_PROGRESS',
  'IDEMPOTENCY_KEY_REUSED',
  'HOLD_EXPIRED',
  'OUT_OF_OPERATING_HOURS',
  'RATE_LIMITED',
  'INTERNAL_ERROR',
  'SERVICE_UNAVAILABLE',
];

/**
 * Mensajes amigables para mostrar al usuario
 */
export const ERROR_MESSAGES: Record<ErrorCode, string> = {
  VALIDATION_ERROR: 'Revisa los campos marcados',
  BUSINESS_RULE_VIOLATION: 'No se puede completar la acción',
  UNAUTHORIZED: 'Sesión expirada. Inicia sesión de nuevo',
  INVALID_CREDENTIALS: 'Email o contraseña incorrectos',
  REFRESH_TOKEN_INVALID: 'Sesión expirada. Inicia sesión de nuevo',
  REFRESH_TOKEN_REUSED: 'Sesión inválida. Inicia sesión de nuevo',
  FORBIDDEN: 'No tienes permisos para esta acción',
  NOT_FOUND: 'Recurso no encontrado',
  USER_NOT_FOUND: 'Usuario no encontrado',
  METHOD_NOT_ALLOWED: 'Método no permitido',
  SETTINGS_NOT_FOUND: 'Configuración no encontrada',
  CONFLICT: 'Conflicto de estado',
  USER_EMAIL_TAKEN: 'Email ya registrado',
  USER_VERSION_CONFLICT: 'Versión obsoleta. Recarga e inténtalo de nuevo',
  USER_CONFLICT: 'Conflicto al guardar usuario',
  LAST_ADMIN_PROTECTED: 'No se puede eliminar el último administrador',
  SETTINGS_VERSION_CONFLICT: 'Versión obsoleta. Recarga e inténtalo de nuevo',
  SETTINGS_CONFLICT: 'Conflicto al guardar configuración',
  SLOT_TAKEN: 'La mesa ya está reservada en ese horario',
  TABLE_OCCUPIED: 'La mesa tiene una ocupación activa',
  ORDER_ALREADY_OPEN: 'Ya existe una comanda abierta en esta mesa',
  INVALID_STATE_TRANSITION: 'Esta acción no es válida en el estado actual',
  IDEMPOTENCY_IN_PROGRESS: 'La solicitud ya se está procesando',
  IDEMPOTENCY_KEY_REUSED: 'Clave de idempotencia reutilizada con datos distintos',
  HOLD_EXPIRED: 'La reserva ha expirado',
  OUT_OF_OPERATING_HOURS: 'Fuera del horario de atención',
  RATE_LIMITED: 'Demasiadas peticiones. Espera un momento',
  INTERNAL_ERROR: 'Error interno. Inténtalo de nuevo',
  SERVICE_UNAVAILABLE: 'Servicio no disponible. Inténtalo más tarde',
};

/**
 * Severidad para logging/UI
 */
export type ErrorSeverity = 'error' | 'warning' | 'info';

export const ERROR_SEVERITY: Record<ErrorCode, ErrorSeverity> = {
  VALIDATION_ERROR: 'warning',
  BUSINESS_RULE_VIOLATION: 'warning',
  UNAUTHORIZED: 'error',
  INVALID_CREDENTIALS: 'warning',
  REFRESH_TOKEN_INVALID: 'error',
  REFRESH_TOKEN_REUSED: 'error',
  FORBIDDEN: 'error',
  NOT_FOUND: 'warning',
  USER_NOT_FOUND: 'warning',
  METHOD_NOT_ALLOWED: 'error',
  SETTINGS_NOT_FOUND: 'error',
  CONFLICT: 'warning',
  USER_EMAIL_TAKEN: 'warning',
  USER_VERSION_CONFLICT: 'warning',
  USER_CONFLICT: 'warning',
  LAST_ADMIN_PROTECTED: 'error',
  SETTINGS_VERSION_CONFLICT: 'warning',
  SETTINGS_CONFLICT: 'warning',
  SLOT_TAKEN: 'warning',
  TABLE_OCCUPIED: 'warning',
  ORDER_ALREADY_OPEN: 'warning',
  INVALID_STATE_TRANSITION: 'warning',
  IDEMPOTENCY_IN_PROGRESS: 'info',
  IDEMPOTENCY_KEY_REUSED: 'error',
  HOLD_EXPIRED: 'warning',
  OUT_OF_OPERATING_HOURS: 'warning',
  RATE_LIMITED: 'warning',
  INTERNAL_ERROR: 'error',
  SERVICE_UNAVAILABLE: 'error',
};

/**
 * Acciones sugeridas por código
 */
export const ERROR_ACTIONS: Record<ErrorCode, { label: string; action: 'retry' | 'login' | 'reload' | 'contact' | 'wait' }> = {
  VALIDATION_ERROR: { label: 'Corregir', action: 'retry' },
  BUSINESS_RULE_VIOLATION: { label: 'Entendido', action: 'retry' },
  UNAUTHORIZED: { label: 'Iniciar sesión', action: 'login' },
  INVALID_CREDENTIALS: { label: 'Reintentar', action: 'retry' },
  REFRESH_TOKEN_INVALID: { label: 'Iniciar sesión', action: 'login' },
  REFRESH_TOKEN_REUSED: { label: 'Iniciar sesión', action: 'login' },
  FORBIDDEN: { label: 'Contactar admin', action: 'contact' },
  NOT_FOUND: { label: 'Volver', action: 'retry' },
  USER_NOT_FOUND: { label: 'Verificar', action: 'retry' },
  METHOD_NOT_ALLOWED: { label: 'Recargar', action: 'reload' },
  SETTINGS_NOT_FOUND: { label: 'Contactar admin', action: 'contact' },
  CONFLICT: { label: 'Recargar', action: 'reload' },
  USER_EMAIL_TAKEN: { label: 'Usar otro email', action: 'retry' },
  USER_VERSION_CONFLICT: { label: 'Recargar', action: 'reload' },
  USER_CONFLICT: { label: 'Reintentar', action: 'retry' },
  LAST_ADMIN_PROTECTED: { label: 'Entendido', action: 'retry' },
  SETTINGS_VERSION_CONFLICT: { label: 'Recargar', action: 'reload' },
  SETTINGS_CONFLICT: { label: 'Reintentar', action: 'retry' },
  SLOT_TAKEN: { label: 'Otro horario', action: 'retry' },
  TABLE_OCCUPIED: { label: 'Otra mesa', action: 'retry' },
  ORDER_ALREADY_OPEN: { label: 'Ver comanda', action: 'retry' },
  INVALID_STATE_TRANSITION: { label: 'Entendido', action: 'retry' },
  IDEMPOTENCY_IN_PROGRESS: { label: 'Esperar', action: 'wait' },
  IDEMPOTENCY_KEY_REUSED: { label: 'Reintentar', action: 'retry' },
  HOLD_EXPIRED: { label: 'Nueva reserva', action: 'retry' },
  OUT_OF_OPERATING_HOURS: { label: 'Entendido', action: 'retry' },
  RATE_LIMITED: { label: 'Esperar', action: 'wait' },
  INTERNAL_ERROR: { label: 'Reintentar', action: 'retry' },
  SERVICE_UNAVAILABLE: { label: 'Reintentar luego', action: 'wait' },
};

/**
 * Obtiene mensaje amigable para un código
 */
export function getErrorMessage(code: ErrorCode): string {
  return ERROR_MESSAGES[code] ?? 'Algo salió mal. Inténtalo de nuevo.';
}

/**
 * Obtiene acción sugerida para un código
 */
export function getErrorAction(code: ErrorCode) {
  return ERROR_ACTIONS[code] ?? { label: 'Reintentar', action: 'retry' as const };
}