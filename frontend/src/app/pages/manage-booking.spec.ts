import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { errorInterceptor } from '../core/error.interceptor';
import { Booking } from '../core/models';
import { ManageBooking } from './manage-booking';

const booking: Booking = {
  reference: 'HB-7KQ4M2XD', status: 'CONFIRMED', source: 'DIRECT',
  hotel: { id: 1, name: 'The Marine Crest', city: 'Mumbai', region: 'Maharashtra', addressLine: 'Marine Drive', roomTypeName: 'Deluxe Sea-View Room', image: 'hotels/marine-crest-1.svg' },
  customerName: 'Asha Rao', customerEmail: 'asha@example.com', checkIn: '2026-12-10', checkOut: '2026-12-13', nights: 3,
  pricePerNight: 12500, subtotal: 37500, taxRate: 0.12, taxAmount: 4500, totalAmount: 42000, currency: 'INR',
  createdAt: '2026-11-26T06:00:00Z', cancelledAt: null, cancellable: true,
};

describe('ManageBooking', () => {
  let fixture: ComponentFixture<ManageBooking>;
  let http: HttpTestingController;
  const el = () => fixture.nativeElement as HTMLElement;
  const fill = (id: string, value: string) => {
    const input = el().querySelector<HTMLInputElement>('#' + id)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };
  const submit = () => {
    el().querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ManageBooking],
      providers: [provideRouter([]), provideHttpClient(withInterceptors([errorInterceptor])), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ManageBooking);
    fixture.detectChanges();
  });

  it('requires both reference and email before calling the API', () => {
    submit();
    expect(el().textContent).toContain('Booking reference is required');
    expect(el().textContent).toContain('Email is required');
    http.expectNone('/api/bookings/lookup');
  });

  it('rejects a malformed email without calling the API', () => {
    fill('mb-ref', 'HB-7KQ4M2XD');
    fill('mb-email', 'nope');
    submit();
    expect(el().textContent).toContain('Enter a valid email address');
    http.expectNone('/api/bookings/lookup');
  });

  it('retrieves a booking using reference AND email and shows its details', () => {
    fill('mb-ref', ' hb-7kq4m2xd ');
    fill('mb-email', 'asha@example.com');
    submit();
    const req = http.expectOne('/api/bookings/lookup');
    expect(req.request.body).toEqual({ reference: 'HB-7KQ4M2XD', email: 'asha@example.com' });
    req.flush(booking);
    fixture.detectChanges();
    const text = el().textContent!;
    expect(text).toContain('The Marine Crest');
    expect(text).toContain('Asha Rao');
    expect(text).toContain('3 nights');
    expect(text).toContain('42,000.00');
    expect([...el().querySelectorAll('button')].map((b) => b.textContent?.trim())).toContain('Cancel this booking');
  });

  it('shows a clear error when the reference and email do not match', () => {
    fill('mb-ref', 'HB-7KQ4M2XD');
    fill('mb-email', 'other@example.com');
    submit();
    http.expectOne('/api/bookings/lookup').flush(
      { status: 404, code: 'NOT_FOUND', message: 'No booking found for this reference and email address.', fieldErrors: [] }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
    expect(el().textContent).toContain('Booking not found');
    expect(el().querySelector('[role="alert"]')).not.toBeNull();
  });

  it('does not offer cancellation for a cancelled booking', () => {
    fill('mb-ref', 'HB-7KQ4M2XD');
    fill('mb-email', 'asha@example.com');
    submit();
    http.expectOne('/api/bookings/lookup').flush({ ...booking, status: 'CANCELLED', cancellable: false, cancelledAt: '2026-11-27T06:00:00Z' });
    fixture.detectChanges();
    expect(el().textContent).toContain('This booking was cancelled');
    const buttons = [...el().querySelectorAll('button')].map((b) => b.textContent?.trim());
    expect(buttons).not.toContain('Cancel this booking');
  });
});
