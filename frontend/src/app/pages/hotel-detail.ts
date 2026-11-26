import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { combineLatest } from 'rxjs';
import { Api } from '../core/api';
import { Hotel, Problem } from '../core/models';
import { formatDate, formatMoney, imageUrl } from '../core/util';
import { Alert } from '../shared/alert';
import { EmptyState } from '../shared/empty-state';
import { PriceBreakdown } from '../shared/price-breakdown';
import { Spinner } from '../shared/spinner';
import { StayForm, StayValue } from '../shared/stay-form';

@Component({
  selector: 'app-hotel-detail',
  imports: [RouterLink, StayForm, PriceBreakdown, Spinner, Alert, EmptyState],
  template: `
    <div class="container wrap">
      @if (loading()) {
        <app-spinner label="Loading hotel…" />
      } @else if (error(); as err) {
        <app-empty-state [title]="err.status === 404 ? 'Hotel not found' : 'We could not load this hotel'" [message]="err.message" glyph="🏨">
          <a routerLink="/hotels" class="btn btn-primary">Browse all hotels</a>
        </app-empty-state>
      } @else if (hotel(); as h) {
        <nav class="crumbs small" aria-label="Breadcrumb"><a routerLink="/">Home</a> / <a routerLink="/hotels">Hotels</a> / <span>{{ h.name }}</span></nav>

        <div class="title">
          <div>
            <p class="eyebrow">{{ h.location }}</p>
            <h1>{{ h.name }}</h1>
            <p class="muted">{{ h.addressLine }}</p>
          </div>
          <div class="stars" [attr.aria-label]="h.starRating + ' star hotel'">{{ '★'.repeat(h.starRating) }}</div>
        </div>

        <div class="gallery">
          <img class="main" [src]="img(h.images[active()])" [alt]="h.name + ' photo ' + (active() + 1)" width="1200" height="800" />
          <div class="thumbs" role="group" aria-label="Photo gallery">
            @for (src of h.images; track src; let i = $index) {
              <button type="button" [class.on]="i === active()" (click)="active.set(i)" [attr.aria-label]="'Show photo ' + (i + 1)" [attr.aria-pressed]="i === active()">
                <img [src]="img(src)" alt="" width="300" height="200" loading="lazy" />
              </button>
            }
          </div>
        </div>

        <div class="two-col">
          <div class="stack">
            <section class="card">
              <h2>About this hotel</h2>
              <p>{{ h.description }}</p>
              <h3>Amenities</h3>
              <ul class="amenities">@for (a of h.amenities; track a) { <li><span aria-hidden="true">✓</span> {{ a }}</li> }</ul>
            </section>
            <section class="card">
              <h2>Your room</h2>
              <div class="row between">
                <div>
                  <h3>{{ h.room.name }}</h3>
                  <p class="muted">{{ h.room.description }}</p>
                  <p class="small">Sleeps up to {{ h.room.maxGuests }} guests · {{ h.room.totalRooms }} rooms in this category</p>
                </div>
                <div class="rate"><span class="amt">{{ money(h.room.pricePerNight) }}</span><span class="muted small"> / night + taxes</span></div>
              </div>
            </section>
          </div>

          <aside class="card sticky book" aria-label="Book this hotel">
            <h2>Reserve your stay</h2>
            <app-stay-form [showLocation]="false" [requireDates]="true" [initial]="dates()" submitLabel="Check availability" (submitted)="setDates($event)" />

            @if (dateError(); as msg) { <app-alert kind="error">{{ msg }}</app-alert> }

            @if (h.availability; as av) {
              <hr />
              @if (av.soldOut) {
                <app-alert kind="warning" title="Fully booked for these dates">
                  Unfortunately, no rooms are currently available for your selected dates. Don't give up on your stay! Join our cancellation waitlist and get an opportunity to book if a room becomes available.
                </app-alert>
                <a class="btn btn-gold btn-block" [routerLink]="['/hotels', h.id, 'waitlist']" [queryParams]="dateParams()">Join the cancellation waitlist</a>
              } @else {
                <p class="small"><strong>{{ av.availableRooms }}</strong> {{ av.availableRooms === 1 ? 'room' : 'rooms' }} available · {{ av.nights }} {{ av.nights === 1 ? 'night' : 'nights' }}</p>
                <app-price-breakdown [quote]="av.quote" />
                <a class="btn btn-primary btn-block" [routerLink]="['/hotels', h.id, 'book']" [queryParams]="dateParams()">Book this room</a>
              }
            } @else if (!dateError()) {
              <p class="muted small">Choose your dates to see availability and the total price.</p>
            }
          </aside>
        </div>
      }
    </div>
  `,
  styles: `
    .wrap { padding-top: 1.5rem; }
    .crumbs { margin-bottom: 1rem; color: var(--muted); } .crumbs a { color: var(--muted); }
    .title { display: flex; justify-content: space-between; align-items: flex-end; gap: 1rem; margin-bottom: 1.2rem; }
    .title h1 { margin: 0; font-size: clamp(2rem, 4vw, 3rem); }
    .stars { color: var(--gold); font-size: 1.4rem; letter-spacing: .15em; white-space: nowrap; }
    .gallery { margin-bottom: 2rem; }
    .main { width: 100%; aspect-ratio: 16 / 7; object-fit: cover; border-radius: var(--radius); box-shadow: var(--shadow); background: #ddd; }
    .thumbs { display: flex; gap: .7rem; margin-top: .7rem; }
    .thumbs button { padding: 0; border: 2px solid transparent; border-radius: 10px; overflow: hidden; cursor: pointer; background: none; width: 120px; opacity: .7; }
    .thumbs button.on, .thumbs button:hover { border-color: var(--gold); opacity: 1; }
    .thumbs img { aspect-ratio: 3 / 2; object-fit: cover; width: 100%; }
    .amenities { list-style: none; padding: 0; margin: 0; display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: .55rem 1rem; }
    .amenities li span { color: var(--ok); font-weight: 700; margin-right: .35rem; }
    .amt { font: 600 1.9rem var(--serif); color: var(--navy); }
    .rate { text-align: right; }
    .book { display: grid; gap: 1rem; } .book h2 { margin: 0; font-size: 1.6rem; }
    hr { border: 0; border-top: 1px solid var(--line); width: 100%; margin: .2rem 0; }
  `,
})
export class HotelDetail {
  private readonly api = inject(Api);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  protected readonly hotel = signal<Hotel | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<Problem | null>(null);
  protected readonly dateError = signal<string | null>(null);
  protected readonly active = signal(0);
  protected readonly dates = signal({ checkIn: '', checkOut: '' });
  protected readonly dateParams = computed(() => ({ checkIn: this.dates().checkIn, checkOut: this.dates().checkOut }));
  protected img = imageUrl;

