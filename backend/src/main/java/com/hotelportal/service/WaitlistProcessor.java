package com.hotelportal.service;

import com.hotelportal.config.AppProperties;
import com.hotelportal.entity.BookingOffer;
import com.hotelportal.entity.RoomType;
import com.hotelportal.entity.WaitlistEntry;
import com.hotelportal.entity.WaitlistStatus;
import com.hotelportal.repository.BookingOfferRepository;
import com.hotelportal.repository.WaitlistEntryRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns freed inventory into offers.
 *
 * <p>Priority policy: first come, first served per room type (oldest WAITING request first, id as tie-breaker).
 * A request is ELIGIBLE when at least one room is free for EVERY night of its requested stay. Ineligible requests are
 * skipped but keep their place in the queue, so one customer's un-satisfiable dates never block later customers.
 * One freed room produces one offer; several freed rooms produce several offers. Each offer holds a room until it is
 * accepted, declined or expires, because live offers count against availability.
 *
 * <p>Must run inside a transaction that already holds the room-type lock.
 */
@Component
public class WaitlistProcessor {

    private static final Logger log = LoggerFactory.getLogger(WaitlistProcessor.class);

    private final WaitlistEntryRepository entries;
    private final BookingOfferRepository offers;
    private final AvailabilityService availability;
    private final ReferenceGenerator references;
    private final StayRules stayRules;
    private final AppProperties props;
    private final Clock clock;

    public WaitlistProcessor(WaitlistEntryRepository entries, BookingOfferRepository offers,
                             AvailabilityService availability, ReferenceGenerator references, StayRules stayRules,
                             AppProperties props, Clock clock) {
        this.entries = entries;
        this.offers = offers;
        this.availability = availability;
        this.references = references;
        this.stayRules = stayRules;
        this.props = props;
        this.clock = clock;
    }

    /** @return number of new offers created */
    @Transactional(propagation = Propagation.MANDATORY)
    public int processQueue(RoomType roomType) {
        Instant now = Instant.now(clock);
        LocalDate today = stayRules.today();
        int created = 0;
        for (WaitlistEntry entry : entries.findQueue(roomType.getId(), WaitlistStatus.WAITING)) {
            if (entry.getCheckIn().isBefore(today)) {
                entry.changeStatus(WaitlistStatus.EXPIRED, now);     // requested stay already started: nothing to offer
                continue;
            }
            if (availability.availableRooms(roomType, entry.getCheckIn(), entry.getCheckOut()) < 1) {
                continue;                                            // not eligible yet; keeps its queue position
            }
            Instant deadline = now.plus(Duration.ofMinutes(props.offerValidityMinutes()));
            offers.save(new BookingOffer(references.newOfferReference(), entry, roomType, now, deadline));
            entry.changeStatus(WaitlistStatus.OFFERED, now);
            created++;
            log.info("Offer created for waitlist {} (room type {})", entry.getReference(), roomType.getId());
        }
        return created;
    }
}
