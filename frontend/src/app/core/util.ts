import { AbstractControl, FormGroup, ValidationErrors } from '@angular/forms';

const pad = (n: number) => String(n).padStart(2, '0');

/** Local-calendar date as yyyy-MM-dd (never via toISOString, which shifts to UTC). */
export function toIsoDate(d: Date): string {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export function todayIso(): string {
  return toIsoDate(new Date());
}

export function addDays(iso: string, days: number): string {
  const [y, m, d] = iso.split('-').map(Number);
  return toIsoDate(new Date(y, m - 1, d + days));
}

export function nightsBetween(checkIn: string, checkOut: string): number {
  const [y1, m1, d1] = checkIn.split('-').map(Number);
  const [y2, m2, d2] = checkOut.split('-').map(Number);
  return Math.round((Date.UTC(y2, m2 - 1, d2) - Date.UTC(y1, m1 - 1, d1)) / 86_400_000);
}

export function formatDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number);
  return new Intl.DateTimeFormat('en-IN', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' })
    .format(new Date(y, m - 1, d));
}

export function formatDateTime(iso: string): string {
  return new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit' })
    .format(new Date(iso));
}

export function formatMoney(amount: number, currency = 'INR', fractionDigits = 2): string {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency', currency, minimumFractionDigits: fractionDigits, maximumFractionDigits: fractionDigits,
  }).format(amount);
}

export const EMAIL_PATTERN = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

/** Check-in must not be before today (the server re-validates in the hotel's time zone). */
export function notInPast(control: AbstractControl): ValidationErrors | null {
  const v = control.value as string;
  return v && v < todayIso() ? { pastDate: true } : null;
}

/** Group validator for a stay: check-out strictly after check-in, max 30 nights, and both-or-neither when optional. */
export function stayDatesValidator(required: boolean) {
  return (group: AbstractControl): ValidationErrors | null => {
    const ci = group.get('checkIn')?.value as string;
    const co = group.get('checkOut')?.value as string;
    if (!ci && !co) return required ? { datesRequired: true } : null;
    if (!ci || !co) return { datesIncomplete: true };
    if (co <= ci) return { checkOutNotAfterCheckIn: true };
    if (nightsBetween(ci, co) > 30) return { stayTooLong: true };
    return null;
  };
}

/** Human message for the first problem on a control, or null. */
export function controlMessage(control: AbstractControl | null, label: string): string | null {
  if (!control || !control.errors || !(control.touched || control.dirty)) return null;
  const e = control.errors;
  if (e['required']) return `${label} is required`;
  if (e['pattern'] || e['email']) return 'Enter a valid email address';
  if (e['maxlength']) return `${label} is too long`;
  if (e['pastDate']) return 'Check-in date cannot be in the past';
  if (e['server']) return String(e['server']);
  return 'Please check this field';
}

export function groupMessage(group: FormGroup, touched: boolean): string | null {
  if (!touched || !group.errors) return null;
  const e = group.errors;
  if (e['datesRequired']) return 'Select your check-in and check-out dates';
  if (e['datesIncomplete']) return 'Select both a check-in and a check-out date';
  if (e['checkOutNotAfterCheckIn']) return 'Check-out must be after check-in';
  if (e['stayTooLong']) return 'Stays are limited to 30 nights';
  return null;
}

export function imageUrl(path: string | null | undefined): string {
  return path ? `/${path}` : '/hotels/marine-crest-1.svg';
}

/** Drops empty values so URLs only carry what the user actually chose. */
export function nonEmpty(values: Record<string, string | null | undefined>): Record<string, string> {
  const out: Record<string, string> = {};
  for (const [k, v] of Object.entries(values)) if (v && v.trim()) out[k] = v.trim();
  return out;
}

/** Shows server-side field errors on the matching form controls. Returns true if at least one was mapped. */
export function applyServerErrors(form: FormGroup, problem: { fieldErrors: { field: string; message: string }[] }): boolean {
  let mapped = false;
  for (const issue of problem.fieldErrors) {
    const control = form.get(issue.field);
    if (control) {
      control.setErrors({ server: issue.message });
      control.markAsTouched();
      mapped = true;
    }
  }
  return mapped;
}
