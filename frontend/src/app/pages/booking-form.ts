import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { combineLatest } from 'rxjs';
import { Api } from '../core/api';
import { Hotel, Problem } from '../core/models';
import { applyServerErrors, controlMessage, EMAIL_PATTERN, formatDate, imageUrl } from '../core/util';
import { Alert } from '../shared/alert';
import { EmptyState } from '../shared/empty-state';
import { PriceBreakdown } from '../shared/price-breakdown';
import { Spinner } from '../shared/spinner';

@Component({
  selector: 'app-booking-form',
  imports: [ReactiveFormsModule, RouterLink, PriceBreakdown, Spinner, Alert, EmptyState],
  template: `
    <section class="page-head">
      <div class="container">
        <p class="eyebrow" style="color:#e8cc92">Secure your room</p>
        <h1>Complete your booking</h1>
      </div>
    </section>

    <div class="container body">
      @if (loading()) {
        <app-spinner label="Preparing your booking…" />
      } @else if (loadError(); as err) {
        <app-empty-state title="We could not start this booking" [message]="err.message">
          <a routerLink="/hotels" class="btn btn-primary">Browse hotels</a>
        </app-empty-state>
      } @else if (hotel(); as h) {
        @let av = h.availability!;
        <div class="two-col">
          <section class="card">
            <ol class="steps" aria-label="Booking progress">
              <li [class.on]="step() === 'details'"><span>1</span> Your details</li>
              <li [class.on]="step() === 'review'"><span>2</span> Review &amp; confirm</li>
            </ol>

            @if (av.soldOut) {
              <app-alert kind="warning" title="These dates have just been taken">
                No rooms are available for your selected dates any more. You can join the cancellation waitlist instead.
              </app-alert>
              <a class="btn btn-gold" [routerLink]="['/hotels', h.id, 'waitlist']" [queryParams]="{ checkIn: av.checkIn, checkOut: av.checkOut }">Join the waitlist</a>
            } @else {
              @if (submitError(); as err) {
                <app-alert kind="error" [title]="err.code === 'ROOM_UNAVAILABLE' ? 'Sorry, the last room was just booked' : 'We could not complete your booking'">
                  {{ err.message }}
                  @if (err.code === 'ROOM_UNAVAILABLE') {
                    <div><a [routerLink]="['/hotels', h.id, 'waitlist']" [queryParams]="{ checkIn: av.checkIn, checkOut: av.checkOut }">Join the cancellation waitlist →</a></div>
                  }
                </app-alert>
              }

              @if (step() === 'details') {
                <form [formGroup]="form" (ngSubmit)="review()" novalidate class="stack">
                  <h2>Who is staying?</h2>
                  <div class="field">
                    <label for="bk-name">Full name</label>
                    <input id="bk-name" formControlName="customerName" autocomplete="name" maxlength="100" [class.invalid]="msg('customerName', 'Name')" />
                    @if (msg('customerName', 'Name'); as m) { <span class="error" role="alert">{{ m }}</span> }
                  </div>
                  <div class="field">
                    <label for="bk-email">Email address</label>
                    <input id="bk-email" type="email" formControlName="customerEmail" autocomplete="email" maxlength="254" [class.invalid]="msg('customerEmail', 'Email')" />
                    <span class="hint">Your booking reference and this email are needed to view or cancel the booking.</span>
                    @if (msg('customerEmail', 'Email'); as m) { <span class="error" role="alert">{{ m }}</span> }
                  </div>
                  <button type="submit" class="btn btn-primary">Review booking</button>
                </form>
              } @else {
                <div class="stack">
                  <h2>Review your booking</h2>
                  <dl class="kv">
                    <dt>Hotel</dt><dd>{{ h.name }}</dd>
                    <dt>Room</dt><dd>1 × {{ h.room.name }}</dd>
                    <dt>Check-in</dt><dd>{{ date(av.checkIn) }}</dd>
                    <dt>Check-out</dt><dd>{{ date(av.checkOut) }}</dd>
                    <dt>Guest</dt><dd>{{ form.controls.customerName.value }}</dd>
                    <dt>Email</dt><dd>{{ form.controls.customerEmail.value }}</dd>
                  </dl>
                  <app-alert kind="info">The total below is calculated by our booking system. No payment is taken in this demo.</app-alert>
                  <div class="row">
                    <button type="button" class="btn btn-ghost" (click)="step.set('details')" [disabled]="submitting()">Edit details</button>
                    <button type="button" class="btn btn-gold" (click)="confirm()" [disabled]="submitting()">
                      {{ submitting() ? 'Confirming…' : 'Confirm booking · ' + total() }}
                    </button>
                  </div>
                </div>
              }
            }
          </section>

          <aside class="card sticky" aria-label="Booking summary">
            <img [src]="img(h.images[0])" [alt]="h.name" width="600" height="400" />
            <p class="eyebrow">{{ h.location }}</p>
            <h3>{{ h.name }}</h3>
            <p class="small muted">{{ date(av.checkIn) }} → {{ date(av.checkOut) }}</p>
            <app-price-breakdown [quote]="av.quote" />
          </aside>
        </div>
      }
    </div>
  `,
  styles: `
    .body { padding-top: 2rem; }
    .steps { list-style: none; display: flex; gap: 1.5rem; padding: 0; margin: 0 0 1.5rem; color: var(--muted); font-weight: 600; font-size: .9rem; }
    .steps li { display: flex; align-items: center; gap: .5rem; }
    .steps span { width: 26px; height: 26px; border-radius: 50%; border: 2px solid var(--line); display: grid; place-items: center; font-size: .8rem; }
    .steps li.on { color: var(--navy); } .steps li.on span { background: var(--navy); border-color: var(--navy); color: #fff; }
    aside img { border-radius: 10px; width: 100%; aspect-ratio: 3 / 2; object-fit: cover; margin-bottom: 1rem; }
    aside h3 { margin-bottom: .2rem; }
  `,
})
export class BookingForm {
  private readonly api = inject(Api);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly hotel = signal<Hotel | null>(null);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<Problem | null>(null);
  protected readonly submitError = signal<Problem | null>(null);
  protected readonly submitting = signal(false);
  protected readonly step = signal<'details' | 'review'>('details');

