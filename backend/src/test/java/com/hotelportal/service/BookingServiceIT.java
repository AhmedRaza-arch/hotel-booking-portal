package com.hotelportal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.BookingDtos.CreateBookingRequest;
import com.hotelportal.entity.BookingStatus;
import com.hotelportal.entity.RoomType;
import com.hotelportal.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

class BookingServiceIT extends IntegrationTestBase {

    @Test
    void createsBookingWithBackendCalculatedPriceAndCustomerFacingReference() {
        RoomType rt = createRoomType(2);

        BookingResponse b = bookingService.create(new CreateBookingRequest(hotelId(rt), day(10), day(13),
                "  Asha Rao ", "  Asha.Rao@Example.COM "));

        assertThat(b.reference()).matches("HB-[A-HJ-NP-Z2-9]{8}");
        assertThat(b.status()).isEqualTo("CONFIRMED");
        assertThat(b.nights()).isEqualTo(3);
        assertThat(b.subtotal()).isEqualByComparingTo("15000.00");
        assertThat(b.taxAmount()).isEqualByComparingTo("1800.00");
        assertThat(b.totalAmount()).isEqualByComparingTo("16800.00");
        assertThat(b.customerName()).isEqualTo("Asha Rao");
        assertThat(b.customerEmail()).isEqualTo("asha.rao@example.com");
        assertThat(b.cancellable()).isTrue();
        assertThat(b.hotel().name()).isEqualTo("Test Hotel");
        assertThat(bookingRepo.count()).isEqualTo(1);
    }

    @Test
    void referencesAreUnique() {
        RoomType rt = createRoomType(5);
        String r1 = book(rt, 10, 11, "a@example.com").reference();
        String r2 = book(rt, 10, 11, "b@example.com").reference();
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void rejectsCheckInInThePastAndStoresNothing() {
        RoomType rt = createRoomType(1);
        assertApiError("VALIDATION_ERROR", () -> book(rt, -1, 2, "a@example.com"));
        assertThat(bookingRepo.count()).isZero();
    }

    @Test
    void rejectsCheckOutThatIsNotAfterCheckIn() {
        RoomType rt = createRoomType(1);
        assertApiError("VALIDATION_ERROR", () -> book(rt, 5, 5, "a@example.com"));
        assertApiError("VALIDATION_ERROR", () -> book(rt, 5, 3, "a@example.com"));
    }

    @Test
    void rejectsUnknownHotel() {
        createRoomType(1);
        assertApiError("NOT_FOUND", () -> bookingService.create(
                new CreateBookingRequest(999_999L, day(5), day(6), "A", "a@example.com")));
    }

    @Test
    void rejectsBookingWhenFullyBooked() {
        RoomType rt = createRoomType(1);
        book(rt, 10, 13, "a@example.com");

        assertApiError("ROOM_UNAVAILABLE", () -> book(rt, 11, 12, "b@example.com"));
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CONFIRMED)).isEqualTo(1);
    }

    @Test
    void allowsBackToBackStaysOnTheSameRoom() {
        RoomType rt = createRoomType(1);
        book(rt, 10, 13, "a@example.com");
        BookingResponse next = book(rt, 13, 15, "b@example.com");   // check-in on the other guest's check-out day
        assertThat(next.status()).isEqualTo("CONFIRMED");
    }

    @Test
    void lookupRequiresMatchingReferenceAndEmail() {
        RoomType rt = createRoomType(1);
        BookingResponse b = book(rt, 10, 12, "owner@example.com");

        assertThat(bookingService.lookup(b.reference().toLowerCase(), " OWNER@example.com ").reference()).isEqualTo(b.reference());
        assertApiError("NOT_FOUND", () -> bookingService.lookup(b.reference(), "someone.else@example.com"));
        assertApiError("NOT_FOUND", () -> bookingService.lookup("HB-DOESNOTEXIST", "owner@example.com"));
    }

    @Test
    void cancellationReleasesInventory() {
        RoomType rt = createRoomType(1);
        BookingResponse b = book(rt, 10, 13, "a@example.com");
        assertApiError("ROOM_UNAVAILABLE", () -> book(rt, 10, 13, "b@example.com"));

        BookingResponse cancelled = bookingService.cancel(b.reference(), "a@example.com");

        assertThat(cancelled.status()).isEqualTo("CANCELLED");
        assertThat(cancelled.cancelledAt()).isNotNull();
        assertThat(cancelled.cancellable()).isFalse();
        assertThat(book(rt, 10, 13, "b@example.com").status()).isEqualTo("CONFIRMED");
    }

    @Test
    void duplicateCancellationIsRejectedAndDoesNotReleaseInventoryTwice() {
        RoomType rt = createRoomType(1);
        BookingResponse a = book(rt, 10, 13, "a@example.com");
        bookingService.cancel(a.reference(), "a@example.com");
        book(rt, 10, 13, "b@example.com");                         // takes the released room

        assertApiError("ALREADY_CANCELLED", () -> bookingService.cancel(a.reference(), "a@example.com"));

        // If inventory had been "released" a second time, this would wrongly succeed.
        assertApiError("ROOM_UNAVAILABLE", () -> book(rt, 10, 13, "c@example.com"));
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CONFIRMED)).isEqualTo(1);
    }

    @Test
    void cancellationWithWrongEmailIsRejectedAndLeavesBookingUntouched() {
        RoomType rt = createRoomType(1);
        BookingResponse b = book(rt, 10, 13, "a@example.com");

        assertApiError("NOT_FOUND", () -> bookingService.cancel(b.reference(), "thief@example.com"));

        assertThat(bookingService.lookup(b.reference(), "a@example.com").status()).isEqualTo("CONFIRMED");
    }

    @Test
    void cannotCancelAStayThatHasAlreadyStarted() {
        RoomType rt = createRoomType(1);
        String ref = seedBooking(rt, day(-1), day(2), "a@example.com").getReference();

        assertApiError("NOT_CANCELLABLE", () -> bookingService.cancel(ref, "a@example.com"));
        assertThat(bookingService.lookup(ref, "a@example.com").cancellable()).isFalse();
    }
}
