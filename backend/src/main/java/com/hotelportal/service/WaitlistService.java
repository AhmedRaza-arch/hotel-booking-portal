package com.hotelportal.service;

import static com.hotelportal.service.BookingService.normalizeEmail;
import static com.hotelportal.service.BookingService.normalizeReference;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.WaitlistDtos.JoinWaitlistRequest;
import com.hotelportal.dto.WaitlistDtos.OfferResponse;
import com.hotelportal.dto.WaitlistDtos.WaitlistEntryResponse;
import com.hotelportal.entity.Booking;
import com.hotelportal.entity.BookingOffer;
import com.hotelportal.entity.BookingSource;
import com.hotelportal.entity.OfferStatus;
import com.hotelportal.entity.RoomType;
import com.hotelportal.entity.WaitlistEntry;
import com.hotelportal.entity.WaitlistStatus;
import com.hotelportal.exception.ApiException;
import com.hotelportal.repository.BookingOfferRepository;
import com.hotelportal.repository.WaitlistEntryRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Cancellation waitlist: joining, status, offers (view / accept / decline) and offer expiry.
 * Every method that changes inventory-relevant state takes the room-type lock first, exactly like booking.
 */
@Service
public class WaitlistService {

    private static final Logger log = LoggerFactory.getLogger(WaitlistService.class);
    private static final String ENTRY_NOT_FOUND = "No waitlist request found for this reference and email address.";
    private static final String OFFER_NOT_FOUND = "No offer found for this reference and email address.";

    private final WaitlistEntryRepository entries;
    private final BookingOfferRepository offers;
    private final RoomTypeLocker locker;
    private final AvailabilityService availability;
    private final PricingService pricing;
    private final StayRules stayRules;
    private final ReferenceGenerator references;
    private final WaitlistProcessor processor;
    private final BookingService bookingService;
    private final DtoMapper mapper;
    private final Clock clock;
    private final TransactionTemplate tx;

    public WaitlistService(WaitlistEntryRepository entries, BookingOfferRepository offers, RoomTypeLocker locker,
                           AvailabilityService availability, PricingService pricing, StayRules stayRules,
                           ReferenceGenerator references, WaitlistProcessor processor, BookingService bookingService,
                           DtoMapper mapper, Clock clock, PlatformTransactionManager txManager) {
        this.entries = entries;
        this.offers = offers;
        this.locker = locker;
        this.availability = availability;
        this.pricing = pricing;
        this.stayRules = stayRules;
        this.references = references;
        this.processor = processor;
        this.bookingService = bookingService;
        this.mapper = mapper;
        this.clock = clock;
        this.tx = new TransactionTemplate(txManager);
    }

    // ------------------------------------------------------------------ joining

    /**
     * Joins the waitlist for a fully-booked stay. The room-type lock is taken so a join cannot slip between a
     * cancellation's availability check and its queue processing (which would strand the customer in the queue).
     */
    @Transactional
    public WaitlistEntryResponse join(JoinWaitlistRequest req) {
        stayRules.validate(req.checkIn(), req.checkOut());
        RoomType roomType = locker.lockByHotel(req.hotelId());
        if (availability.availableRooms(roomType, req.checkIn(), req.checkOut()) > 0) {
            throw ApiException.conflict("ROOMS_AVAILABLE",
                    "Rooms are available for these dates, so there is no need to join the waitlist. Please book directly.");
        }
        String email = normalizeEmail(req.customerEmail());
        if (entries.existsActiveDuplicate(roomType.getId(), email, req.checkIn(), req.checkOut(),
                EnumSet.of(WaitlistStatus.WAITING, WaitlistStatus.OFFERED))) {
            throw ApiException.conflict("ALREADY_ON_WAITLIST",
                    "You are already on the waitlist for this hotel and these dates.");
        }
        WaitlistEntry entry = entries.save(new WaitlistEntry(references.newWaitlistReference(), roomType,
                req.customerName().trim(), email, req.checkIn(), req.checkOut(), Instant.now(clock)));
        return toResponse(entry);
    }

