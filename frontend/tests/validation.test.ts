import { describe, it, expect } from 'vitest';
import {
  emailSchema,
  passwordSchema,
  loginPasswordSchema,
  moneyCentsSchema,
  moneyPesosSchema,
  phoneDOSchema,
  optionalPhoneDOSchema,
  idempotencyKeySchema,
  businessDateSchema,
  timeSchema,
  loginSchema,
  createReservationSchema,
  lookupReservationSchema,
  createCategorySchema,
  createDishSchema,
  createUserSchema,
  changePasswordSchema,
} from '@/shared/utils/validation';

describe('validation schemas', () => {
  describe('emailSchema', () => {
    it('accepts valid emails', () => {
      expect(emailSchema.parse('test@example.com')).toBe('test@example.com');
      expect(emailSchema.parse('TEST@EXAMPLE.COM')).toBe('test@example.com');
      expect(emailSchema.parse('  user@domain.org  ')).toBe('user@domain.org');
    });

    it('rejects invalid emails', () => {
      expect(() => emailSchema.parse('invalid')).toThrow();
      expect(() => emailSchema.parse('@domain.com')).toThrow();
      expect(() => emailSchema.parse('user@')).toThrow();
      expect(() => emailSchema.parse('')).toThrow();
    });
  });

  describe('passwordSchema', () => {
    it('accepts strong passwords', () => {
      expect(passwordSchema.parse('Password123')).toBe('Password123');
      expect(passwordSchema.parse('SecurePass1')).toBe('SecurePass1');
    });

    it('rejects weak passwords', () => {
      expect(() => passwordSchema.parse('password')).toThrow(); // no uppercase, no number
      expect(() => passwordSchema.parse('PASSWORD1')).toThrow(); // no lowercase
      expect(() => passwordSchema.parse('Password')).toThrow(); // no number
      expect(() => passwordSchema.parse('Pass1')).toThrow(); // too short
    });
  });

  describe('loginPasswordSchema', () => {
    it('accepts any non-empty string', () => {
      expect(loginPasswordSchema.parse('anything')).toBe('anything');
    });

    it('rejects empty', () => {
      expect(() => loginPasswordSchema.parse('')).toThrow();
    });
  });

  describe('moneyCentsSchema', () => {
    it('accepts valid cent values', () => {
      expect(moneyCentsSchema.parse(0)).toBe(0);
      expect(moneyCentsSchema.parse(15000)).toBe(15000);
    });

    it('rejects invalid values', () => {
      expect(() => moneyCentsSchema.parse(-1)).toThrow();
      expect(() => moneyCentsSchema.parse(1.5)).toThrow(); // not integer
      expect(() => moneyCentsSchema.parse(1_000_000_000)).toThrow(); // too large
    });
  });

  describe('moneyPesosSchema', () => {
    it('converts string pesos to cents', () => {
      expect(moneyPesosSchema.parse('150.00')).toBe(15000);
      expect(moneyPesosSchema.parse('150.50')).toBe(15050);
      expect(moneyPesosSchema.parse('0')).toBe(0);
      expect(moneyPesosSchema.parse('150')).toBe(15000); // integers allowed
    });

    it('rejects invalid formats', () => {
      expect(() => moneyPesosSchema.parse('150.1')).toThrow(); // 1 decimal
      expect(() => moneyPesosSchema.parse('150.123')).toThrow(); // 3 decimals
      expect(() => moneyPesosSchema.parse('abc')).toThrow();
      expect(() => moneyPesosSchema.parse('-10.00')).toThrow();
    });
  });

  describe('phoneDOSchema', () => {
    it('accepts valid Dominican phone formats', () => {
      expect(phoneDOSchema.parse('809-555-1234')).toBe('8095551234');
      expect(phoneDOSchema.parse('829-555-1234')).toBe('8295551234');
      expect(phoneDOSchema.parse('849-555-1234')).toBe('8495551234');
      expect(phoneDOSchema.parse('1-809-555-1234')).toBe('18095551234');
      expect(phoneDOSchema.parse('809 555 1234')).toBe('8095551234');
    });

    it('rejects invalid formats', () => {
      expect(() => phoneDOSchema.parse('809-555-123')).toThrow(); // too short
      expect(() => phoneDOSchema.parse('819-555-1234')).toThrow(); // invalid prefix
      expect(() => phoneDOSchema.parse('555-1234')).toThrow(); // missing prefix
    });
  });

  describe('optionalPhoneDOSchema', () => {
    it('accepts undefined/empty', () => {
      expect(optionalPhoneDOSchema.parse(undefined)).toBeUndefined();
      expect(optionalPhoneDOSchema.parse('')).toBe('');
    });

    it('validates when provided', () => {
      expect(optionalPhoneDOSchema.parse('809-555-1234')).toBe('8095551234');
      expect(() => optionalPhoneDOSchema.parse('invalid')).toThrow();
    });
  });

  describe('idempotencyKeySchema', () => {
    it('accepts valid UUIDs', () => {
      expect(idempotencyKeySchema.parse('123e4567-e89b-12d3-a456-426614174000')).toBe('123e4567-e89b-12d3-a456-426614174000');
    });

    it('rejects invalid UUIDs', () => {
      expect(() => idempotencyKeySchema.parse('not-a-uuid')).toThrow();
    });
  });

  describe('businessDateSchema', () => {
    it('accepts YYYY-MM-DD', () => {
      expect(businessDateSchema.parse('2024-12-15')).toBe('2024-12-15');
      expect(businessDateSchema.parse('2024-01-01')).toBe('2024-01-01');
    });

    it('rejects invalid dates', () => {
      expect(() => businessDateSchema.parse('2024-13-01')).toThrow(); // invalid month
      expect(() => businessDateSchema.parse('2024-02-30')).toThrow(); // invalid day
      expect(() => businessDateSchema.parse('15-12-2024')).toThrow(); // wrong format
    });
  });

  describe('timeSchema', () => {
    it('accepts HH:MM 24h', () => {
      expect(timeSchema.parse('00:00')).toBe('00:00');
      expect(timeSchema.parse('12:30')).toBe('12:30');
      expect(timeSchema.parse('23:59')).toBe('23:59');
    });

    it('rejects invalid times', () => {
      expect(() => timeSchema.parse('24:00')).toThrow();
      expect(() => timeSchema.parse('12:60')).toThrow();
      expect(() => timeSchema.parse('9:30')).toThrow(); // missing leading zero
    });
  });

  describe('loginSchema', () => {
    it('accepts valid credentials', () => {
      const result = loginSchema.parse({ email: 'test@example.com', password: 'password123' });
      expect(result.email).toBe('test@example.com');
      expect(result.password).toBe('password123');
    });

    it('rejects invalid email', () => {
      expect(() => loginSchema.parse({ email: 'invalid', password: 'password123' })).toThrow();
    });

    it('rejects empty password', () => {
      expect(() => loginSchema.parse({ email: 'test@example.com', password: '' })).toThrow();
    });
  });

  describe('createReservationSchema', () => {
    // Use a date far in the future to avoid "past date" validation issues
    const futureDate = new Date();
    futureDate.setFullYear(futureDate.getFullYear() + 10);
    const futureDateStr = futureDate.toISOString().split('T')[0];

    const validReservation = {
      partySize: 4,
      date: futureDateStr,
      startTime: '19:00',
      endTime: '21:00',
      fullName: 'Juan Pérez',
      email: 'juan@test.com',
      phone: '809-555-1234',
    };

    it('accepts valid reservation', () => {
      const result = createReservationSchema.parse(validReservation);
      expect(result.partySize).toBe(4);
      expect(result.email).toBe('juan@test.com');
    });

    it('accepts phone only (no email)', () => {
      const result = createReservationSchema.parse({ ...validReservation, email: undefined });
      expect(result.email).toBeUndefined();
      expect(result.phone).toBe('8095551234');
    });

    it('accepts email only (no phone)', () => {
      const result = createReservationSchema.parse({ ...validReservation, phone: undefined });
      expect(result.phone).toBeUndefined();
      expect(result.email).toBe('juan@test.com');
    });

    it('rejects when both email and phone missing', () => {
      expect(() => createReservationSchema.parse({ ...validReservation, email: undefined, phone: undefined })).toThrow('Debe proporcionar email o teléfono');
    });

    it('rejects past date', () => {
      expect(() => createReservationSchema.parse({ ...validReservation, date: '2020-01-01' })).toThrow();
    });

    it('rejects endTime before startTime', () => {
      expect(() => createReservationSchema.parse({ ...validReservation, startTime: '20:00', endTime: '19:00' })).toThrow('Hora de fin debe ser posterior');
    });
  });

  describe('lookupReservationSchema', () => {
    it('accepts code with email', () => {
      const result = lookupReservationSchema.parse({ code: 'RES-001', email: 'test@example.com' });
      expect(result.code).toBe('RES-001');
    });

    it('accepts code with phone', () => {
      const result = lookupReservationSchema.parse({ code: 'RES-001', phone: '809-555-1234' });
      expect(result.code).toBe('RES-001');
    });

    it('rejects missing contact', () => {
      expect(() => lookupReservationSchema.parse({ code: 'RES-001' })).toThrow('Debe proporcionar email o teléfono');
    });
  });

  describe('createCategorySchema', () => {
    it('accepts valid category', () => {
      const result = createCategorySchema.parse({ name: 'Entradas', slug: 'entradas', description: 'Platos para empezar', displayOrder: 1 });
      expect(result.name).toBe('Entradas');
      expect(result.slug).toBe('entradas');
    });

    it('rejects invalid slug', () => {
      expect(() => createCategorySchema.parse({ name: 'Test', slug: 'Invalid Slug' })).toThrow();
      expect(() => createCategorySchema.parse({ name: 'Test', slug: 'test@' })).toThrow();
    });
  });

  describe('createDishSchema', () => {
    it('accepts valid dish', () => {
      const result = createDishSchema.parse({ categoryId: 1, name: 'Ceviche', price: '350.00', description: 'Fresh fish', available: true });
      expect(result.name).toBe('Ceviche');
      expect(result.price).toBe('350.00'); // stays as string for API
    });

    it('rejects invalid price', () => {
      expect(() => createDishSchema.parse({ categoryId: 1, name: 'Test', price: 'invalid' })).toThrow();
    });
  });

  describe('createUserSchema', () => {
    it('accepts valid user', () => {
      const result = createUserSchema.parse({ email: 'test@example.com', fullName: 'Test User', password: 'Password123', roles: ['WAITER'] });
      expect(result.email).toBe('test@example.com');
      expect(result.roles).toEqual(['WAITER']);
    });

    it('rejects empty roles', () => {
      expect(() => createUserSchema.parse({ email: 'test@example.com', fullName: 'Test', password: 'Password123', roles: [] })).toThrow('Al menos un rol');
    });

    it('rejects invalid role', () => {
      expect(() => createUserSchema.parse({ email: 'test@example.com', fullName: 'Test', password: 'Password123', roles: ['INVALID'] })).toThrow();
    });
  });

  describe('changePasswordSchema', () => {
    it('accepts matching passwords', () => {
      const result = changePasswordSchema.parse({ currentPassword: 'OldPass123', newPassword: 'NewPass123', confirmPassword: 'NewPass123' });
      expect(result.newPassword).toBe('NewPass123');
    });

    it('rejects mismatched passwords', () => {
      expect(() => changePasswordSchema.parse({ currentPassword: 'OldPass123', newPassword: 'NewPass123', confirmPassword: 'Different123' })).toThrow('Las contraseñas no coinciden');
    });
  });
});