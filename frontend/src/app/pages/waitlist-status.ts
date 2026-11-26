import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { Booking, Offer, Problem, WaitlistEntry } from '../core/models';
import { Toasts } from '../core/toast';
import { controlMessage, EMAIL_PATTERN, formatDate, formatDateTime } from '../core/util';
import { Alert } from '../shared/alert';
import { BookingSummary } from '../shared/booking-summary';
import { ConfirmDialog } from '../shared/confirm-dialog';
import { PriceBreakdown } from '../shared/price-breakdown';
import { StatusBadge } from '../shared/status-badge';

type Action = 'accept' | 'decline' | 'leave' | null;

@Component({
  selector: 'app-waitlist-status',
  imports: [ReactiveFormsModule, RouterLink, Alert, StatusBadge, PriceBreakdown, ConfirmDialog, BookingSummary],
  template: `
    <section class="page-head">
      <div class="container">
        <p class="eyebrow" style="color:#e8cc92">Cancellation waitlist</p>
        <h1>Your waitlist &amp; offers</h1>
        <p>Enter your waitlist reference and email to see where you stand and claim any offer.</p>
      </div>
    </section>

    <div class="narrow stack body">
      @if (!entry()) {
        <form class="card stack" [formGroup]="form" (ngSubmit)="lookup()" novalidate>
          @if (error(); as err) { <app-alert kind="error" [title]="err.status === 404 ? 'Waitlist request not found' : 'We could not check your waitlist'">{{ err.message }}</app-alert> }
          <div class="field">
            <label for="ws-ref">Waitlist reference</label>
            <input id="ws-ref" formControlName="reference" placeholder="e.g. WL-9TR3C8VA" autocomplete="off" maxlength="20" [class.invalid]="msg('reference', 'Waitlist reference')" />
            @if (msg('reference', 'Waitlist reference'); as m) { <span class="error" role="alert">{{ m }}</span> }
          </div>
          <div class="field">
            <label for="ws-email">Email address</label>
            <input id="ws-email" type="email" formControlName="email" autocomplete="email" maxlength="254" [class.invalid]="msg('email', 'Email')" />
            @if (msg('email', 'Email'); as m) { <span class="error" role="alert">{{ m }}</span> }
          </div>
          <button class="btn btn-primary" type="submit" [disabled]="loading()">{{ loading() ? 'Checking…' : 'Check status' }}</button>
        </form>
      } @else if (entry(); as e) {
        @if (error(); as err) { <app-alert kind="error" title="That did not work">{{ err.message }}</app-alert> }

        @if (booked(); as bk) {
          <app-alert kind="success" title="Offer accepted. Your room is booked!">Your booking reference is <strong>{{ bk.reference }}</strong>. Save it to view or cancel the booking later.</app-alert>
          <app-booking-summary [booking]="bk" />
        } @else {
          <section class="card stack">
            <div class="row between">
              <div>
                <p class="muted small">Waitlist reference</p>
                <div class="reference-chip small-chip">{{ e.reference }}</div>
              </div>
              <app-status-badge [status]="e.status" />
            </div>
            <h3>{{ e.hotel.name }}</h3>
            <p class="muted">{{ e.hotel.city }}, {{ e.hotel.region }} · {{ date(e.checkIn) }} → {{ date(e.checkOut) }} ({{ e.nights }} {{ e.nights === 1 ? 'night' : 'nights' }})</p>

            @switch (e.status) {
              @case ('WAITING') {
                <app-alert kind="info" title="You are in the queue">
                  @if (e.queuePosition) { Position <strong>#{{ e.queuePosition }}</strong> for this hotel. }
                  We will offer you a room as soon as one is released that covers all of your dates. This page checks for offers automatically.
                </app-alert>
              }
              @case ('OFFERED') {
                @if (offer(); as o) {
                  <div class="offer">
                    <div class="row between">
                      <h3 style="margin:0">A room is available for you!</h3>
                      <div class="timer" [class.urgent]="remaining() < 300" aria-live="off">
                        <span class="small">Offer expires in</span> <strong>{{ clock() }}</strong>
                      </div>
                    </div>
                    <p>Accept before the timer runs out and the room is yours. It is being held for you until then. Offer expires {{ dateTime(o.expiresAt) }}.</p>
                    <app-price-breakdown [quote]="o.quote" />
                    <div class="row">
                      <button type="button" class="btn btn-gold" (click)="ask('accept')" [disabled]="remaining() === 0">Accept offer</button>
                      <button type="button" class="btn btn-outline" (click)="ask('decline')">Decline</button>
                    </div>
                  </div>
                } @else {
                  <app-alert kind="info">Loading your offer…</app-alert>
                }
              }
              @case ('BOOKED') {
                <app-alert kind="success" title="Booked">You accepted your offer.
                  @if (e.bookingReference) { Your booking reference is <strong>{{ e.bookingReference }}</strong>. <a routerLink="/manage" [queryParams]="{ ref: e.bookingReference }">Manage booking →</a> }
                </app-alert>
              }
              @case ('EXPIRED') {
                <app-alert kind="warning" title="This request has expired">Your offer was not accepted in time (or your dates have passed), so the room was passed to the next guest. You can search again and rejoin the waitlist.</app-alert>
                <a routerLink="/hotels" class="btn btn-primary">Search hotels</a>
              }
              @case ('CANCELLED') {
                <app-alert kind="info" title="You are no longer on the waitlist">This request was cancelled.</app-alert>
                <a routerLink="/hotels" class="btn btn-primary">Search hotels</a>
              }
            }

            <div class="row">
              @if (e.status === 'WAITING') { <button type="button" class="btn btn-outline btn-sm" (click)="ask('leave')">Leave the waitlist</button> }
              @if (e.status === 'WAITING' || e.status === 'OFFERED') { <button type="button" class="btn btn-ghost btn-sm" (click)="refresh(true)">Refresh now</button> }
              <button type="button" class="btn btn-ghost btn-sm" (click)="reset()">Check another request</button>
            </div>
          </section>
        }
      }
    </div>

    <app-confirm-dialog [open]="action() !== null" [title]="dialogTitle()" [message]="dialogMessage()"
      [confirmLabel]="dialogConfirm()" cancelLabel="Go back" [danger]="action() !== 'accept'" [busy]="busy()"
      (confirmed)="perform()" (dismissed)="action.set(null)" />
  `,
  styles: `
    .body { padding: 2rem 0 1rem; }
    .small-chip { font-size: 1.15rem; padding: .4rem .9rem; }
    .offer { border: 2px solid var(--gold); background: #fffaf0; border-radius: var(--radius); padding: 1.4rem; display: grid; gap: 1rem; animation: rise .35s ease both; }
    .timer { background: var(--navy); color: #fff; padding: .45rem 1rem; border-radius: 999px; display: flex; align-items: center; gap: .6rem; }
    .timer strong { font: 600 1.25rem ui-monospace, Consolas, monospace; color: #f1dcb0; }
    .timer.urgent { background: var(--err); } .timer.urgent strong { color: #fff; }
  `,
})
export class WaitlistStatus {
  private readonly api = inject(Api);
  private readonly toasts = inject(Toasts);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly entry = signal<WaitlistEntry | null>(null);
  protected readonly offer = signal<Offer | null>(null);
  protected readonly booked = signal<Booking | null>(null);
  protected readonly loading = signal(false);
  protected readonly busy = signal(false);
  protected readonly error = signal<Problem | null>(null);
  protected readonly action = signal<Action>(null);
  private readonly now = signal(Date.now());
  protected date = formatDate;
  protected dateTime = formatDateTime;

