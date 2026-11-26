import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { Booking, Problem } from '../core/models';
import { Toasts } from '../core/toast';
import { controlMessage, EMAIL_PATTERN, formatDate } from '../core/util';
import { Alert } from '../shared/alert';
import { BookingSummary } from '../shared/booking-summary';
import { ConfirmDialog } from '../shared/confirm-dialog';

@Component({
  selector: 'app-manage-booking',
  imports: [ReactiveFormsModule, RouterLink, BookingSummary, ConfirmDialog, Alert],
  template: `
    <section class="page-head">
      <div class="container">
        <p class="eyebrow" style="color:#e8cc92">Your reservation</p>
        <h1>Manage your booking</h1>
        <p>Enter your booking reference and the email you booked with.</p>
      </div>
    </section>

    <div class="narrow stack body">
      @if (view() === 'lookup') {
        <form class="card stack" [formGroup]="form" (ngSubmit)="lookup()" novalidate>
          @if (error(); as err) {
            <app-alert kind="error" [title]="err.status === 404 ? 'Booking not found' : 'We could not retrieve the booking'">{{ err.message }}</app-alert>
          }
          <div class="field">
            <label for="mb-ref">Booking reference</label>
            <input id="mb-ref" formControlName="reference" placeholder="e.g. HB-7KQ4M2XD" autocomplete="off" maxlength="20" [class.invalid]="msg('reference', 'Booking reference')" />
            @if (msg('reference', 'Booking reference'); as m) { <span class="error" role="alert">{{ m }}</span> }
          </div>
          <div class="field">
            <label for="mb-email">Email address</label>
            <input id="mb-email" type="email" formControlName="email" autocomplete="email" maxlength="254" [class.invalid]="msg('email', 'Email')" />
            @if (msg('email', 'Email'); as m) { <span class="error" role="alert">{{ m }}</span> }
          </div>
          <button type="submit" class="btn btn-primary" [disabled]="loading()">{{ loading() ? 'Looking up…' : 'Find my booking' }}</button>
        </form>
      } @else if (booking(); as b) {
        @if (view() === 'cancelled') {
          <app-alert kind="success" title="Your booking has been cancelled">
            Booking {{ b.reference }} for {{ b.hotel.name }} ({{ date(b.checkIn) }} → {{ date(b.checkOut) }}) is cancelled and the room has been released.
            If other guests were waiting for these dates, they have now been offered the room.
          </app-alert>
        } @else if (b.status === 'CANCELLED') {
          <app-alert kind="info" title="This booking was cancelled">It no longer holds a room.</app-alert>
        } @else if (!b.cancellable) {
          <app-alert kind="warning" title="This booking can no longer be cancelled">The stay has already started.</app-alert>
        }

        @if (error(); as err) { <app-alert kind="error" title="We could not cancel the booking">{{ err.message }}</app-alert> }

        <app-booking-summary [booking]="b" />

        <div class="row actions">
          @if (view() === 'details' && b.cancellable) {
            <button type="button" class="btn btn-danger" (click)="confirmOpen.set(true)">Cancel this booking</button>
          }
          <button type="button" class="btn btn-outline" (click)="reset()">Look up another booking</button>
          <a routerLink="/hotels" class="btn btn-ghost">Find a new stay</a>
        </div>

        <app-confirm-dialog [open]="confirmOpen()" title="Cancel this booking?"
          [message]="'You are about to cancel ' + b.reference + ' at ' + b.hotel.name + '. The room will be released immediately and this cannot be undone.'"
          confirmLabel="Yes, cancel booking" cancelLabel="Keep my booking" [danger]="true" [busy]="loading()"
          (confirmed)="cancel()" (dismissed)="confirmOpen.set(false)" />
      }
    </div>
  `,
  styles: `.body { padding: 2rem 0 1rem; } .actions { margin-top: .5rem; }`,
})
export class ManageBooking {
  private readonly api = inject(Api);
  private readonly toasts = inject(Toasts);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly view = signal<'lookup' | 'details' | 'cancelled'>('lookup');
  protected readonly booking = signal<Booking | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<Problem | null>(null);
  protected readonly confirmOpen = signal(false);
  protected date = formatDate;

  protected readonly form = this.fb.group({
    reference: ['', [Validators.required, Validators.maxLength(20), Validators.pattern(/\S/)]],
    email: ['', [Validators.required, Validators.maxLength(254), Validators.pattern(EMAIL_PATTERN)]],
  });

  constructor() {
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
    this.api.lookupBooking(reference.trim().toUpperCase(), email.trim()).subscribe({
      next: (b) => { this.booking.set(b); this.view.set('details'); this.loading.set(false); },
      error: (e: Problem) => { this.error.set(e); this.loading.set(false); },
    });
  }

  protected cancel(): void {
    const b = this.booking();
    if (!b || this.loading()) return;
    this.loading.set(true);
    this.error.set(null);
    this.api.cancelBooking(b.reference, b.customerEmail).subscribe({
      next: (cancelled) => {
        this.booking.set(cancelled);
        this.view.set('cancelled');
        this.confirmOpen.set(false);
        this.loading.set(false);
        this.toasts.show('Booking cancelled.');
      },
      error: (e: Problem) => { this.error.set(e); this.confirmOpen.set(false); this.loading.set(false); },
    });
  }

  protected reset(): void {
    this.booking.set(null);
    this.error.set(null);
    this.view.set('lookup');
    this.form.controls.email.reset('');
  }
}
