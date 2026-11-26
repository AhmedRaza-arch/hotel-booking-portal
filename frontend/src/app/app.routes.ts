import { Routes } from '@angular/router';
import { BookingConfirmation } from './pages/booking-confirmation';
import { BookingForm } from './pages/booking-form';
import { HotelDetail } from './pages/hotel-detail';
import { Home } from './pages/home';
import { ManageBooking } from './pages/manage-booking';
import { NotFound } from './pages/not-found';
import { SearchResults } from './pages/search-results';
import { WaitlistJoin } from './pages/waitlist-join';
import { WaitlistStatus } from './pages/waitlist-status';

export const routes: Routes = [
  { path: '', component: Home, title: 'Heritage Stays | Discover hotels' },
  { path: 'hotels', component: SearchResults, title: 'Hotels | Heritage Stays' },
  { path: 'hotels/:id', component: HotelDetail, title: 'Hotel | Heritage Stays' },
  { path: 'hotels/:id/book', component: BookingForm, title: 'Book your stay | Heritage Stays' },
  { path: 'hotels/:id/waitlist', component: WaitlistJoin, title: 'Cancellation waitlist | Heritage Stays' },
  { path: 'booking/confirmation', component: BookingConfirmation, title: 'Booking confirmed | Heritage Stays' },
  { path: 'manage', component: ManageBooking, title: 'Manage booking | Heritage Stays' },
  { path: 'waitlist', component: WaitlistStatus, title: 'My waitlist | Heritage Stays' },
  { path: '**', component: NotFound, title: 'Page not found | Heritage Stays' },
];
