/** Types mirroring the backend DTOs (see docs/API_DOCUMENTATION.md). Dates are ISO yyyy-MM-dd strings. */

export interface PriceQuote {
  nights: number;
  pricePerNight: number;
  subtotal: number;
  taxRate: number;
  taxAmount: number;
  totalAmount: number;
  currency: string;
}

export interface RoomInfo {
  roomTypeId: number;
  name: string;
  description: string;
  pricePerNight: number;
  totalRooms: number;
  maxGuests: number;
}

export interface AvailabilitySummary {
  checkIn: string;
  checkOut: string;
  nights: number;
  availableRooms: number;
  soldOut: boolean;
  quote: PriceQuote;
}

export interface Hotel {
  id: number;
  name: string;
  city: string;
  region: string;
  location: string;
  addressLine: string;
  description: string;
  starRating: number;
  amenities: string[];
  images: string[];
  room: RoomInfo;
  availability: AvailabilitySummary | null;
}

export interface HotelBrief {
  id: number;
  name: string;
  city: string;
  region: string;
  addressLine: string;
  roomTypeName: string;
  image: string | null;
}

export type BookingStatus = 'CONFIRMED' | 'CANCELLED';

export interface Booking {
  reference: string;
  status: BookingStatus;
  source: 'DIRECT' | 'WAITLIST_OFFER';
  hotel: HotelBrief;
  customerName: string;
  customerEmail: string;
  checkIn: string;
  checkOut: string;
  nights: number;
  pricePerNight: number;
  subtotal: number;
  taxRate: number;
  taxAmount: number;
  totalAmount: number;
  currency: string;
  createdAt: string;
  cancelledAt: string | null;
  cancellable: boolean;
}

export interface CreateBookingRequest {
  hotelId: number;
  checkIn: string;
  checkOut: string;
  customerName: string;
  customerEmail: string;
}

export type WaitlistStatus = 'WAITING' | 'OFFERED' | 'BOOKED' | 'EXPIRED' | 'CANCELLED';

export interface JoinWaitlistRequest extends CreateBookingRequest {}

export interface WaitlistEntry {
  reference: string;
  status: WaitlistStatus;
  hotel: HotelBrief;
  customerName: string;
  customerEmail: string;
  checkIn: string;
  checkOut: string;
  nights: number;
  queuePosition: number | null;
  offerReference: string | null;
  offerExpiresAt: string | null;
  bookingReference: string | null;
  createdAt: string;
}

export type OfferStatus = 'PENDING' | 'ACCEPTED' | 'DECLINED' | 'EXPIRED';

export interface Offer {
  offerReference: string;
  status: OfferStatus;
  waitlistReference: string;
  hotel: HotelBrief;
  customerName: string;
  checkIn: string;
  checkOut: string;
  nights: number;
  quote: PriceQuote;
  offeredAt: string;
  expiresAt: string;
  secondsRemaining: number;
  bookingReference: string | null;
}

export interface FieldIssue {
  field: string;
  message: string;
}

/** Normalised error thrown by every API call (see error.interceptor.ts). */
export interface Problem {
  status: number;
  code: string;
  message: string;
  fieldErrors: FieldIssue[];
}

export interface SearchParams {
  location?: string;
  checkIn?: string;
  checkOut?: string;
}
