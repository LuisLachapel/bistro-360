/**
 * Roles del sistema (valores exactos que vienen en el JWT)
 * NO usan prefijo "ROLE_" - Spring Security lo agrega internamente
 */
export type AppRole = 'ADMIN' | 'MANAGER' | 'HOST' | 'WAITER';

export const ROLES: AppRole[] = ['ADMIN', 'MANAGER', 'HOST', 'WAITER'];

/**
 * Etiquetas para mostrar en UI
 */
export const ROLE_LABELS: Record<AppRole, string> = {
  ADMIN: 'Administrador',
  MANAGER: 'Gerente',
  HOST: 'Anfitrión',
  WAITER: 'Mesero',
};

/**
 * Descripciones para tooltips/ayuda
 */
export const ROLE_DESCRIPTIONS: Record<AppRole, string> = {
  ADMIN: 'Acceso total: configuración, usuarios, auditoría, reportes',
  MANAGER: 'Gestión operativa: reservas, mesas, menú, reportes, personal',
  HOST: 'Atención al cliente: reservas, mesas, recepción',
  WAITER: 'Servicio: comandas, mesas, cobro, ticket',
};

/**
 * Colores semánticos para badges/avatars (Tailwind classes)
 */
export const ROLE_COLORS: Record<AppRole, { bg: string; text: string; border: string; dot: string }> = {
  ADMIN: { bg: 'bg-error/10', text: 'text-error', border: 'border-error/20', dot: 'bg-error' },
  MANAGER: { bg: 'bg-warning/10', text: 'text-warning', border: 'border-warning/20', dot: 'bg-warning' },
  HOST: { bg: 'bg-success/10', text: 'text-success', border: 'border-success/20', dot: 'bg-success' },
  WAITER: { bg: 'bg-primary/10', text: 'text-primary', border: 'border-primary/20', dot: 'bg-primary' },
};

/**
 * Jerarquía de roles (mayor número = más permisos)
 */
export const ROLE_HIERARCHY: Record<AppRole, number> = {
  ADMIN: 100,
  MANAGER: 80,
  HOST: 60,
  WAITER: 40,
};

/**
 * Verifica si un rol tiene al menos el nivel requerido
 */
export function hasRoleLevel(userRole: AppRole, requiredRole: AppRole): boolean {
  return ROLE_HIERARCHY[userRole] >= ROLE_HIERARCHY[requiredRole];
}

/**
 * Verifica si el usuario tiene alguno de los roles permitidos
 */
export function hasAnyRole(userRoles: AppRole[], allowedRoles: AppRole[]): boolean {
  return userRoles.some(r => allowedRoles.includes(r));
}

/**
 * Obtiene el rol más alto de un array de roles
 */
export function getHighestRole(roles: AppRole[]): AppRole {
  return roles.reduce((highest, current) =>
    ROLE_HIERARCHY[current] > ROLE_HIERARCHY[highest] ? current : highest
  , roles[0] || 'WAITER');
}

/**
 * Rutas permitidas por rol (para navegación/menús)
 */
export const ROLE_ROUTES: Record<AppRole, string[]> = {
  ADMIN: [
    '/admin/dashboard',
    '/admin/reservations-planning',
    '/admin/operations-tables',
    '/admin/menu-recipes',
    '/admin/reports-sales',
    '/admin/admin-roles',
    '/admin/orders',
    '/admin/clients',
    '/admin/settings',
    '/admin/audit',
  ],
  MANAGER: [
    '/admin/dashboard',
    '/admin/reservations-planning',
    '/admin/operations-tables',
    '/admin/menu-recipes',
    '/admin/reports-sales',
    '/admin/orders',
    '/admin/clients',
    '/admin/settings',
  ],
  HOST: [
    '/staff/shift-reservations',
    '/staff/table-detail',
    '/staff/live-orders',
    '/staff/checkout',
    '/staff/ticket',
    '/staff/cash-register',
    '/staff/tables',
    '/staff/menu',
  ],
  WAITER: [
    '/staff/shift-reservations',
    '/staff/table-detail',
    '/staff/live-orders',
    '/staff/checkout',
    '/staff/ticket',
    '/staff/cash-register',
    '/staff/tables',
    '/staff/menu',
  ],
};

/**
 * Redirección post-login por rol principal
 */
export const ROLE_DEFAULT_REDIRECT: Record<AppRole, string> = {
  ADMIN: '/admin/dashboard',
  MANAGER: '/admin/dashboard',
  HOST: '/staff/shift-reservations',
  WAITER: '/staff/shift-reservations',
};