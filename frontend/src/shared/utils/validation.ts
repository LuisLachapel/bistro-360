import { z } from 'zod';

/**
 * Email válido (formato estándar)
 */
export const emailSchema = z
  .string()
  .min(1, 'Email es requerido')
  .max(254, 'Email demasiado largo')
  .trim()
  .toLowerCase()
  .email('Formato de email inválido');

/**
 * Contraseña segura (mínimo 8 chars, al menos 1 mayúscula, 1 minúscula, 1 número)
 */
export const passwordSchema = z
  .string()
  .min(8, 'Mínimo 8 caracteres')
  .max(100, 'Máximo 100 caracteres')
  .regex(/[A-Z]/, 'Debe contener al menos una mayúscula')
  .regex(/[a-z]/, 'Debe contener al menos una minúscula')
  .regex(/[0-9]/, 'Debe contener al menos un número');

/**
 * Contraseña para login (solo longitud, sin reglas de complejidad)
 */
export const loginPasswordSchema = z
  .string()
  .min(1, 'Contraseña requerida')
  .max(100, 'Máximo 100 caracteres');

/**
 * Dinero en centavos (entero positivo)
 */
export const moneyCentsSchema = z
  .number()
  .int('Debe ser un número entero (centavos)')
  .min(0, 'No puede ser negativo')
  .max(999999999, 'Monto demasiado grande');

/**
 * Dinero en pesos (string decimal, ej: "150.50" o "150") - admite enteros o exactamente 2 decimales
 */
export const moneyPesosSchema = z
  .string()
  .regex(/^\d+(\.\d{2})?$/, 'Formato inválido (ej: 150.50 o 150)')
  .transform((val) => Math.round(parseFloat(val) * 100))
  .refine((cents) => cents >= 0 && cents <= 999999999, 'Monto fuera de rango');

/**
 * Teléfono República Dominicana (formato: 809-XXX-XXXX, 829-XXX-XXXX, 849-XXX-XXXX)
 */
export const phoneDOSchema = z
  .string()
  .regex(
    /^(?:\+?1[\s-]?)?(?:809|829|849)[\s-]?\d{3}[\s-]?\d{4}$/,
    'Formato: 809-XXX-XXXX, 829-XXX-XXXX o 849-XXX-XXXX'
  )
  .transform((val) => val.replace(/[\s\-+]/g, ''));

/**
 * Teléfono opcional (vacío o válido)
 */
export const optionalPhoneDOSchema = z
  .string()
  .optional()
  .transform((val) => {
    if (!val) return val;
    return val.replace(/[\s\-+]/g, '');
  })
  .refine((val) => !val || phoneDOSchema.safeParse(val).success, {
    message: 'Formato: 809-XXX-XXXX, 829-XXX-XXXX o 849-XXX-XXXX',
  });

/**
 * Clave de idempotencia (UUID v4)
 */
export const idempotencyKeySchema = z
  .string()
  .uuid('Debe ser un UUID válido');

/**
 * Fecha de negocio (YYYY-MM-DD)
 */
export const businessDateSchema = z
  .string()
  .regex(/^\d{4}-\d{2}-\d{2}$/, 'Formato: YYYY-MM-DD')
  .refine((date) => {
    const [year, month, day] = date.split('-').map(Number);
    // Validar rango de mes y día
    if (month < 1 || month > 12) return false;
    if (day < 1 || day > 31) return false;
    // Validar días por mes (manejar años bisiestos)
    const daysInMonth = new Date(year, month, 0).getDate();
    if (day > daysInMonth) return false;
    // Verificar que la fecha no se auto-corrija (ej: 2024-13-01 -> 2025-01-01)
    const d = new Date(date + 'T00:00:00');
    return d.getFullYear() === year && d.getMonth() + 1 === month && d.getDate() === day;
  }, 'Fecha inválida');

/**
 * Hora (HH:MM en 24h)
 */
export const timeSchema = z
  .string()
  .regex(/^([01]\d|2[0-3]):([0-5]\d)$/, 'Formato: HH:MM (24h)');