  protected readonly form = this.fb.group({
    reference: ['', [Validators.required, Validators.maxLength(20), Validators.pattern(/\S/)]],
    email: ['', [Validators.required, Validators.maxLength(254), Validators.pattern(EMAIL_PATTERN)]],
  });

  /** Whole seconds left on the live offer, driven by a 1-second ticker. */
  protected readonly remaining = computed(() => {
    const o = this.offer();
    return o ? Math.max(0, Math.floor((Date.parse(o.expiresAt) - this.now()) / 1000)) : 0;
  });
  protected readonly clock = computed(() => {
    const s = this.remaining();
    return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  });
  protected readonly dialogTitle = computed(() => ({
    accept: 'Accept this offer?', decline: 'Decline this offer?', leave: 'Leave the waitlist?', null: '',
  })[String(this.action())] ?? '');
  protected readonly dialogMessage = computed(() => {
    const o = this.offer();
    switch (this.action()) {
      case 'accept': return o ? `This confirms a booking at ${o.hotel.name} for ${new Intl.NumberFormat('en-IN', { style: 'currency', currency: o.quote.currency }).format(o.quote.totalAmount)} (taxes included).` : '';
      case 'decline': return 'The room will be released to the next person in the queue and you will leave the waitlist.';
      case 'leave': return 'You will lose your place in the queue. You can rejoin later, but at the back of the line.';
      default: return '';
    }
  });
  protected readonly dialogConfirm = computed(() => ({ accept: 'Yes, accept', decline: 'Yes, decline', leave: 'Yes, leave', null: '' })[String(this.action())] ?? '');

