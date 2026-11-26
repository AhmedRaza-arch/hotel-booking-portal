package com.hotelportal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotelportal.repository.BookingOfferRepository;
import com.hotelportal.repository.BookingRepository;
import com.hotelportal.repository.WaitlistEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReferenceGeneratorTest {

    @Mock BookingRepository bookings;
    @Mock WaitlistEntryRepository waitlist;
    @Mock BookingOfferRepository offers;
    @InjectMocks ReferenceGenerator generator;

    @Test
    void bookingReferenceHasExpectedFormatWithoutAmbiguousCharacters() {
        when(bookings.existsByReference(anyString())).thenReturn(false);
        assertThat(generator.newBookingReference()).matches("HB-[A-HJ-NP-Z2-9]{8}");
    }

    @Test
    void retriesWhenAReferenceAlreadyExists() {
        when(bookings.existsByReference(anyString())).thenReturn(true, true, false);

        String ref = generator.newBookingReference();

        assertThat(ref).startsWith("HB-");
        verify(bookings, times(3)).existsByReference(anyString());
    }

    @Test
    void failsLoudlyIfNoUniqueReferenceCanBeFound() {
        when(bookings.existsByReference(anyString())).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> generator.newBookingReference());
    }

    @Test
    void waitlistAndOfferReferencesUseTheirOwnPrefixesAndOfferTokenIsLong() {
        when(waitlist.existsByReference(anyString())).thenReturn(false);
        when(offers.existsByReference(anyString())).thenReturn(false);

        assertThat(generator.newWaitlistReference()).matches("WL-[A-HJ-NP-Z2-9]{8}");
        assertThat(generator.newOfferReference()).matches("OFR-[A-HJ-NP-Z2-9]{20}");
    }
}
