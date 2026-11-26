package com.hotelportal.service;

import com.hotelportal.repository.BookingOfferRepository;
import com.hotelportal.repository.BookingRepository;
import com.hotelportal.repository.WaitlistEntryRepository;
import java.security.SecureRandom;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;

/**
 * Customer-facing identifiers. Characters that are easy to confuse (0/O, 1/I) are excluded.
 * Uniqueness is checked here and enforced again by UNIQUE constraints in the database.
 */
@Component
public class ReferenceGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int MAX_ATTEMPTS = 10;

    private final SecureRandom random = new SecureRandom();
    private final BookingRepository bookings;
    private final WaitlistEntryRepository waitlist;
    private final BookingOfferRepository offers;

    public ReferenceGenerator(BookingRepository bookings, WaitlistEntryRepository waitlist, BookingOfferRepository offers) {
        this.bookings = bookings;
        this.waitlist = waitlist;
        this.offers = offers;
    }

    /** Example: HB-7KQ4M2XD */
    public String newBookingReference() {
        return unique("HB-", 8, bookings::existsByReference);
    }

    /** Example: WL-9TR3C8VA */
    public String newWaitlistReference() {
        return unique("WL-", 8, waitlist::existsByReference);
    }

    /** 20 random characters (~100 bits): acts as the secret token for an offer. Example: OFR-... */
    public String newOfferReference() {
        return unique("OFR-", 20, offers::existsByReference);
    }

    private String unique(String prefix, int length, Predicate<String> exists) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            StringBuilder sb = new StringBuilder(prefix);
            for (int i = 0; i < length; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!exists.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique reference after " + MAX_ATTEMPTS + " attempts");
    }
}
