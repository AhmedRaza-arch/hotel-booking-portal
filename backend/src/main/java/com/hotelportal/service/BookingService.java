package com.hotelportal.service;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.BookingDtos.CreateBookingRequest;
import com.hotelportal.dto.PriceQuote;
import com.hotelportal.entity.Booking;
import com.hotelportal.entity.BookingSource;
import com.hotelportal.entity.BookingStatus;
import com.hotelportal.entity.RoomType;
import com.hotelportal.exception.ApiException;
import com.hotelportal.repository.BookingRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    static final String NOT_FOUND_MESSAGE = "No booking found for this reference and email address.";

    private final BookingRepository bookings;
    private final RoomTypeLocker locker;
    private final AvailabilityService availability;
    private final PricingService pricing;
    private final StayRules stayRules;
    private final ReferenceGenerator references;
    private final WaitlistProcessor waitlistProcessor;
    private final DtoMapper mapper;
    private final Clock clock;

    public BookingService(BookingRepository bookings, RoomTypeLocker locker, AvailabilityService availability,
                          PricingService pricing, StayRules stayRules, ReferenceGenerator references,
                          WaitlistProcessor waitlistProcessor, DtoMapper mapper, Clock clock) {
        this.bookings = bookings;
        this.locker = locker;
        this.availability = availability;
        this.pricing = pricing;
        this.stayRules = stayRules;
        this.references = references;
        this.waitlistProcessor = waitlistProcessor;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * Creates a booking. Concurrency: the room-type row is locked FIRST (FOR UPDATE); availability is then counted
     * and the booking inserted inside the same transaction, so two simultaneous requests for the last room are
     * serialised and the second one sees the first one's committed booking and is rejected.
     */
    @Transactional
    public BookingResponse create(CreateBookingRequest req) {
        stayRules.validate(req.checkIn(), req.checkOut());           // pure validation, no DB access
        RoomType roomType = locker.lockByHotel(req.hotelId());      // first DB access: take the lock
        if (availability.availableRooms(roomType, req.checkIn(), req.checkOut()) < 1) {
            throw ApiException.conflict("ROOM_UNAVAILABLE",
                    "No rooms are available for the selected dates. You can join the cancellation waitlist instead.");
        }
        Booking booking = persistBooking(roomType, req.customerName(), req.customerEmail(),
                req.checkIn(), req.checkOut(), BookingSource.DIRECT);
        return mapper.booking(booking);
    }

    /**
     * Inserts a CONFIRMED booking with a backend-calculated price. The caller MUST already hold the room-type lock
     * and have verified availability (used by {@link #create} and by waitlist offer acceptance).
     */
    @Transactional
    public Booking persistBooking(RoomType roomType, String name, String email, LocalDate checkIn,
                                  LocalDate checkOut, BookingSource source) {
        PriceQuote q = pricing.quote(roomType, checkIn, checkOut);
        Booking booking = new Booking(references.newBookingReference(), roomType, name.trim(), normalizeEmail(email),
                checkIn, checkOut, q.nights(), q.pricePerNight(), q.subtotal(), q.taxRate(), q.taxAmount(),
                q.totalAmount(), source, Instant.now(clock));
        return bookings.save(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse lookup(String reference, String email) {
        Booking booking = bookings.findByReference(normalizeReference(reference))
                .filter(b -> b.getCustomerEmail().equalsIgnoreCase(email.trim()))
                .orElseThrow(() -> ApiException.notFound(NOT_FOUND_MESSAGE));
        return mapper.booking(booking);
    }

    /**
     * Cancels a booking, releases its rooms and triggers waitlist processing, all in ONE transaction.
     * Ownership is checked through a projection query (no Booking entity is loaded before the lock), then the
     * room-type lock is taken, and only then is the booking loaded fresh - so two simultaneous cancellations of the
     * same booking cannot both succeed, and the inventory is released exactly once.
     */
    @Transactional
    public BookingResponse cancel(String reference, String email) {
        String ref = normalizeReference(reference);
        Long roomTypeId = bookings.findRoomTypeIdByReferenceAndEmail(ref, email.trim())
                .orElseThrow(() -> ApiException.notFound(NOT_FOUND_MESSAGE));
        RoomType roomType = locker.lockById(roomTypeId);
        Booking booking = bookings.findByReference(ref).orElseThrow(() -> ApiException.notFound(NOT_FOUND_MESSAGE));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw ApiException.conflict("ALREADY_CANCELLED", "This booking has already been cancelled.");
        }
        if (booking.getCheckIn().isBefore(stayRules.today())) {
            throw ApiException.conflict("NOT_CANCELLABLE",
                    "This booking can no longer be cancelled because the stay has already started.");
        }
        booking.cancel(Instant.now(clock));
        bookings.saveAndFlush(booking);

        waitlistProcessor.processQueue(roomType);   // may create offers that hold the room just released
        return mapper.booking(booking);
    }

    static String normalizeReference(String reference) {
        return reference.trim().toUpperCase(Locale.ROOT);
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
