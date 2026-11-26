import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { Hotel, Problem } from '../core/models';
import { nonEmpty } from '../core/util';
import { Alert } from '../shared/alert';
import { EmptyState } from '../shared/empty-state';
import { HotelCard } from '../shared/hotel-card';
import { Spinner } from '../shared/spinner';
import { StayForm, StayValue } from '../shared/stay-form';

@Component({
  selector: 'app-home',
  imports: [StayForm, HotelCard, Spinner, Alert, EmptyState, RouterLink],
  template: `
    <section class="hero">
      <div class="container hero-inner">
        <p class="eyebrow">Handpicked hotels across India</p>
        <h1>Stay somewhere you will remember.</h1>
        <p class="lead">From Marine Drive sunsets to Kerala backwaters. Book directly, and if your dates are taken, our cancellation waitlist gives you a second chance.</p>
      </div>
    </section>

    <div class="container search-wrap">
      <div class="card search-card">
        <app-stay-form [showLocation]="true" submitLabel="Search hotels" (submitted)="search($event)" />
      </div>
    </div>

    <section class="section container">
      <div class="row between head">
        <div>
          <p class="eyebrow">Our collection</p>
          <h2>Featured stays</h2>
        </div>
        <a routerLink="/hotels" class="btn btn-outline">View all hotels</a>
      </div>

      @if (loading()) {
        <app-spinner label="Loading hotels…" />
      } @else if (error(); as err) {
        <app-alert kind="error" title="We could not load the hotels">
          {{ err.message }} <button type="button" class="btn btn-sm btn-outline retry" (click)="load()">Try again</button>
        </app-alert>
      } @else if (hotels().length === 0) {
        <app-empty-state title="No hotels available yet" message="Please check back soon." />
      } @else {
        <div class="grid-cards">
          @for (h of hotels(); track h.id) { <app-hotel-card [hotel]="h" /> }
        </div>
      }
    </section>

    <section class="how">
      <div class="container">
        <p class="eyebrow center">Never lose a stay to a sold-out sign</p>
        <h2 class="center">How the cancellation waitlist works</h2>
        <div class="steps">
          <div class="step"><span class="n">1</span><h3>Join in seconds</h3><p>No account needed. Give your name and email for the dates you want at a fully booked hotel.</p></div>
          <div class="step"><span class="n">2</span><h3>We watch for cancellations</h3><p>When a guest cancels, the freed room is matched to the first waitlisted request whose dates fit.</p></div>
          <div class="step"><span class="n">3</span><h3>Claim your room</h3><p>You get a time-limited offer to accept. The room is held for you while the clock runs.</p></div>
        </div>
      </div>
    </section>
  `,
  styles: `
    .hero { background: linear-gradient(180deg, rgba(15,27,45,.72), rgba(15,27,45,.9)), url('/hotels/pichola-lake-1.svg') center / cover; color: #fff; padding: 5.5rem 0 7rem; }
    .hero h1 { color: #fff; max-width: 14ch; } .hero .eyebrow { color: #e8cc92; }
    .lead { font-size: 1.15rem; color: #dbe2f0; max-width: 56ch; }
    .search-wrap { margin-top: -3.5rem; position: relative; z-index: 2; }
    .search-card { padding: 1.5rem 1.6rem; box-shadow: var(--shadow-lg); }
    .head { margin-bottom: 1.8rem; } .head h2 { margin: 0; }
    .retry { margin-left: .8rem; }
    .how { background: var(--navy); color: #fff; padding: 4rem 0; margin-top: 2rem; }
    .how h2 { color: #fff; } .how .eyebrow { color: #e8cc92; }
    .steps { display: grid; grid-template-columns: repeat(auto-fit, minmax(250px, 1fr)); gap: 1.5rem; margin-top: 2rem; }
    .step { background: rgba(255,255,255,.06); border: 1px solid rgba(255,255,255,.12); border-radius: var(--radius); padding: 1.6rem; }
    .step h3 { color: #fff; font-size: 1.3rem; } .step p { color: #c3cce0; margin: 0; }
    .n { width: 36px; height: 36px; border-radius: 50%; background: var(--gold); color: #fff; display: grid; place-items: center; font-weight: 700; margin-bottom: .9rem; }
  `,
})
export class Home {
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  protected readonly hotels = signal<Hotel[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<Problem | null>(null);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.searchHotels().subscribe({
      next: (hotels) => { this.hotels.set(hotels); this.loading.set(false); },
      error: (e: Problem) => { this.error.set(e); this.loading.set(false); },
    });
  }

  protected search(v: StayValue): void {
    this.router.navigate(['/hotels'], { queryParams: nonEmpty({ ...v }) });
  }
}
