package com.hotelportal.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.BookingDtos.CreateBookingRequest;
import com.hotelportal.dto.WaitlistDtos.JoinWaitlistRequest;
import com.hotelportal.dto.WaitlistDtos.WaitlistEntryResponse;
import com.hotelportal.entity.Booking;
import com.hotelportal.entity.BookingSource;
import com.hotelportal.entity.Hotel;
import com.hotelportal.entity.RoomType;
import com.hotelportal.exception.ApiException;
import com.hotelportal.repository.BookingOfferRepository;
import com.hotelportal.repository.BookingRepository;
import com.hotelportal.repository.HotelRepository;
import com.hotelportal.repository.RoomTypeRepository;
import com.hotelportal.repository.WaitlistEntryRepository;
import com.hotelportal.service.AvailabilityService;
import com.hotelportal.service.BookingService;
import com.hotelportal.service.StayRules;
import com.hotelportal.service.WaitlistService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Shared setup for tests that run against the real Spring context and an in-memory database.
 * Tests are NOT wrapped in a transaction on purpose: the services open their own transactions and the
 * concurrency tests need real commits. State is wiped before every test instead.
 */
@SpringBootTest
@Import(TestClockConfig.class)
public abstract class IntegrationTestBase {

    protected static final BigDecimal PRICE = new BigDecimal("5000.00");

    @Autowired protected HotelRepository hotelRepo;
    @Autowired protected RoomTypeRepository roomTypeRepo;
    @Autowired protected BookingRepository bookingRepo;
    @Autowired protected WaitlistEntryRepository waitlistRepo;
    @Autowired protected BookingOfferRepository offerRepo;
    @Autowired protected BookingService bookingService;
    @Autowired protected WaitlistService waitlistService;
    @Autowired protected AvailabilityService availabilityService;
    @Autowired protected StayRules stayRules;
    @Autowired protected MutableClock clock;

    @BeforeEach
    protected void resetState() {
        clock.reset();
        offerRepo.deleteAll();
        waitlistRepo.deleteAll();
        bookingRepo.deleteAll();
        roomTypeRepo.deleteAll();
        hotelRepo.deleteAll();
    }

    protected RoomType createRoomType(int capacity) {
        Hotel hotel = hotelRepo.save(new Hotel("Test Hotel", "Mumbai", "Maharashtra", "1 Marine Drive",
                "A hotel used only by automated tests.", 4));
        return roomTypeRepo.save(new RoomType(hotel, "Deluxe Room", "Test room", PRICE, capacity, 2));
    }

    protected Long hotelId(RoomType roomType) {
        return roomType.getHotel().getId();
    }

    /** Date relative to "today" in the hotel's time zone. */
    protected LocalDate day(int offset) {
        return stayRules.today().plusDays(offset);
    }

    protected BookingResponse book(RoomType rt, int in, int out, String email) {
        return bookingService.create(new CreateBookingRequest(hotelId(rt), day(in), day(out), "Guest " + email, email));
    }

    protected WaitlistEntryResponse join(RoomType rt, int in, int out, String email) {
        return waitlistService.join(new JoinWaitlistRequest(hotelId(rt), day(in), day(out), "Guest " + email, email));
    }

    protected int available(RoomType rt, int in, int out) {
        return availabilityService.availableRooms(rt, day(in), day(out));
    }

    /** Inserts a CONFIRMED booking directly, bypassing validation (e.g. for stays that already started). */
    protected Booking seedBooking(RoomType rt, LocalDate in, LocalDate out, String email) {
        int nights = (int) java.time.temporal.ChronoUnit.DAYS.between(in, out);
        BigDecimal subtotal = PRICE.multiply(BigDecimal.valueOf(nights));
        return bookingRepo.save(new Booking("HB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(), rt,
                "Seed Guest", email, in, out, nights, PRICE, subtotal, new BigDecimal("0.12"),
                BigDecimal.ZERO.setScale(2), subtotal, BookingSource.DIRECT, clock.instant()));
    }

    protected static ApiException assertApiError(String expectedCode, Executable action) {
        ApiException ex = assertThrows(ApiException.class, action);
        assertEquals(expectedCode, ex.getCode());
        return ex;
    }
}
