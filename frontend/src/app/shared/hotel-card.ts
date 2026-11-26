import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Hotel } from '../core/models';
import { formatMoney, imageUrl } from '../core/util';

@Component({
  selector: 'app-hotel-card',
  imports: [RouterLink],
  template: `
    @let h = hotel();
    <article class="card-hotel fade-in" [class.sold]="h.availability?.soldOut">
      <a [routerLink]="['/hotels', h.id]" [queryParams]="dateParams()" class="photo" [attr.aria-label]="'View ' + h.name">
        <img [src]="img(h.images[0])" [alt]="h.name + ' exterior'" loading="lazy" width="600" height="400" />
        <span class="stars" [attr.aria-label]="h.starRating + ' star hotel'">{{ '★'.repeat(h.starRating) }}</span>
        @if (h.availability?.soldOut) { <span class="ribbon">Sold out for your dates</span> }
      </a>
      <div class="content">
        <p class="loc">{{ h.location }}</p>
        <h3><a [routerLink]="['/hotels', h.id]" [queryParams]="dateParams()">{{ h.name }}</a></h3>
        <p class="desc">{{ h.description }}</p>
        <ul class="chips" aria-label="Amenities">
          @for (a of h.amenities.slice(0, 3); track a) { <li>{{ a }}</li> }
        </ul>

        @if (h.availability; as av) {
          @if (av.soldOut) {
            <div class="waitnote">
              <p>Unfortunately, no rooms are currently available for your selected dates. Don't give up on your stay! Join our cancellation waitlist and get an opportunity to book if a room becomes available.</p>
              <a class="btn btn-outline btn-block" [routerLink]="['/hotels', h.id, 'waitlist']" [queryParams]="dateParams()">Join the waitlist</a>
            </div>
          } @else {
            <div class="foot">
              <div>
                <div class="price">{{ money(av.quote.totalAmount) }}</div>
                <div class="small muted">{{ av.nights }} {{ av.nights === 1 ? 'night' : 'nights' }} incl. taxes · {{ money(h.room.pricePerNight) }}/night</div>
                @if (av.availableRooms <= 2) { <div class="few">Only {{ av.availableRooms }} {{ av.availableRooms === 1 ? 'room' : 'rooms' }} left</div> }
              </div>
              <a class="btn btn-primary" [routerLink]="['/hotels', h.id]" [queryParams]="dateParams()">View &amp; book</a>
            </div>
          }
        } @else {
          <div class="foot">
            <div>
              <div class="price">{{ money(h.room.pricePerNight) }}</div>
              <div class="small muted">per night · {{ h.room.name }}</div>
            </div>
            <a class="btn btn-primary" [routerLink]="['/hotels', h.id]">View details</a>
          </div>
        }
      </div>
    </article>
  `,
  styles: `
    .card-hotel { background: var(--paper); border: 1px solid var(--line); border-radius: var(--radius); overflow: hidden; box-shadow: var(--shadow); display: flex; flex-direction: column; height: 100%; transition: transform .25s ease, box-shadow .25s ease; }
    .card-hotel:hover { transform: translateY(-4px); box-shadow: var(--shadow-lg); }
    .photo { position: relative; display: block; aspect-ratio: 3 / 2; overflow: hidden; background: #ddd; }
    .photo img { width: 100%; height: 100%; object-fit: cover; transition: transform .6s ease; }
    .card-hotel:hover .photo img { transform: scale(1.04); }
    .stars { position: absolute; left: .9rem; top: .9rem; background: rgba(15, 27, 45, .78); color: #e8cc92; padding: .2rem .65rem; border-radius: 999px; font-size: .8rem; letter-spacing: .1em; }
    .ribbon { position: absolute; left: 0; right: 0; bottom: 0; background: rgba(179, 54, 47, .92); color: #fff; font-weight: 600; font-size: .82rem; padding: .45rem 1rem; }
    .content { padding: 1.3rem 1.4rem 1.4rem; display: flex; flex-direction: column; flex: 1; }
    .loc { text-transform: uppercase; letter-spacing: .12em; font-size: .72rem; font-weight: 600; color: var(--gold-dark); margin-bottom: .3rem; }
    h3 { margin-bottom: .45rem; } h3 a { text-decoration: none; color: inherit; } h3 a:hover { color: var(--gold-dark); }
    .desc { color: var(--muted); font-size: .92rem; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
    .chips { list-style: none; margin: 0 0 1.1rem; padding: 0; display: flex; flex-wrap: wrap; gap: .4rem; }
    .chips li { background: var(--gold-soft); color: #6d5326; font-size: .75rem; padding: .22rem .65rem; border-radius: 999px; }
    .foot { margin-top: auto; display: flex; justify-content: space-between; align-items: flex-end; gap: 1rem; flex-wrap: wrap; }
    .price { font: 600 1.7rem var(--serif); color: var(--navy); line-height: 1; margin-bottom: .2rem; }
    .few { color: var(--err); font-size: .8rem; font-weight: 600; margin-top: .25rem; }
    .waitnote { margin-top: auto; background: var(--warn-bg); border: 1px solid #efd9a4; border-radius: 12px; padding: .95rem 1rem; }
    .waitnote p { font-size: .86rem; color: #5e410a; margin-bottom: .8rem; }
  `,
})
export class HotelCard {
  readonly hotel = input.required<Hotel>();
  protected readonly dateParams = computed(() => {
    const av = this.hotel().availability;
    return av ? { checkIn: av.checkIn, checkOut: av.checkOut } : {};
  });
  protected img = imageUrl;
  protected money(v: number): string {
    return formatMoney(v, 'INR', 0);
  }
}