/**
 * UUID v4
 */
export const uuidSchema = z.string().uuid('ID inválido');

/**
 * String no vacío (trim + min 1)
 */
export const nonEmptyStringSchema = z
  .string()
  .trim()
  .min(1, 'Campo requerido');

/**
 * String con longitud máxima
 */
export const maxLengthStringSchema = (max: number, fieldName = 'Campo') =>
  z.string().max(max, `${fieldName} máximo ${max} caracteres`);

/**
 * Paginación
 */
export const paginationSchema = z.object({
  page: z.coerce.number().int().min(0).default(0),
  size: z.coerce.number().int().min(1).max(100).default(20),
});

export type PaginationParams = z.infer<typeof paginationSchema>;

/**
 * Filtros de búsqueda genéricos
 */
export const searchFiltersSchema = z.object({
  q: z.string().trim().optional(),
  page: z.coerce.number().int().min(0).default(0),
  size: z.coerce.number().int().min(1).max(100).default(20),
});

export type SearchFilters = z.infer<typeof searchFiltersSchema>;

/**
 * Schema para login
 */
export const loginSchema = z.object({
  email: emailSchema,
  password: loginPasswordSchema,
});

export type LoginFormData = z.infer<typeof loginSchema>;

/**
 * Schema para crear reserva (paso 1: partySize)
 */
export const reservationStep1Schema = z.object({
  partySize: z.coerce.number().int().min(1, 'Mínimo 1 persona').max(20, 'Máximo 20 personas'),
});

/**
 * Schema para crear reserva (paso 2: fecha/hora)
 */
export const reservationStep2Schema = z.object({
  date: businessDateSchema,
  startTime: timeSchema,
  endTime: timeSchema.optional(),
}).refine((data) => data.startTime < (data.endTime ?? '23:59'), {
  message: 'Hora de fin debe ser posterior a hora de inicio',
  path: ['endTime'],
});

/**
 * Schema para crear reserva (paso 3: alergias - opcional)
 */
export const reservationStep3Schema = z.object({
  allergies: z.array(z.string().trim()).optional(),
  notes: z.string().max(500, 'Máximo 500 caracteres').optional(),
});

/**
 * Schema para crear reserva (paso 4: contacto)
 */
export const reservationStep4Schema = z.object({
  fullName: nonEmptyStringSchema.max(100, 'Máximo 100 caracteres'),
  email: emailSchema.optional(),
  phone: optionalPhoneDOSchema,
}).refine((data) => data.email || data.phone, {
  message: 'Debe proporcionar email o teléfono',
  path: ['phone'],
});

/**
 * Schema para crear reserva (paso 5: zona - opcional)
 */
export const reservationStep5Schema = z.object({
  selectedZone: z.string().optional(),
});

/**
 * Schema completo de reserva (wizard)
 */
export const createReservationSchema = z.object({
  partySize: z.coerce.number().int().min(1).max(20),
  date: businessDateSchema,
  startTime: timeSchema,
  endTime: timeSchema.optional(),
  allergies: z.array(z.string().trim()).optional(),
  notes: z.string().max(500).optional(),
  fullName: nonEmptyStringSchema.max(100),
  email: emailSchema.optional(),
  phone: optionalPhoneDOSchema,
  selectedZone: z.string().optional(),
}).refine((data) => data.email || data.phone, {
  message: 'Debe proporcionar email o teléfono',
  path: ['phone'],
}).refine((data) => {
  // Rechazar fechas pasadas
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const reservationDate = new Date(data.date + 'T00:00:00');
  return reservationDate >= today;
}, {
  message: 'La fecha no puede ser anterior a hoy',
  path: ['date'],
}).refine((data) => {
  // endTime debe ser posterior a startTime
  if (!data.endTime) return true;
  return data.startTime < data.endTime;
}, {
  message: 'Hora de fin debe ser posterior a hora de inicio',
  path: ['endTime'],
});

export type CreateReservationData = z.infer<typeof createReservationSchema>;