  protected readonly form = this.fb.group({
    customerName: ['', [Validators.required, Validators.maxLength(100), Validators.pattern(/\S/)]],
    customerEmail: ['', [Validators.required, Validators.maxLength(254), Validators.pattern(EMAIL_PATTERN)]],
  });

  protected readonly total = computed(() => {
    const q = this.hotel()?.availability?.quote;
    return q ? new Intl.NumberFormat('en-IN', { style: 'currency', currency: q.currency }).format(q.totalAmount) : '';
  });
  protected img = imageUrl;
  protected date = formatDate;

  constructor() {
    combineLatest([this.route.paramMap, this.route.queryParamMap]).pipe(takeUntilDestroyed()).subscribe(([params, query]) => {
      const id = Number(params.get('id'));
      const checkIn = query.get('checkIn');
      const checkOut = query.get('checkOut');
      if (!checkIn || !checkOut) {
        this.router.navigate(['/hotels', id]);          // dates are needed to book: send the user back to choose them
        return;
      }
      this.api.getHotel(id, { checkIn, checkOut }).subscribe({
        next: (h) => { this.hotel.set(h); this.loading.set(false); },
        error: (e: Problem) => { this.loadError.set(e); this.loading.set(false); },
      });
    });
  }

  protected msg(name: 'customerName' | 'customerEmail', label: string): string | null {
    return controlMessage(this.form.controls[name], label);
  }

  protected review(): void {
    this.form.markAllAsTouched();
    this.submitError.set(null);
    if (this.form.valid) this.step.set('review');
  }

  protected confirm(): void {
    const av = this.hotel()?.availability;
    const h = this.hotel();
    if (!h || !av || this.submitting()) return;
    this.submitting.set(true);
    this.submitError.set(null);
    this.api.createBooking({
      hotelId: h.id, checkIn: av.checkIn, checkOut: av.checkOut,
      customerName: this.form.controls.customerName.value.trim(),
      customerEmail: this.form.controls.customerEmail.value.trim(),
    }).subscribe({
      next: (booking) => this.router.navigate(['/booking/confirmation'], { state: { booking } }),
      error: (e: Problem) => {
        this.submitting.set(false);
        if (e.code === 'VALIDATION_ERROR' && applyServerErrors(this.form, e)) {
          this.step.set('details');
        } else {
          this.submitError.set(e);
        }
      },
    });
  }
}
