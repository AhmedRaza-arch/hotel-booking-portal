package com.hotelportal.service;

import com.hotelportal.entity.BookingStatus;
import com.hotelportal.entity.OfferStatus;
import com.hotelportal.entity.RoomType;
import com.hotelportal.repository.BookingOfferRepository;
import com.hotelportal.repository.BookingRepository;
import com.hotelportal.repository.DateRange;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

/**
 * Inventory model: a room category has a fixed capacity. For every NIGHT in the requested stay we count how many
 * CONFIRMED bookings plus live (PENDING, unexpired) waitlist offers occupy that night. Rooms available for the stay
 * = capacity - the busiest night. Counting per night (instead of "how many bookings overlap the range") is what
 * keeps the result correct when overlapping bookings never overlap each other.
 *
 * <p>This method only READS. Any code that goes on to write must first hold the room-type row lock
 * (see {@link RoomTypeLocker}) so the count cannot change between the check and the insert.
 */
@Service
public class AvailabilityService {

    private final BookingRepository bookings;
    private final BookingOfferRepository offers;
    private final Clock clock;

    public AvailabilityService(BookingRepository bookings, BookingOfferRepository offers, Clock clock) {
        this.bookings = bookings;
        this.offers = offers;
        this.clock = clock;
    }

    public int availableRooms(RoomType roomType, LocalDate checkIn, LocalDate checkOut) {
        return availableRooms(roomType, checkIn, checkOut, -1L);
    }

    /** @param ignoreOfferId an offer whose own hold must not count (used when that offer is being accepted) */
    public int availableRooms(RoomType roomType, LocalDate checkIn, LocalDate checkOut, Long ignoreOfferId) {
        int nights = (int) ChronoUnit.DAYS.between(checkIn, checkOut);
        int[] occupied = new int[nights];

        for (DateRange r : bookings.findOverlapping(roomType.getId(), BookingStatus.CONFIRMED, checkIn, checkOut)) {
            mark(occupied, checkIn, checkOut, r);
        }
        Instant now = Instant.now(clock);
        for (DateRange r : offers.findHoldsOverlapping(roomType.getId(), OfferStatus.PENDING, now, ignoreOfferId,
                checkIn, checkOut)) {
            mark(occupied, checkIn, checkOut, r);
        }

        int peak = 0;
        for (int n : occupied) {
            peak = Math.max(peak, n);
        }
        return Math.max(0, roomType.getTotalRooms() - peak);
    }

    private static void mark(int[] occupied, LocalDate reqIn, LocalDate reqOut, DateRange stay) {
        LocalDate from = stay.getCheckIn().isAfter(reqIn) ? stay.getCheckIn() : reqIn;
        LocalDate to = stay.getCheckOut().isBefore(reqOut) ? stay.getCheckOut() : reqOut;
        for (LocalDate night = from; night.isBefore(to); night = night.plusDays(1)) {
            occupied[(int) ChronoUnit.DAYS.between(reqIn, night)]++;
        }
    }
}