/**
 * Schema para lookup de reserva
 */
export const lookupReservationSchema = z.object({
  code: z.string().min(6, 'Código de 6 caracteres').max(12),
  email: emailSchema.optional(),
  phone: optionalPhoneDOSchema,
}).refine((data) => data.email || data.phone, {
  message: 'Debe proporcionar email o teléfono',
  path: ['phone'],
});

/**
 * Schema para crear categoría (admin)
 */
export const createCategorySchema = z.object({
  name: nonEmptyStringSchema.max(50, 'Máximo 50 caracteres'),
  slug: z.string().regex(/^[a-z0-9-]+$/, 'Solo minúsculas, números y guiones').max(50),
  description: z.string().max(200).optional(),
  displayOrder: z.coerce.number().int().min(0).default(0),
});

/**
 * Schema para actualizar categoría (admin)
 */
export const updateCategorySchema = createCategorySchema.partial().extend({
  version: z.coerce.number().int().min(1, 'Versión requerida'),
});

/**
 * Precio de plato (string decimal, ej: "150.50") - para API, sin transformar a centavos
 */
export const dishPriceSchema = z
  .string()
  .regex(/^\d+\.\d{2}$/, 'Formato inválido (ej: 150.00)');

/**
 * Schema para crear plato (admin)
 */
export const createDishSchema = z.object({
  categoryId: z.coerce.number().int().min(1, 'Categoría requerida'),
  name: nonEmptyStringSchema.max(100),
  description: z.string().max(500).optional(),
  price: dishPriceSchema,
  imageUrl: z.string().url('URL inválida').optional().or(z.literal('')),
  available: z.boolean().default(true),
});

/**
 * Schema para actualizar plato (admin)
 */
export const updateDishSchema = createDishSchema.partial().extend({
  version: z.coerce.number().int().min(1, 'Versión requerida'),
});

/**
 * Schema para crear usuario (admin)
 */
export const createUserSchema = z.object({
  email: emailSchema,
  fullName: nonEmptyStringSchema.max(100),
  password: passwordSchema,
  roles: z.array(z.enum(['ADMIN', 'MANAGER', 'HOST', 'WAITER'])).min(1, 'Al menos un rol'),
});

/**
 * Schema para actualizar usuario (admin)
 */
export const updateUserSchema = z.object({
  fullName: nonEmptyStringSchema.max(100).optional(),
  email: emailSchema.optional(),
  roles: z.array(z.enum(['ADMIN', 'MANAGER', 'HOST', 'WAITER'])).min(1).optional(),
  enabled: z.boolean().optional(),
  version: z.coerce.number().int().min(1, 'Versión requerida'),
});

/**
 * Schema para cambiar contraseña
 */
export const changePasswordSchema = z.object({
  currentPassword: z.string().min(1, 'Contraseña actual requerida'),
  newPassword: passwordSchema,
  confirmPassword: z.string(),
}).refine((data) => data.newPassword === data.confirmPassword, {
  message: 'Las contraseñas no coinciden',
  path: ['confirmPassword'],
});

/**
 * Helpers para combinar schemas
 */
export function createOptionalSchema<T extends z.ZodTypeAny>(schema: T) {
  return schema.optional().nullable();
}

export function createArraySchema<T extends z.ZodTypeAny>(schema: T, min = 0, max = 100) {
  return z.array(schema).min(min, `Mínimo ${min} elementos`).max(max, `Máximo ${max} elementos`);
}

/**
 * Transforma string "on"/"off" a boolean (para checkboxes)
 */
export const checkboxBooleanSchema = z
  .union([z.boolean(), z.string()])
  .transform((val) => val === true || val === 'on' || val === 'true' || val === '1');

/**
 * Enum genérico para Zod
 */
export function enumSchema<T extends string>(values: readonly T[], fieldName = 'Campo') {
  return z.enum(values, {
    errorMap: () => ({ message: `${fieldName} debe ser uno de: ${values.join(', ')}` }),
  });
}