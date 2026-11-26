package com.hotelportal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.entity.RoomType;
import com.hotelportal.support.IntegrationTestBase;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Overlap rules: half-open intervals [checkIn, checkOut) counted per night. */
class AvailabilityServiceIT extends IntegrationTestBase {

    @Test
    void emptyHotelHasFullCapacity() {
        RoomType rt = createRoomType(3);
        assertThat(available(rt, 10, 12)).isEqualTo(3);
    }

    @Test
    void checkOutDayMayBeTheNextGuestsCheckInDay() {
        RoomType rt = createRoomType(1);
        seedBooking(rt, day(10), day(15), "a@example.com");

        assertThat(available(rt, 15, 18)).isEqualTo(1);   // starts the day the other guest leaves
        assertThat(available(rt, 7, 10)).isEqualTo(1);    // ends the day the other guest arrives
    }

    @Test
    void anyOverlappingNightMakesTheRoomUnavailable() {
        RoomType rt = createRoomType(1);
        seedBooking(rt, day(10), day(15), "a@example.com");

        assertThat(available(rt, 14, 17)).isZero();       // overlaps last night only
        assertThat(available(rt, 8, 11)).isZero();        // overlaps first night only
        assertThat(available(rt, 11, 13)).isZero();       // fully inside
        assertThat(available(rt, 5, 25)).isZero();        // fully contains
    }

    @Test
    void bookingsThatNeverOverlapEachOtherAreNotDoubleCounted() {
        RoomType rt = createRoomType(2);
        seedBooking(rt, day(10), day(15), "a@example.com");
        seedBooking(rt, day(15), day(20), "b@example.com");

        // Both bookings touch the request, but never on the same night: peak occupancy is 1, so 1 room remains.
        assertThat(available(rt, 12, 18)).isEqualTo(1);
    }

    @Test
    void simultaneousBookingsReduceAvailabilityByTheirPeak() {
        RoomType rt = createRoomType(2);
        seedBooking(rt, day(10), day(15), "a@example.com");
        seedBooking(rt, day(12), day(14), "b@example.com");

        assertThat(available(rt, 10, 15)).isZero();       // nights 12 and 13 have both rooms taken
        assertThat(available(rt, 10, 12)).isEqualTo(1);
    }

    @Test
    void cancelledBookingsDoNotCountAgainstAvailability() {
        RoomType rt = createRoomType(1);
        BookingResponse booking = book(rt, 10, 13, "a@example.com");
        assertThat(available(rt, 10, 13)).isZero();

        bookingService.cancel(booking.reference(), "a@example.com");

        assertThat(available(rt, 10, 13)).isEqualTo(1);
    }

    @Test
    void liveOffersHoldARoomButExpiredOffersStopHoldingItImmediately() {
        RoomType rt = createRoomType(1);
        BookingResponse booking = book(rt, 10, 13, "a@example.com");
        join(rt, 10, 13, "w@example.com");
        bookingService.cancel(booking.reference(), "a@example.com");     // creates an offer for w@
        assertThat(available(rt, 10, 13)).isZero();                       // the offer holds the room

        clock.advance(Duration.ofMinutes(31));                            // deadline passed, scheduler has not run
        assertThat(available(rt, 10, 13)).isEqualTo(1);
    }
}
