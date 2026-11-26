import { FormControl, FormGroup } from '@angular/forms';
import { addDays, formatMoney, nightsBetween, notInPast, stayDatesValidator, todayIso, toIsoDate } from './util';

describe('date helpers', () => {
  it('counts nights across month, year and leap-day boundaries', () => {
    expect(nightsBetween('2026-11-29', '2026-12-02')).toBe(3);
    expect(nightsBetween('2026-12-30', '2027-01-02')).toBe(3);
    expect(nightsBetween('2028-02-28', '2028-03-01')).toBe(2);
  });

  it('adds days without UTC shifting', () => {
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
    expect(toIsoDate(new Date(2026, 0, 5))).toBe('2026-01-05');
  });
});

describe('validators', () => {
  it('rejects a check-in in the past', () => {
    expect(notInPast(new FormControl(addDays(todayIso(), -1)))).toEqual({ pastDate: true });
    expect(notInPast(new FormControl(todayIso()))).toBeNull();
  });

  const group = (ci: string, co: string) => new FormGroup({ checkIn: new FormControl(ci), checkOut: new FormControl(co) });

  it('requires check-out after check-in', () => {
    expect(stayDatesValidator(false)(group('2026-12-05', '2026-12-05'))).toEqual({ checkOutNotAfterCheckIn: true });
    expect(stayDatesValidator(false)(group('2026-12-05', '2026-12-04'))).toEqual({ checkOutNotAfterCheckIn: true });
    expect(stayDatesValidator(false)(group('2026-12-05', '2026-12-06'))).toBeNull();
  });

  it('allows empty dates only when they are optional, and rejects a half-filled pair', () => {
    expect(stayDatesValidator(false)(group('', ''))).toBeNull();
    expect(stayDatesValidator(true)(group('', ''))).toEqual({ datesRequired: true });
    expect(stayDatesValidator(false)(group('2026-12-05', ''))).toEqual({ datesIncomplete: true });
  });

  it('limits stays to 30 nights', () => {
    expect(stayDatesValidator(false)(group('2026-12-01', '2026-12-31'))).toBeNull();
    expect(stayDatesValidator(false)(group('2026-12-01', '2027-01-01'))).toEqual({ stayTooLong: true });
  });
});

describe('formatMoney', () => {
  it('formats rupees with Indian digit grouping', () => {
    expect(formatMoney(1250000, 'INR', 2)).toContain('12,50,000.00');
    expect(formatMoney(18144, 'INR', 0)).toContain('18,144');
  });
});