  constructor() {
    const destroyRef = inject(DestroyRef);
    const tick = setInterval(() => {
      this.now.set(Date.now());
      if (this.offer() && this.remaining() === 0 && this.entry()?.status === 'OFFERED') this.refresh();
    }, 1000);
    const poll = setInterval(() => this.refresh(), 20_000);   // picks up new offers without a page reload
    destroyRef.onDestroy(() => { clearInterval(tick); clearInterval(poll); });

    inject(ActivatedRoute).queryParamMap.pipe(takeUntilDestroyed()).subscribe((p) => {
      const ref = p.get('ref');
      if (ref) this.form.controls.reference.setValue(ref.toUpperCase());
    });
  }

  protected msg(name: 'reference' | 'email', label: string): string | null {
    return controlMessage(this.form.controls[name], label);
  }

  protected lookup(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.loading()) return;
    this.loading.set(true);
    this.error.set(null);
    const { reference, email } = this.form.getRawValue();
    this.api.lookupWaitlist(reference.trim().toUpperCase(), email.trim()).subscribe({
      next: (e) => { this.loading.set(false); this.apply(e); },
      error: (e: Problem) => { this.error.set(e); this.loading.set(false); },
    });
  }

  /** Re-reads the status. `manual` shows a confirmation toast; background polls stay silent on errors. */
  protected refresh(manual = false): void {
    const e = this.entry();
    if (!e || this.busy() || this.booked() || (e.status !== 'WAITING' && e.status !== 'OFFERED')) return;
    this.api.lookupWaitlist(e.reference, e.customerEmail).subscribe({
      next: (fresh) => {
        const was = e.status;
        this.apply(fresh);
        if (manual) this.toasts.show('Status updated.', 'info');
        else if (was === 'WAITING' && fresh.status === 'OFFERED') this.toasts.show('A room is available for you! Review your offer.', 'success', 8000);
      },
      error: (err: Problem) => { if (manual) this.error.set(err); },
    });
  }

  private apply(e: WaitlistEntry): void {
    this.entry.set(e);
    this.error.set(null);
    if (e.status === 'OFFERED' && e.offerReference) {
      this.api.lookupOffer(e.offerReference, e.customerEmail).subscribe({
        next: (o) => { this.now.set(Date.now()); this.offer.set(o); },
        error: (err: Problem) => this.error.set(err),
      });
    } else {
      this.offer.set(null);
    }
  }

  protected ask(action: Exclude<Action, null>): void {
    this.action.set(action);
  }

  protected perform(): void {
    const e = this.entry();
    const o = this.offer();
    const action = this.action();
    if (!e || this.busy() || !action) return;
    this.busy.set(true);
    this.error.set(null);
    const done = () => { this.busy.set(false); this.action.set(null); };
    const fail = (err: Problem) => { done(); this.error.set(err); this.refresh(); };

    if (action === 'accept' && o) {
      this.api.acceptOffer(o.offerReference, e.customerEmail).subscribe({
        next: (booking) => { done(); this.booked.set(booking); this.toasts.show('Offer accepted. Booking confirmed!'); },
        error: fail,
      });
    } else if (action === 'decline' && o) {
      this.api.declineOffer(o.offerReference, e.customerEmail).subscribe({
        next: () => { done(); this.toasts.show('Offer declined.', 'info'); this.reload(e); },
        error: fail,
      });
    } else if (action === 'leave') {
      this.api.leaveWaitlist(e.reference, e.customerEmail).subscribe({
        next: (left) => { done(); this.apply(left); this.toasts.show('You have left the waitlist.', 'info'); },
        error: fail,
      });
    } else {
      done();
    }
  }

  private reload(e: WaitlistEntry): void {
    this.api.lookupWaitlist(e.reference, e.customerEmail).subscribe({ next: (fresh) => this.apply(fresh) });
  }

  protected reset(): void {
    this.entry.set(null);
    this.offer.set(null);
    this.booked.set(null);
    this.error.set(null);
    this.form.controls.email.reset('');
  }
}
