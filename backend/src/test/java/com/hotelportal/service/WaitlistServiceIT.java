package com.hotelportal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.WaitlistDtos.OfferResponse;
import com.hotelportal.dto.WaitlistDtos.WaitlistEntryResponse;
import com.hotelportal.entity.BookingStatus;
import com.hotelportal.entity.OfferStatus;
import com.hotelportal.entity.RoomType;
import com.hotelportal.support.IntegrationTestBase;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class WaitlistServiceIT extends IntegrationTestBase {

    private WaitlistEntryResponse status(WaitlistEntryResponse e, String email) {
        return waitlistService.lookup(e.reference(), email);
    }

    // ------------------------------------------------------------------ joining

    @Test
    void joiningAFullyBookedStayCreatesWaitingEntriesInQueueOrder() {
        RoomType rt = createRoomType(1);
        book(rt, 10, 13, "owner@example.com");

        WaitlistEntryResponse first = join(rt, 10, 13, "w1@example.com");
        clock.advance(Duration.ofSeconds(5));
        WaitlistEntryResponse second = join(rt, 11, 12, "w2@example.com");

        assertThat(first.reference()).matches("WL-[A-HJ-NP-Z2-9]{8}");
        assertThat(first.status()).isEqualTo("WAITING");
        assertThat(first.queuePosition()).isEqualTo(1);
        assertThat(second.queuePosition()).isEqualTo(2);
        assertThat(first.nights()).isEqualTo(3);
    }

    @Test
    void joiningIsRejectedWhileRoomsAreStillAvailable() {
        RoomType rt = createRoomType(2);
        book(rt, 10, 13, "owner@example.com");
        assertApiError("ROOMS_AVAILABLE", () -> join(rt, 10, 13, "w@example.com"));
        assertThat(waitlistRepo.count()).isZero();
    }

    @Test
    void joiningTwiceForTheSameStayIsRejected() {
        RoomType rt = createRoomType(1);
        book(rt, 10, 13, "owner@example.com");
        join(rt, 10, 13, "w@example.com");
        assertApiError("ALREADY_ON_WAITLIST", () -> join(rt, 10, 13, "W@Example.com"));
    }

    @Test
    void joiningValidatesDates() {
        RoomType rt = createRoomType(1);
        assertApiError("VALIDATION_ERROR", () -> join(rt, -2, 3, "w@example.com"));
        assertApiError("VALIDATION_ERROR", () -> join(rt, 5, 5, "w@example.com"));
    }

    @Test
    void waitlistStatusIsOnlyVisibleToTheOwner() {
        RoomType rt = createRoomType(1);
        book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w = join(rt, 10, 13, "w@example.com");
        assertApiError("NOT_FOUND", () -> waitlistService.lookup(w.reference(), "other@example.com"));
    }

    // ------------------------------------------------------------------ cancellation triggers an offer

    @Test
    void cancellationOffersTheFreedRoomToAWaitingCustomerAndHoldsIt() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w = join(rt, 10, 13, "w@example.com");

        bookingService.cancel(owner.reference(), "owner@example.com");

        WaitlistEntryResponse after = status(w, "w@example.com");
        assertThat(after.status()).isEqualTo("OFFERED");
        assertThat(after.offerReference()).matches("OFR-[A-HJ-NP-Z2-9]{20}");
        assertThat(after.offerExpiresAt()).isEqualTo(clock.instant().plus(Duration.ofMinutes(30)));
        assertThat(offerRepo.count()).isEqualTo(1);

        // The offer holds the room: a stranger cannot grab it, so it cannot be oversold.
        assertApiError("ROOM_UNAVAILABLE", () -> book(rt, 10, 13, "stranger@example.com"));
    }

    @Test
    void anOverlappingButDifferentStayMatchesTheFreedNights() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 15, "owner@example.com");
        WaitlistEntryResponse w = join(rt, 12, 17, "w@example.com");     // overlaps nights 12-14

        bookingService.cancel(owner.reference(), "owner@example.com");

        assertThat(status(w, "w@example.com").status()).isEqualTo("OFFERED");
    }

    @Test
    void aStayThatDoesNotOverlapTheFreedDatesIsNotOffered() {
        RoomType rt = createRoomType(1);
        BookingResponse early = book(rt, 10, 13, "early@example.com");
        book(rt, 20, 23, "late@example.com");
        WaitlistEntryResponse w = join(rt, 20, 23, "w@example.com");

        bookingService.cancel(early.reference(), "early@example.com");

        assertThat(status(w, "w@example.com").status()).isEqualTo("WAITING");
        assertThat(offerRepo.count()).isZero();
    }

    @Test
    void partiallyFreedDatesAreNotEnoughUntilEveryRequestedNightIsFree() {
        RoomType rt = createRoomType(1);
        BookingResponse a = book(rt, 10, 13, "a@example.com");
        BookingResponse b = book(rt, 13, 16, "b@example.com");
        WaitlistEntryResponse w = join(rt, 11, 15, "w@example.com");      // needs nights 11-14

        bookingService.cancel(a.reference(), "a@example.com");            // frees 10-12 only
        assertThat(status(w, "w@example.com").status()).isEqualTo("WAITING");

        bookingService.cancel(b.reference(), "b@example.com");            // now 11-14 is entirely free
        assertThat(status(w, "w@example.com").status()).isEqualTo("OFFERED");
    }

    @Test
    void oneFreedRoomGoesToTheEarliestWaitingCustomerFirstComeFirstServed() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse first = join(rt, 10, 13, "w1@example.com");
        clock.advance(Duration.ofSeconds(10));
        WaitlistEntryResponse second = join(rt, 10, 13, "w2@example.com");

        bookingService.cancel(owner.reference(), "owner@example.com");

        assertThat(status(first, "w1@example.com").status()).isEqualTo("OFFERED");
        WaitlistEntryResponse stillWaiting = status(second, "w2@example.com");
        assertThat(stillWaiting.status()).isEqualTo("WAITING");
        assertThat(stillWaiting.queuePosition()).isEqualTo(1);
        assertThat(offerRepo.count()).isEqualTo(1);
    }

    @Test
    void anIneligibleEarlierRequestIsSkippedAndKeepsItsPlaceInTheQueue() {
        RoomType rt = createRoomType(1);
        BookingResponse a = book(rt, 10, 13, "a@example.com");
        book(rt, 13, 16, "b@example.com");
        WaitlistEntryResponse wide = join(rt, 10, 16, "wide@example.com");   // can never fit while b holds 13-15
        clock.advance(Duration.ofSeconds(10));
        WaitlistEntryResponse narrow = join(rt, 10, 13, "narrow@example.com");

        bookingService.cancel(a.reference(), "a@example.com");

        assertThat(status(narrow, "narrow@example.com").status()).isEqualTo("OFFERED");
        WaitlistEntryResponse skipped = status(wide, "wide@example.com");
        assertThat(skipped.status()).isEqualTo("WAITING");
        assertThat(skipped.queuePosition()).isEqualTo(1);
    }

    @Test
    void severalFreedRoomsProduceSeveralOffers() {
        RoomType rt = createRoomType(2);
        BookingResponse a = book(rt, 10, 13, "a@example.com");
        BookingResponse b = book(rt, 10, 13, "b@example.com");
        WaitlistEntryResponse w1 = join(rt, 10, 13, "w1@example.com");
        clock.advance(Duration.ofSeconds(1));
        WaitlistEntryResponse w2 = join(rt, 10, 13, "w2@example.com");
        clock.advance(Duration.ofSeconds(1));
        WaitlistEntryResponse w3 = join(rt, 10, 13, "w3@example.com");

        bookingService.cancel(a.reference(), "a@example.com");
        assertThat(offerRepo.count()).isEqualTo(1);
        bookingService.cancel(b.reference(), "b@example.com");

        assertThat(offerRepo.count()).isEqualTo(2);
        assertThat(status(w1, "w1@example.com").status()).isEqualTo("OFFERED");
        assertThat(status(w2, "w2@example.com").status()).isEqualTo("OFFERED");
        assertThat(status(w3, "w3@example.com").status()).isEqualTo("WAITING");
    }

    // ------------------------------------------------------------------ accepting

    @Test
    void acceptingAnOfferCreatesARecalculatedBookingAndCompletesTheEntry() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w = join(rt, 10, 13, "w@example.com");
        bookingService.cancel(owner.reference(), "owner@example.com");
        String offerRef = status(w, "w@example.com").offerReference();

        OfferResponse offer = waitlistService.lookupOffer(offerRef, "w@example.com");
        assertThat(offer.status()).isEqualTo("PENDING");
        assertThat(offer.quote().totalAmount()).isEqualByComparingTo("16800.00");
        assertThat(offer.secondsRemaining()).isEqualTo(30 * 60);

        BookingResponse booking = waitlistService.acceptOffer(offerRef, "w@example.com");

        assertThat(booking.source()).isEqualTo("WAITLIST_OFFER");
        assertThat(booking.status()).isEqualTo("CONFIRMED");
        assertThat(booking.totalAmount()).isEqualByComparingTo("16800.00");
        WaitlistEntryResponse done = status(w, "w@example.com");
        assertThat(done.status()).isEqualTo("BOOKED");
        assertThat(done.bookingReference()).isEqualTo(booking.reference());
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CONFIRMED)).isEqualTo(1);
        assertThat(available(rt, 10, 13)).isZero();               // still exactly full: not oversold
    }

    @Test
    void anOfferCannotBeAcceptedTwice() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w = join(rt, 10, 13, "w@example.com");
        bookingService.cancel(owner.reference(), "owner@example.com");
        String offerRef = status(w, "w@example.com").offerReference();
        waitlistService.acceptOffer(offerRef, "w@example.com");

        assertApiError("OFFER_ALREADY_ACCEPTED", () -> waitlistService.acceptOffer(offerRef, "w@example.com"));
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CONFIRMED)).isEqualTo(1);
    }

    @Test
    void offersAreOnlyVisibleAndAcceptableByTheirOwner() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w = join(rt, 10, 13, "w@example.com");
        bookingService.cancel(owner.reference(), "owner@example.com");
        String offerRef = status(w, "w@example.com").offerReference();

        assertApiError("NOT_FOUND", () -> waitlistService.lookupOffer(offerRef, "other@example.com"));
        assertApiError("NOT_FOUND", () -> waitlistService.acceptOffer(offerRef, "other@example.com"));
        assertApiError("NOT_FOUND", () -> waitlistService.acceptOffer("OFR-GUESSEDTOKEN", "w@example.com"));
    }

    // ------------------------------------------------------------------ expiry and decline

    @Test
    void anExpiredOfferCannotBeAcceptedAndTheRoomPassesToTheNextCustomer() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w1 = join(rt, 10, 13, "w1@example.com");
        clock.advance(Duration.ofSeconds(10));
        WaitlistEntryResponse w2 = join(rt, 10, 13, "w2@example.com");
        bookingService.cancel(owner.reference(), "owner@example.com");
        String firstOffer = status(w1, "w1@example.com").offerReference();

        clock.advance(Duration.ofMinutes(31));

        // Reported as expired immediately, before the scheduler runs, and cannot be accepted.
        assertThat(status(w1, "w1@example.com").status()).isEqualTo("EXPIRED");
        assertThat(waitlistService.lookupOffer(firstOffer, "w1@example.com").status()).isEqualTo("EXPIRED");
        assertApiError("OFFER_EXPIRED", () -> waitlistService.acceptOffer(firstOffer, "w1@example.com"));

        int expired = waitlistService.expireDueOffers();

        assertThat(expired).isEqualTo(1);
        assertThat(status(w1, "w1@example.com").status()).isEqualTo("EXPIRED");
        WaitlistEntryResponse next = status(w2, "w2@example.com");
        assertThat(next.status()).isEqualTo("OFFERED");
        assertThat(next.offerReference()).isNotEqualTo(firstOffer);
        List<OfferStatus> offerStatuses = offerRepo.findAll().stream().map(o -> o.getStatus()).toList();
        assertThat(offerStatuses).containsExactlyInAnyOrder(OfferStatus.EXPIRED, OfferStatus.PENDING);
    }

    @Test
    void anExpiredOfferReleasesItsHoldWhenNobodyElseIsWaiting() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        join(rt, 10, 13, "w@example.com");
        bookingService.cancel(owner.reference(), "owner@example.com");
        clock.advance(Duration.ofMinutes(31));

        assertThat(waitlistService.expireDueOffers()).isEqualTo(1);

        assertThat(waitlistService.expireDueOffers()).isZero();             // idempotent
        assertThat(book(rt, 10, 13, "stranger@example.com").status()).isEqualTo("CONFIRMED");
    }

    @Test
    void offersThatAreStillValidAreNotExpired() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        join(rt, 10, 13, "w@example.com");
        bookingService.cancel(owner.reference(), "owner@example.com");
        clock.advance(Duration.ofMinutes(29));

        assertThat(waitlistService.expireDueOffers()).isZero();
        assertThat(offerRepo.findAll().get(0).getStatus()).isEqualTo(OfferStatus.PENDING);
    }

    @Test
    void decliningAnOfferPassesTheRoomToTheNextCustomer() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w1 = join(rt, 10, 13, "w1@example.com");
        clock.advance(Duration.ofSeconds(10));
        WaitlistEntryResponse w2 = join(rt, 10, 13, "w2@example.com");
        bookingService.cancel(owner.reference(), "owner@example.com");
        String offerRef = status(w1, "w1@example.com").offerReference();

        OfferResponse declined = waitlistService.declineOffer(offerRef, "w1@example.com");

        assertThat(declined.status()).isEqualTo("DECLINED");
        assertThat(status(w1, "w1@example.com").status()).isEqualTo("CANCELLED");
        assertThat(status(w2, "w2@example.com").status()).isEqualTo("OFFERED");
        assertApiError("OFFER_NOT_ACTIVE", () -> waitlistService.acceptOffer(offerRef, "w1@example.com"));
    }

    @Test
    void leavingTheWaitlistWhileOfferedBehavesLikeDecliningAndWhileWaitingJustCancels() {
        RoomType rt = createRoomType(1);
        BookingResponse owner = book(rt, 10, 13, "owner@example.com");
        WaitlistEntryResponse w1 = join(rt, 10, 13, "w1@example.com");
        clock.advance(Duration.ofSeconds(10));
        WaitlistEntryResponse w2 = join(rt, 10, 13, "w2@example.com");
        clock.advance(Duration.ofSeconds(10));
        WaitlistEntryResponse w3 = join(rt, 10, 13, "w3@example.com");

        assertThat(waitlistService.leave(w3.reference(), "w3@example.com").status()).isEqualTo("CANCELLED");

        bookingService.cancel(owner.reference(), "owner@example.com");     // w1 offered
        assertThat(waitlistService.leave(w1.reference(), "w1@example.com").status()).isEqualTo("CANCELLED");

        assertThat(status(w2, "w2@example.com").status()).isEqualTo("OFFERED");   // w1's room moved on to w2
        assertApiError("INVALID_STATE", () -> waitlistService.leave(w1.reference(), "w1@example.com"));
    }

    @Test
    void aWaitlistedStayThatHasAlreadyStartedIsExpiredInsteadOfOffered() {
        RoomType rt = createRoomType(1);
        book(rt, 1, 3, "blocker@example.com");                            // makes days 1-3 fully booked
        WaitlistEntryResponse w = join(rt, 1, 3, "w@example.com");
        BookingResponse other = book(rt, 20, 22, "other@example.com");

        clock.advance(Duration.ofDays(5));                                // the requested check-in is now in the past
        bookingService.cancel(other.reference(), "other@example.com");   // any cancellation triggers queue processing

        assertThat(status(w, "w@example.com").status()).isEqualTo("EXPIRED");
        assertThat(offerRepo.count()).isZero();
    }
}
