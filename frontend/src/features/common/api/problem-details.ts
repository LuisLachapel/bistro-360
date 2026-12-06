export interface ProblemDetails {
  type: string;
  title: string;
  status: number;
  detail?: string;
  instance?: string;
  code: string;
  errors?: Record<string, string[]>;
}

export function isProblemDetails(error: unknown): error is ProblemDetails {
  return (
    typeof error === 'object' &&
    error !== null &&
    'code' in error &&
    'status' in error
  );
}

export function mapErrorCode(code: string): string {
  const messages: Record<string, string> = {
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
  return messages[code] || 'Algo salió mal. Inténtalo de nuevo.';
}