  constructor() {
    combineLatest([this.route.paramMap, this.route.queryParamMap]).pipe(takeUntilDestroyed()).subscribe(([params, query]) => {
      this.dates.set({ checkIn: query.get('checkIn') ?? '', checkOut: query.get('checkOut') ?? '' });
      this.load(Number(params.get('id')));
    });
  }

  protected money(v: number): string {
    return formatMoney(v, 'INR', 0);
  }

  private load(id: number, ignoreDates = false): void {
    this.loading.set(this.hotel()?.id !== id);
    this.error.set(null);
    this.dateError.set(null);
    const { checkIn, checkOut } = this.dates();
    const withDates = !ignoreDates && !!(checkIn || checkOut);
    this.api.getHotel(id, withDates ? { checkIn, checkOut } : undefined).subscribe({
      next: (h) => { this.hotel.set(h); this.loading.set(false); },
      error: (e: Problem) => {
        if (e.status === 400 && withDates) {          // bad dates in the URL: still show the hotel, explain the problem
          this.load(id, true);
          this.dateError.set(e.message);
        } else {
          this.error.set(e);
          this.loading.set(false);
        }
      },
    });
  }

  protected setDates(v: StayValue): void {
    this.router.navigate([], { relativeTo: this.route, queryParams: { checkIn: v.checkIn, checkOut: v.checkOut }, queryParamsHandling: 'merge' });
  }
}
