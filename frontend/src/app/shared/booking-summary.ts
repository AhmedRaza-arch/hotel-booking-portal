import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Booking } from '../core/models';
import { formatDate, formatDateTime, imageUrl } from '../core/util';
import { PriceBreakdown } from './price-breakdown';
import { StatusBadge } from './status-badge';

/** Read-only booking details used on the confirmation and manage-booking screens. */
@Component({
  selector: 'app-booking-summary',
  imports: [PriceBreakdown, StatusBadge, RouterLink],
  template: `
    @let b = booking();
    <section class="card flat">
      <div class="head">
        <img [src]="img(b.hotel.image)" [alt]="b.hotel.name" width="160" height="110" />
        <div>
          <div class="row"><app-status-badge [status]="b.status" />
            @if (b.source === 'WAITLIST_OFFER') { <span class="badge badge-info">From waitlist</span> }</div>
          <h3><a [routerLink]="['/hotels', b.hotel.id]">{{ b.hotel.name }}</a></h3>
          <p class="muted small">{{ b.hotel.addressLine }}</p>
          <p class="small">{{ b.hotel.roomTypeName }} · 1 room</p>
        </div>
      </div>
      <dl class="kv facts">
        <dt>Booking reference</dt><dd class="mono">{{ b.reference }}</dd>
        <dt>Guest</dt><dd>{{ b.customerName }}</dd>
        <dt>Email</dt><dd>{{ b.customerEmail }}</dd>
        <dt>Check-in</dt><dd>{{ date(b.checkIn) }}</dd>
        <dt>Check-out</dt><dd>{{ date(b.checkOut) }}</dd>
        <dt>Length of stay</dt><dd>{{ b.nights }} {{ b.nights === 1 ? 'night' : 'nights' }}</dd>
        <dt>Booked on</dt><dd>{{ dateTime(b.createdAt) }}</dd>
        @if (b.cancelledAt) { <dt>Cancelled on</dt><dd>{{ dateTime(b.cancelledAt) }}</dd> }
      </dl>
      <hr />
      <app-price-breakdown [quote]="b" />
    </section>
  `,
  styles: `
    .head { display: flex; gap: 1.1rem; align-items: flex-start; margin-bottom: 1.2rem; }
    .head img { width: 160px; height: 110px; object-fit: cover; border-radius: 10px; flex: none; }
    h3 { margin: .5rem 0 .2rem; } h3 a { color: inherit; text-decoration: none; }
    p { margin: 0 0 .2rem; }
    .mono { font-family: ui-monospace, Consolas, monospace; letter-spacing: .06em; }
    hr { border: 0; border-top: 1px solid var(--line); margin: 1.2rem 0; }
    @media (max-width: 560px) { .head { flex-direction: column; } .head img { width: 100%; height: 160px; } }
  `,
})
export class BookingSummary {
  readonly booking = input.required<Booking>();
  protected img = imageUrl;
  protected date = formatDate;
  protected dateTime = formatDateTime;
}
