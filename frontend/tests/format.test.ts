import { describe, it, expect } from 'vitest';
import {
  fmtRD,
  fmtDate,
  fmtTime,
  fmtDateTime,
  fmtBusinessDate,
  getCurrentBusinessDate,
  fmtDuration,
  fmtNumber,
  fmtPercent,
} from '@/shared/utils/format';

describe('format utils', () => {
  describe('fmtRD', () => {
    it('formats cents as RD$', () => {
      expect(fmtRD(15000)).toBe('RD$ 150.00');
      expect(fmtRD(100)).toBe('RD$ 1.00');
      expect(fmtRD(0)).toBe('RD$ 0.00');
    });

    it('formats pesos when inCents=false', () => {
      expect(fmtRD(150.50, { inCents: false })).toBe('RD$ 150.50');
    });

    it('hides symbol when symbol=false', () => {
      expect(fmtRD(15000, { symbol: false })).toBe('150.00');
    });
  });

  describe('fmtDate', () => {
    it('formats date as DD/MM/YYYY', () => {
      expect(fmtDate('2024-12-15')).toBe('15/12/2024');
      expect(fmtDate(new Date('2024-12-15'))).toBe('15/12/2024');
    });
  });

  describe('fmtTime', () => {
    it('formats time as HH:MM 24h', () => {
      expect(fmtTime('2024-12-15T19:30:00')).toBe('19:30');
      expect(fmtTime(new Date('2024-12-15T19:30:00'))).toBe('19:30');
    });
  });

  describe('fmtDateTime', () => {
    it('formats date and time', () => {
      expect(fmtDateTime('2024-12-15T19:30:00')).toBe('15/12/2024 19:30');
    });
  });

  describe('fmtBusinessDate', () => {
    it('formats YYYY-MM-DD with weekday', () => {
      // 2024-12-15 is a Sunday
      expect(fmtBusinessDate('2024-12-15')).toContain('dom');
      expect(fmtBusinessDate('2024-12-15')).toContain('15');
      expect(fmtBusinessDate('2024-12-15')).toContain('dic');
      expect(fmtBusinessDate('2024-12-15')).toContain('2024');
    });
  });

  describe('getCurrentBusinessDate', () => {
    it('returns YYYY-MM-DD format', () => {
      const date = getCurrentBusinessDate();
      expect(date).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    });

    it('uses America/Santo_Domingo timezone', () => {
      // Just verify it doesn't throw and returns valid format
      const date = getCurrentBusinessDate('America/Santo_Domingo');
      expect(date).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    });
  });

  describe('fmtDuration', () => {
    it('formats minutes', () => {
      expect(fmtDuration(30)).toBe('30 min');
      expect(fmtDuration(59)).toBe('59 min');
    });

    it('formats hours and minutes', () => {
      expect(fmtDuration(60)).toBe('1h');
      expect(fmtDuration(90)).toBe('1h 30min');
      expect(fmtDuration(125)).toBe('2h 5min');
    });
  });

  describe('fmtNumber', () => {
    it('formats with thousand separators', () => {
      expect(fmtNumber(1000)).toBe('1.000');
      expect(fmtNumber(1000000)).toBe('1.000.000');
    });

    it('supports decimals', () => {
      expect(fmtNumber(1234.56, 2)).toBe('1.234,56');
    });
  });

  describe('fmtPercent', () => {
    it('formats as percentage', () => {
      expect(fmtPercent(50)).toBe('50,0%');
      expect(fmtPercent(12.5)).toBe('12,5%');
    });
  });
});