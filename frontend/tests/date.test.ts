import { describe, it, expect } from 'vitest';
import {
  addBusinessDays,
  subBusinessDays,
  startOfDay,
  endOfDay,
  startOfWeek,
  endOfWeek,
  startOfMonth,
  endOfMonth,
  isSameDay,
  isToday,
  isTomorrow,
  isYesterday,
  diffInDays,
  diffInMinutes,
  diffInHours,
  addMinutes,
  subMinutes,
  addHours,
  roundToInterval,
  getDateRange,
  parseBusinessDate,
  toBusinessDate,
  eachDayOfInterval,
  eachMonthOfInterval,
  formatDateRange,
  isPast,
  isFuture,
  getAge,
  safeParseISO,
  getMonthName,
  getDayName,
} from '@/shared/utils/date';

const TZ = 'America/Santo_Domingo';

describe('date utils', () => {
  describe('addBusinessDays', () => {
    it('adds business days skipping weekends', () => {
      const friday = new Date('2024-12-13T10:00:00'); // Friday
      const monday = addBusinessDays(friday, 1);
      expect(monday.getDay()).toBe(1); // Monday

      const thursday = new Date('2024-12-12T10:00:00'); // Thursday
      const nextFriday = addBusinessDays(thursday, 1);
      expect(nextFriday.getDay()).toBe(5); // Friday
    });

    it('handles multiple weeks', () => {
      const monday = new Date('2024-12-09T10:00:00'); // Monday
      const nextMonday = addBusinessDays(monday, 5);
      expect(nextMonday.getDay()).toBe(1); // Monday
    });
  });

  describe('subBusinessDays', () => {
    it('subtracts business days', () => {
      const monday = new Date('2024-12-16T10:00:00'); // Monday
      const friday = subBusinessDays(monday, 1);
      expect(friday.getDay()).toBe(5); // Friday
    });
  });

  describe('startOfDay / endOfDay', () => {
    it('returns start and end of day in TZ', () => {
      const date = new Date('2024-12-15T15:30:00');
      const start = startOfDay(date, TZ);
      const end = endOfDay(date, TZ);

      expect(start.getHours()).toBe(0);
      expect(start.getMinutes()).toBe(0);
      expect(end.getHours()).toBe(23);
      expect(end.getMinutes()).toBe(59);
    });
  });

  describe('startOfWeek / endOfWeek', () => {
    it('returns Monday start and Sunday end', () => {
      const wednesday = new Date('2024-12-11T10:00:00'); // Wednesday
      const weekStart = startOfWeek(wednesday, TZ);
      const weekEnd = endOfWeek(wednesday, TZ);

      expect(weekStart.getDay()).toBe(1); // Monday
      expect(weekEnd.getDay()).toBe(0); // Sunday
    });
  });

  describe('startOfMonth / endOfMonth', () => {
    it('returns first and last day of month', () => {
      const date = new Date('2024-12-15T10:00:00');
      const start = startOfMonth(date, TZ);
      const end = endOfMonth(date, TZ);

      expect(start.getDate()).toBe(1);
      expect(end.getDate()).toBe(31); // December has 31 days
    });
  });

  describe('isSameDay', () => {
    it('returns true for same day different times', () => {
      const d1 = new Date('2024-12-15T08:00:00');
      const d2 = new Date('2024-12-15T20:00:00');
      expect(isSameDay(d1, d2, TZ)).toBe(true);
    });

    it('returns false for different days', () => {
      const d1 = new Date('2024-12-15T10:00:00');
      const d2 = new Date('2024-12-16T10:00:00');
      expect(isSameDay(d1, d2, TZ)).toBe(false);
    });
  });

  describe('isToday / isTomorrow / isYesterday', () => {
    it('detects today', () => {
      expect(isToday(new Date(), TZ)).toBe(true);
    });

    it('detects tomorrow', () => {
      const tomorrow = new Date();
      tomorrow.setDate(tomorrow.getDate() + 1);
      expect(isTomorrow(tomorrow, TZ)).toBe(true);
    });

    it('detects yesterday', () => {
      const yesterday = new Date();
      yesterday.setDate(yesterday.getDate() - 1);
      expect(isYesterday(yesterday, TZ)).toBe(true);
    });
  });

  describe('diffInDays', () => {
    it('calculates day difference', () => {
      const d1 = new Date('2024-12-20T10:00:00');
      const d2 = new Date('2024-12-15T10:00:00');
      expect(diffInDays(d1, d2, TZ)).toBe(5);
    });

    it('handles negative difference', () => {
      const d1 = new Date('2024-12-10T10:00:00');
      const d2 = new Date('2024-12-15T10:00:00');
      expect(diffInDays(d1, d2, TZ)).toBe(-5);
    });
  });

  describe('diffInMinutes / diffInHours', () => {
    it('calculates minutes difference', () => {
      const d1 = new Date('2024-12-15T10:30:00');
      const d2 = new Date('2024-12-15T10:00:00');
      expect(diffInMinutes(d1, d2)).toBe(30);
    });

    it('calculates hours difference', () => {
      const d1 = new Date('2024-12-15T14:00:00');
      const d2 = new Date('2024-12-15T10:00:00');
      expect(diffInHours(d1, d2)).toBe(4);
    });
  });

  describe('addMinutes / subMinutes / addHours', () => {
    it('adds minutes correctly', () => {
      const date = new Date('2024-12-15T10:00:00');
      expect(addMinutes(date, 30).getMinutes()).toBe(30);
    });

    it('subtracts minutes correctly', () => {
      const date = new Date('2024-12-15T10:30:00');
      expect(subMinutes(date, 30).getMinutes()).toBe(0);
    });

    it('adds hours correctly', () => {
      const date = new Date('2024-12-15T10:00:00');
      expect(addHours(date, 2).getHours()).toBe(12);
    });
  });

  describe('roundToInterval', () => {
    it('rounds to nearest 15 min', () => {
      const date = new Date('2024-12-15T10:07:00');
      const rounded = roundToInterval(date, 15);
      expect(rounded.getMinutes()).toBe(15);

      const date2 = new Date('2024-12-15T10:02:00');
      const rounded2 = roundToInterval(date2, 15);
      expect(rounded2.getMinutes()).toBe(0);
    });
  });

  describe('getDateRange', () => {
    it('returns today range', () => {
      const { start, end } = getDateRange('today', TZ);
      expect(isSameDay(start, new Date(), TZ)).toBe(true);
      expect(isSameDay(end, new Date(), TZ)).toBe(true);
    });

    it('returns last 7 days', () => {
      const { start, end } = getDateRange('last7days', TZ);
      expect(diffInDays(end, start, TZ)).toBe(6);
    });

    it('returns this month', () => {
      const { start, end } = getDateRange('thisMonth', TZ);
      expect(start.getDate()).toBe(1);
    });
  });

  describe('parseBusinessDate / toBusinessDate', () => {
    it('parses YYYY-MM-DD to Date at noon UTC', () => {
      const date = parseBusinessDate('2024-12-15');
      expect(date.getUTCFullYear()).toBe(2024);
      expect(date.getUTCMonth()).toBe(11); // 0-indexed
      expect(date.getUTCDate()).toBe(15);
      expect(date.getUTCHours()).toBe(12); // noon
    });

    it('converts Date to YYYY-MM-DD in TZ', () => {
      const date = new Date('2024-12-15T10:00:00');
      expect(toBusinessDate(date, TZ)).toBe('2024-12-15');
    });
  });

  describe('eachDayOfInterval', () => {
    it('generates all days between dates', () => {
      const start = new Date('2024-12-15');
      const end = new Date('2024-12-17');
      const days = eachDayOfInterval(start, end, TZ);
      expect(days.length).toBe(3);
      expect(days[0].getDate()).toBe(15);
      expect(days[2].getDate()).toBe(17);
    });
  });

  describe('eachMonthOfInterval', () => {
    it('generates all months between dates', () => {
      const start = new Date('2024-01-15');
      const end = new Date('2024-03-15');
      const months = eachMonthOfInterval(start, end, TZ);
      expect(months.length).toBe(3);
      expect(months[0].getMonth()).toBe(0); // January
      expect(months[2].getMonth()).toBe(2); // March
    });
  });

  describe('formatDateRange', () => {
    it('formats single day', () => {
      const date = new Date('2024-12-15');
      expect(formatDateRange(date, date, TZ)).toBe('15/12/2024');
    });

    it('formats range', () => {
      const start = new Date('2024-12-15');
      const end = new Date('2024-12-20');
      expect(formatDateRange(start, end, TZ)).toBe('15/12/2024 - 20/12/2024');
    });
  });

  describe('isPast / isFuture', () => {
    it('detects past dates', () => {
      const yesterday = new Date();
      yesterday.setDate(yesterday.getDate() - 1);
      expect(isPast(yesterday, TZ)).toBe(true);
    });

    it('detects future dates', () => {
      const tomorrow = new Date();
      tomorrow.setDate(tomorrow.getDate() + 1);
      expect(isFuture(tomorrow, TZ)).toBe(true);
    });
  });

  describe('getAge', () => {
    it('calculates age correctly', () => {
      const birthDate = new Date('2000-06-15');
      const refDate = new Date('2024-06-14');
      expect(getAge(birthDate, refDate)).toBe(23); // birthday not yet this year

      const refDate2 = new Date('2024-06-16');
      expect(getAge(birthDate, refDate2)).toBe(24); // birthday passed
    });
  });

  describe('safeParseISO', () => {
    it('parses valid ISO strings', () => {
      const date = safeParseISO('2024-12-15T10:30:00Z');
      expect(date).toBeInstanceOf(Date);
      expect(date?.getUTCFullYear()).toBe(2024);
    });

    it('returns null for invalid strings', () => {
      expect(safeParseISO('invalid')).toBeNull();
      expect(safeParseISO('')).toBeNull();
    });
  });

  describe('getMonthName / getDayName', () => {
    it('returns Spanish month name', () => {
      const date = new Date('2024-12-15');
      expect(getMonthName(date, 'es-DO')).toBe('diciembre');
    });

    it('returns Spanish day name', () => {
      const date = new Date('2024-12-15'); // Sunday
      expect(getDayName(date, 'es-DO')).toBe('domingo');
    });
  });
});