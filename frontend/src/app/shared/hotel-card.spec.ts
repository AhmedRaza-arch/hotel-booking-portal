import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Hotel } from '../core/models';
import { HotelCard } from './hotel-card';

const quote = { nights: 3, pricePerNight: 5400, subtotal: 16200, taxRate: 0.12, taxAmount: 1944, totalAmount: 18144, currency: 'INR' };
const hotel = (soldOut: boolean): Hotel => ({
  id: 6, name: 'Pine Ridge Lodge', city: 'Manali', region: 'Himachal Pradesh', location: 'Manali, Himachal Pradesh',
  addressLine: 'Old Manali Road', description: 'A small lodge.', starRating: 4, amenities: ['Free Wi-Fi', 'Free parking'],
  images: ['hotels/pine-ridge-1.svg'],
  room: { roomTypeId: 6, name: 'Mountain View Room', description: 'Cedar room', pricePerNight: 5400, totalRooms: 2, maxGuests: 2 },
  availability: { checkIn: '2026-12-10', checkOut: '2026-12-13', nights: 3, availableRooms: soldOut ? 0 : 1, soldOut, quote },
});

function render(h: Hotel): HTMLElement {
  TestBed.configureTestingModule({ imports: [HotelCard], providers: [provideRouter([])] });
  const fixture = TestBed.createComponent(HotelCard);
  fixture.componentRef.setInput('hotel', h);
  fixture.detectChanges();
  return fixture.nativeElement as HTMLElement;
}

describe('HotelCard', () => {
  it('shows the stay total and a booking link when rooms are available', () => {
    const el = render(hotel(false));
    expect(el.textContent).toContain('₹18,144');
    expect(el.textContent).toContain('Only 1 room left');
    expect(el.textContent).toContain('View & book');
    expect(el.textContent).not.toContain('cancellation waitlist');
  });

  it('shows the waitlist message and join link when the dates are sold out', () => {
    const el = render(hotel(true));
    expect(el.textContent).toContain("Unfortunately, no rooms are currently available for your selected dates. Don't give up on your stay!");
    const join = [...el.querySelectorAll('a')].find((a) => a.textContent?.includes('Join the waitlist'));
    expect(join?.getAttribute('href')).toBe('/hotels/6/waitlist?checkIn=2026-12-10&checkOut=2026-12-13');
  });

  it('shows the nightly rate only when no dates were searched', () => {
    const h = { ...hotel(false), availability: null };
    const el = render(h);
    expect(el.textContent).toContain('per night');
    expect(el.textContent).toContain('View details');
  });
});
