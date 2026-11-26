import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Booking } from '../core/models';
import { Toasts } from '../core/toast';
import { Alert } from '../shared/alert';
import { BookingSummary } from '../shared/booking-summary';

@Component({
  selector: 'app-booking-confirmation',
  imports: [RouterLink, BookingSummary, Alert],
  template: `
    @if (booking(); as b) {
      <section class="page-head">
        <div class="container narrow-in">
          <p class="eyebrow" style="color:#e8cc92">Booking confirmed</p>
          <h1>Thank you, {{ firstName(b.customerName) }}. Your stay is booked.</h1>
          <p>Keep this reference. You will need it, with your email, to view or cancel your booking.</p>
        </div>
      </section>
      <div class="narrow stack body">
        <div class="card center">
          <p class="muted small">Your booking reference</p>
          <div class="reference-chip" aria-label="Booking reference">{{ b.reference }}</div>
          <div class="row actions">
            <button type="button" class="btn btn-outline btn-sm" (click)="copy(b.reference)">Copy reference</button>
            <a class="btn btn-primary btn-sm" routerLink="/manage" [queryParams]="{ ref: b.reference }">Manage this booking</a>
          </div>
        </div>
        <app-booking-summary [booking]="b" />
        <app-alert kind="info">Changed your mind? You can cancel from the <a routerLink="/manage" [queryParams]="{ ref: b.reference }">Manage booking</a> page. Your room is then released for other guests, including people on the waitlist.</app-alert>
        <div class="center"><a routerLink="/hotels" class="btn btn-ghost">Continue exploring hotels</a></div>
      </div>
    }
  `,
  styles: `
    .narrow-in { width: min(760px, 100% - 2.5rem); margin-inline: auto; }
    .body { padding: 2rem 0 1rem; } .actions { justify-content: center; margin-top: 1rem; }
  `,
})
export class BookingConfirmation {
  private readonly router = inject(Router);
  private readonly toasts = inject(Toasts);
  protected readonly booking = signal<Booking | null>(null);

  constructor() {
    const state = (this.router.currentNavigation()?.extras.state ?? history.state) as { booking?: Booking } | null;
    if (state?.booking) {
      this.booking.set(state.booking);
    } else {
      // Page refreshed or opened directly: the booking can still be retrieved with reference + email.
      this.toasts.show('To view an existing booking, enter its reference and email.', 'info');
      this.router.navigate(['/manage'], { replaceUrl: true });
    }
  }

  protected firstName(name: string): string {
    return name.split(' ')[0];
  }

  protected async copy(reference: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(reference);
      this.toasts.show('Booking reference copied.');
    } catch {
      this.toasts.show('Could not copy automatically. Please select and copy the reference.', 'error');
    }
  }
}
