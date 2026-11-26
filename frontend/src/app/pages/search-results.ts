import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { Api } from '../core/api';
import { Hotel, Problem } from '../core/models';
import { formatDate, nonEmpty } from '../core/util';
import { Alert } from '../shared/alert';
import { EmptyState } from '../shared/empty-state';
import { HotelCard } from '../shared/hotel-card';
import { Spinner } from '../shared/spinner';
import { StayForm, StayValue } from '../shared/stay-form';

@Component({
  selector: 'app-search-results',
  imports: [StayForm, HotelCard, Spinner, Alert, EmptyState],
  template: `
    <section class="page-head">
      <div class="container">
        <p class="eyebrow" style="color:#e8cc92">Find your stay</p>
        <h1>{{ criteria().location ? 'Hotels matching “' + criteria().location + '”' : 'All hotels' }}</h1>
        @if (hasDates()) { <p>{{ date(criteria().checkIn) }} → {{ date(criteria().checkOut) }}</p> }
      </div>
    </section>

    <div class="container body">
      <div class="card"><app-stay-form [showLocation]="true" [initial]="criteria()" submitLabel="Update search" (submitted)="search($event)" /></div>

      @if (loading()) {
        <app-spinner label="Searching hotels…" />
      } @else if (error(); as err) {
        <app-alert kind="error" [title]="err.status === 400 ? 'Please check your search' : 'We could not load the hotels'">
          {{ err.message }}
          @if (err.status !== 400) { <button type="button" class="btn btn-sm btn-outline retry" (click)="load()">Try again</button> }
        </app-alert>
      } @else if (hotels().length === 0) {
        <app-empty-state title="No hotels found" glyph="🔎" message="We could not find a hotel for that destination. Try a city such as Mumbai, Goa, Jaipur, Udaipur, Alappuzha or Manali.">
          <button type="button" class="btn btn-outline" (click)="clear()">Show all hotels</button>
        </app-empty-state>
      } @else {
        <p class="summary muted" aria-live="polite">
          {{ hotels().length }} {{ hotels().length === 1 ? 'hotel' : 'hotels' }} found
          @if (hasDates()) { · {{ availableCount() }} with rooms for your dates }
        </p>
        @if (hasDates() && availableCount() === 0) {
          <app-alert kind="warning" title="Everything is booked for these dates">
            Each fully booked hotel below lets you join its cancellation waitlist, or you can try different dates.
          </app-alert>
        }
        <div class="grid-cards list">
          @for (h of hotels(); track h.id) { <app-hotel-card [hotel]="h" /> }
        </div>
      }
    </div>
  `,
  styles: `
    .body { padding-top: 1.5rem; display: grid; gap: 1.5rem; }
    .summary { margin: 0; } .list { margin-top: .5rem; } .retry { margin-left: .8rem; }
  `,
})
export class SearchResults {
  private readonly api = inject(Api);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private request?: Subscription;

  protected readonly criteria = signal({ location: '', checkIn: '', checkOut: '' });
  protected readonly hotels = signal<Hotel[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<Problem | null>(null);
  protected readonly hasDates = computed(() => !!(this.criteria().checkIn && this.criteria().checkOut));
  protected readonly availableCount = computed(() => this.hotels().filter((h) => !h.availability?.soldOut).length);
  protected date = formatDate;

  constructor() {
    inject(DestroyRef).onDestroy(() => this.request?.unsubscribe());
    this.route.queryParamMap.pipe(takeUntilDestroyed()).subscribe((p) => {
      this.criteria.set({ location: p.get('location') ?? '', checkIn: p.get('checkIn') ?? '', checkOut: p.get('checkOut') ?? '' });
      this.load();
    });
  }

  protected load(): void {
    this.request?.unsubscribe();
    this.loading.set(true);
    this.error.set(null);
    this.request = this.api.searchHotels(this.criteria()).subscribe({
      next: (hotels) => { this.hotels.set(hotels); this.loading.set(false); },
      error: (e: Problem) => { this.error.set(e); this.hotels.set([]); this.loading.set(false); },
    });
  }

  protected search(v: StayValue): void {
    this.router.navigate(['/hotels'], { queryParams: nonEmpty({ ...v }) });
  }

  protected clear(): void {
    this.router.navigate(['/hotels']);
  }
}
