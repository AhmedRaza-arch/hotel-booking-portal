import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Booking, CreateBookingRequest, Hotel, JoinWaitlistRequest, Offer, PriceQuote, SearchParams, WaitlistEntry,
} from './models';

/** All backend calls. Every URL is relative (/api/...): in development the Angular dev server proxies it to Spring Boot. */
@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  // ---- hotels
  searchHotels(params: SearchParams = {}): Observable<Hotel[]> {
    return this.http.get<Hotel[]>('/api/hotels', { params: this.clean(params) });
  }

  getHotel(id: number, dates?: { checkIn?: string; checkOut?: string }): Observable<Hotel> {
    return this.http.get<Hotel>(`/api/hotels/${id}`, { params: this.clean(dates ?? {}) });
  }

  getQuote(id: number, checkIn: string, checkOut: string): Observable<PriceQuote> {
    return this.http.get<PriceQuote>(`/api/hotels/${id}/quote`, { params: this.clean({ checkIn, checkOut }) });
  }

  // ---- bookings
  createBooking(body: CreateBookingRequest): Observable<Booking> {
    return this.http.post<Booking>('/api/bookings', body);
  }

  lookupBooking(reference: string, email: string): Observable<Booking> {
    return this.http.post<Booking>('/api/bookings/lookup', { reference, email });
  }

  cancelBooking(reference: string, email: string): Observable<Booking> {
    return this.http.post<Booking>(`/api/bookings/${encodeURIComponent(reference)}/cancel`, { email });
  }

  // ---- waitlist
  joinWaitlist(body: JoinWaitlistRequest): Observable<WaitlistEntry> {
    return this.http.post<WaitlistEntry>('/api/waitlist', body);
  }

  lookupWaitlist(reference: string, email: string): Observable<WaitlistEntry> {
    return this.http.post<WaitlistEntry>('/api/waitlist/lookup', { reference, email });
  }

  leaveWaitlist(reference: string, email: string): Observable<WaitlistEntry> {
    return this.http.post<WaitlistEntry>(`/api/waitlist/${encodeURIComponent(reference)}/leave`, { email });
  }

  // ---- offers
  lookupOffer(offerReference: string, email: string): Observable<Offer> {
    return this.http.post<Offer>('/api/offers/lookup', { offerReference, email });
  }

  acceptOffer(offerReference: string, email: string): Observable<Booking> {
    return this.http.post<Booking>(`/api/offers/${encodeURIComponent(offerReference)}/accept`, { email });
  }

  declineOffer(offerReference: string, email: string): Observable<Offer> {
    return this.http.post<Offer>(`/api/offers/${encodeURIComponent(offerReference)}/decline`, { email });
  }

  private clean(values: object): HttpParams {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(values as Record<string, string | undefined>)) {
      if (value !== undefined && value !== null && value.trim() !== '') params = params.set(key, value.trim());
    }
    return params;
  }
}
