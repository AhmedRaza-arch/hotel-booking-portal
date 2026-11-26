import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { combineLatest } from 'rxjs';
import { Api } from '../core/api';
import { Hotel, Problem, WaitlistEntry } from '../core/models';
import { Toasts } from '../core/toast';
import { applyServerErrors, controlMessage, EMAIL_PATTERN, formatDate, imageUrl } from '../core/util';
import { Alert } from '../shared/alert';
import { EmptyState } from '../shared/empty-state';
import { Spinner } from '../shared/spinner';

@Component({
  selector: 'app-waitlist-join',
  imports: [ReactiveFormsModule, RouterLink, Spinner, Alert, EmptyState],
  template: `
    <section class="page-head">
      <div class="container">
        <p class="eyebrow" style="color:#e8cc92">Cancellation waitlist</p>
        <h1>{{ entry() ? 'You are on the waitlist' : 'Join the waitlist' }}</h1>
      </div>
    </section>

    <div class="container body">
      @if (loading()) {
        <app-spinner />
      } @else if (loadError(); as err) {
        <app-empty-state title="We could not open the waitlist" [message]="err.message">
          <a routerLink="/hotels" class="btn btn-primary">Browse hotels</a>
        </app-empty-state>
      } @else if (hotel(); as h) {
        @let av = h.availability!;
        <div class="two-col">
          <section class="card stack">
            @if (entry(); as e) {
              <app-alert kind="success" title="Your request is in the queue">We will hold your place and offer you a room if one is released for your dates.</app-alert>
              <div class="center">
                <p class="muted small">Your waitlist reference</p>
                <div class="reference-chip">{{ e.reference }}</div>
                @if (e.queuePosition) { <p class="small muted" style="margin-top:.8rem">Current queue position: <strong>#{{ e.queuePosition }}</strong></p> }
              </div>
              <h3>What happens next</h3>
              <ol class="next">
                <li>If a guest cancels and the freed room fits <strong>every night</strong> of your dates, we create an offer for you.</li>
                <li>Check your status with your reference and email. An offer shows up there with a countdown.</li>
                <li>Accept before the offer expires to confirm your booking. The room is held for you until then.</li>
              </ol>
              <div class="row">
                <a class="btn btn-primary" routerLink="/waitlist" [queryParams]="{ ref: e.reference }">Check waitlist status</a>
                <a class="btn btn-ghost" routerLink="/hotels">Keep browsing</a>
              </div>
            } @else if (!av.soldOut) {
              <app-alert kind="info" title="Good news, rooms are available">
                There is no need to wait: {{ av.availableRooms }} {{ av.availableRooms === 1 ? 'room is' : 'rooms are' }} free for these dates.
              </app-alert>
              <a class="btn btn-primary" [routerLink]="['/hotels', h.id, 'book']" [queryParams]="{ checkIn: av.checkIn, checkOut: av.checkOut }">Book now</a>
            } @else {
              <app-alert kind="warning" title="Fully booked for your dates">
                Unfortunately, no rooms are currently available for your selected dates. Don't give up on your stay! Join our cancellation waitlist and get an opportunity to book if a room becomes available.
              </app-alert>
              @if (error(); as err) { <app-alert kind="error" [title]="err.code === 'ALREADY_ON_WAITLIST' ? 'Already on the waitlist' : 'We could not add you'">{{ err.message }}
                @if (err.code === 'ROOMS_AVAILABLE') { <div><a [routerLink]="['/hotels', h.id, 'book']" [queryParams]="{ checkIn: av.checkIn, checkOut: av.checkOut }">Book directly →</a></div> }
                @if (err.code === 'ALREADY_ON_WAITLIST') { <div><a routerLink="/waitlist">Check your waitlist status →</a></div> }
              </app-alert> }
              <form [formGroup]="form" (ngSubmit)="join()" novalidate class="stack">
                <div class="field">
                  <label for="wl-name">Full name</label>
                  <input id="wl-name" formControlName="customerName" autocomplete="name" maxlength="100" [class.invalid]="msg('customerName', 'Name')" />
                  @if (msg('customerName', 'Name'); as m) { <span class="error" role="alert">{{ m }}</span> }
                </div>
                <div class="field">
                  <label for="wl-email">Email address</label>
                  <input id="wl-email" type="email" formControlName="customerEmail" autocomplete="email" maxlength="254" [class.invalid]="msg('customerEmail', 'Email')" />
                  <span class="hint">No account needed. You will use this email to check your waitlist status.</span>
                  @if (msg('customerEmail', 'Email'); as m) { <span class="error" role="alert">{{ m }}</span> }
                </div>
                <button type="submit" class="btn btn-gold" [disabled]="submitting()">{{ submitting() ? 'Joining…' : 'Join the waitlist' }}</button>
              </form>
            }
          </section>

          <aside class="card sticky">
            <img [src]="img(h.images[0])" [alt]="h.name" width="600" height="400" />
            <p class="eyebrow">{{ h.location }}</p>
            <h3>{{ h.name }}</h3>
            <dl class="kv">
              <dt>Check-in</dt><dd>{{ date(av.checkIn) }}</dd>
              <dt>Check-out</dt><dd>{{ date(av.checkOut) }}</dd>
              <dt>Nights</dt><dd>{{ av.nights }}</dd>
              <dt>Room</dt><dd>{{ h.room.name }}</dd>
            </dl>
          </aside>
        </div>
      }
    </div>
  `,
  styles: `
    .body { padding-top: 2rem; }
    aside img { border-radius: 10px; width: 100%; aspect-ratio: 3 / 2; object-fit: cover; margin-bottom: 1rem; }
    .next { padding-left: 1.2rem; margin: 0; } .next li { margin-bottom: .6rem; }
  `,
})
export class WaitlistJoin {
  private readonly api = inject(Api);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toasts = inject(Toasts);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly hotel = signal<Hotel | null>(null);
  protected readonly entry = signal<WaitlistEntry | null>(null);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<Problem | null>(null);
  protected readonly error = signal<Problem | null>(null);
  protected readonly submitting = signal(false);
  protected img = imageUrl;
  protected date = formatDate;

  protected readonly form = this.fb.group({
    customerName: ['', [Validators.required, Validators.maxLength(100), Validators.pattern(/\S/)]],
    customerEmail: ['', [Validators.required, Validators.maxLength(254), Validators.pattern(EMAIL_PATTERN)]],
  });

  constructor() {
    combineLatest([this.route.paramMap, this.route.queryParamMap]).pipe(takeUntilDestroyed()).subscribe(([params, query]) => {
      const id = Number(params.get('id'));
      const checkIn = query.get('checkIn');
      const checkOut = query.get('checkOut');
      if (!checkIn || !checkOut) {
        this.router.navigate(['/hotels', id]);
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

  protected join(): void {
    this.form.markAllAsTouched();
    const h = this.hotel();
    const av = h?.availability;
    if (this.form.invalid || !h || !av || this.submitting()) return;
    this.submitting.set(true);
    this.error.set(null);
    this.api.joinWaitlist({
      hotelId: h.id, checkIn: av.checkIn, checkOut: av.checkOut,
      customerName: this.form.controls.customerName.value.trim(),
      customerEmail: this.form.controls.customerEmail.value.trim(),
    }).subscribe({
      next: (e) => { this.entry.set(e); this.submitting.set(false); this.toasts.show('You have joined the waitlist.'); },
      error: (e: Problem) => {
        this.submitting.set(false);
        if (!(e.code === 'VALIDATION_ERROR' && applyServerErrors(this.form, e))) this.error.set(e);
      },
    });
  }
}