    @Transactional(readOnly = true)
    public WaitlistEntryResponse lookup(String reference, String email) {
        WaitlistEntry entry = entries.findByReference(normalizeReference(reference))
                .filter(e -> e.getCustomerEmail().equalsIgnoreCase(email.trim()))
                .orElseThrow(() -> ApiException.notFound(ENTRY_NOT_FOUND));
        return toResponse(entry);
    }

    /** Leaves the waitlist. If an offer is live, leaving declines it and passes the room on. */
    @Transactional
    public WaitlistEntryResponse leave(String reference, String email) {
        String ref = normalizeReference(reference);
        Long roomTypeId = entries.findRoomTypeIdByReferenceAndEmail(ref, email.trim())
                .orElseThrow(() -> ApiException.notFound(ENTRY_NOT_FOUND));
        RoomType roomType = locker.lockById(roomTypeId);
        WaitlistEntry entry = entries.findByReference(ref).orElseThrow(() -> ApiException.notFound(ENTRY_NOT_FOUND));
        Instant now = Instant.now(clock);

        if (entry.getStatus() == WaitlistStatus.WAITING) {
            entry.changeStatus(WaitlistStatus.CANCELLED, now);
        } else if (entry.getStatus() == WaitlistStatus.OFFERED) {
            offers.findByWaitlistEntryId(entry.getId())
                    .filter(o -> o.getStatus() == OfferStatus.PENDING)
                    .ifPresent(o -> o.decline(now));
            entry.changeStatus(WaitlistStatus.CANCELLED, now);
            processor.processQueue(roomType);
        } else {
            throw ApiException.conflict("INVALID_STATE",
                    "This waitlist request is already " + entry.getStatus().name().toLowerCase() + ".");
        }
        return toResponse(entry);
    }

    // ------------------------------------------------------------------ offers

    @Transactional(readOnly = true)
    public OfferResponse lookupOffer(String offerReference, String email) {
        BookingOffer offer = offers.findByReference(normalizeReference(offerReference))
                .filter(o -> o.getWaitlistEntry().getCustomerEmail().equalsIgnoreCase(email.trim()))
                .orElseThrow(() -> ApiException.notFound(OFFER_NOT_FOUND));
        return toOfferResponse(offer);
    }

    /**
     * Accepts an offer: re-validates it under the room-type lock, re-checks availability (ignoring the offer's own
     * hold), re-calculates the price on the backend, creates the booking and closes the offer + waitlist entry.
     * A second acceptance of the same offer finds it ACCEPTED and fails with 409.
     */
    @Transactional
    public BookingResponse acceptOffer(String offerReference, String email) {
        String ref = normalizeReference(offerReference);
        Long roomTypeId = offers.findRoomTypeIdByReferenceAndEmail(ref, email.trim())
                .orElseThrow(() -> ApiException.notFound(OFFER_NOT_FOUND));
        RoomType roomType = locker.lockById(roomTypeId);
        BookingOffer offer = offers.findByReference(ref).orElseThrow(() -> ApiException.notFound(OFFER_NOT_FOUND));
        Instant now = Instant.now(clock);

        if (offer.getStatus() == OfferStatus.ACCEPTED) {
            throw ApiException.conflict("OFFER_ALREADY_ACCEPTED", "This offer has already been accepted.");
        }
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw ApiException.conflict("OFFER_NOT_ACTIVE",
                    "This offer is no longer available (" + offer.getStatus().name().toLowerCase() + ").");
        }
        if (!offer.getExpiresAt().isAfter(now) || offer.getCheckIn().isBefore(stayRules.today())) {
            throw ApiException.conflict("OFFER_EXPIRED", "This offer has expired.");
        }
        if (availability.availableRooms(roomType, offer.getCheckIn(), offer.getCheckOut(), offer.getId()) < 1) {
            throw ApiException.conflict("ROOM_UNAVAILABLE", "Sorry, the room is no longer available.");
        }

        WaitlistEntry entry = offer.getWaitlistEntry();
        Booking booking = bookingService.persistBooking(roomType, entry.getCustomerName(), entry.getCustomerEmail(),
                offer.getCheckIn(), offer.getCheckOut(), BookingSource.WAITLIST_OFFER);
        offer.accept(booking, now);
        entry.changeStatus(WaitlistStatus.BOOKED, now);
        return mapper.booking(booking);
    }

    /** Declines an offer: its hold is released and the room is offered to the next eligible customer. */
    @Transactional
    public OfferResponse declineOffer(String offerReference, String email) {
        String ref = normalizeReference(offerReference);
        Long roomTypeId = offers.findRoomTypeIdByReferenceAndEmail(ref, email.trim())
                .orElseThrow(() -> ApiException.notFound(OFFER_NOT_FOUND));
        RoomType roomType = locker.lockById(roomTypeId);
        BookingOffer offer = offers.findByReference(ref).orElseThrow(() -> ApiException.notFound(OFFER_NOT_FOUND));
        Instant now = Instant.now(clock);

        if (offer.getStatus() != OfferStatus.PENDING) {
            throw ApiException.conflict("OFFER_NOT_ACTIVE",
                    "This offer can no longer be declined (" + offer.getStatus().name().toLowerCase() + ").");
        }
        offer.decline(now);
        offer.getWaitlistEntry().changeStatus(WaitlistStatus.CANCELLED, now);
        processor.processQueue(roomType);
        return toOfferResponse(offer);
    }

    // ------------------------------------------------------------------ expiry

    /**
     * Expires every PENDING offer whose deadline has passed and offers the freed rooms to the next customers.
     * Each room type is handled in its own transaction under its own lock. Called by the scheduler (and by tests).
     *
     * @return number of offers expired
     */
    public int expireDueOffers() {
        List<Long> roomTypeIds = offers.findRoomTypeIdsWithDueOffers(OfferStatus.PENDING, Instant.now(clock));
        int total = 0;
        for (Long roomTypeId : roomTypeIds) {
            try {
                Integer expired = tx.execute(status -> expireForRoomType(roomTypeId));
                total += expired == null ? 0 : expired;
            } catch (RuntimeException ex) {
                log.error("Failed to expire offers for room type {}", roomTypeId, ex);
            }
        }
        return total;
    }

    private int expireForRoomType(Long roomTypeId) {
        RoomType roomType = locker.lockById(roomTypeId);
        Instant now = Instant.now(clock);
        List<BookingOffer> due = offers.findDueOffers(roomTypeId, OfferStatus.PENDING, now);
        for (BookingOffer offer : due) {
            offer.expire(now);
            offer.getWaitlistEntry().changeStatus(WaitlistStatus.EXPIRED, now);
        }
        processor.processQueue(roomType);
        return due.size();
    }

    // ------------------------------------------------------------------ mapping helpers

    private WaitlistEntryResponse toResponse(WaitlistEntry entry) {
        Instant now = Instant.now(clock);
        String status = entry.getStatus().name();
        String offerRef = null;
        Instant offerExpires = null;
        String bookingRef = null;
        Long position = null;

        if (entry.getStatus() == WaitlistStatus.WAITING) {
            position = entries.countAhead(entry.getRoomType().getId(), WaitlistStatus.WAITING,
                    entry.getCreatedAt(), entry.getId()) + 1;
        } else if (entry.getStatus() == WaitlistStatus.OFFERED || entry.getStatus() == WaitlistStatus.BOOKED) {
            Optional<BookingOffer> offer = offers.findByWaitlistEntryId(entry.getId());
            if (offer.isPresent()) {
                BookingOffer o = offer.get();
                if (o.getStatus() == OfferStatus.PENDING && o.getExpiresAt().isAfter(now)) {
                    offerRef = o.getReference();
                    offerExpires = o.getExpiresAt();
                } else if (o.getStatus() == OfferStatus.PENDING) {
                    status = WaitlistStatus.EXPIRED.name();      // deadline passed, scheduler has not run yet
                } else if (o.getBooking() != null) {
                    bookingRef = o.getBooking().getReference();
                }
            }
        }
        return mapper.waitlistEntry(entry, status, position, offerRef, offerExpires, bookingRef);
    }

    private OfferResponse toOfferResponse(BookingOffer offer) {
        return mapper.offer(offer, pricing.quote(offer.getRoomType(), offer.getCheckIn(), offer.getCheckOut()),
                Instant.now(clock));
    }
}
