package com.hotelportal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.hotelportal.config.AppProperties;
import com.hotelportal.exception.ApiException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class StayRulesTest {

    // 2026-11-26 11:30 in Asia/Kolkata
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-26T06:00:00Z"), ZoneOffset.UTC);
    private final StayRules rules = new StayRules(clock,
            new AppProperties("Asia/Kolkata", "INR", new BigDecimal("0.12"), 30, 30, List.of()));

    private ApiException failure(LocalDate in, LocalDate out) {
        return assertThrows(ApiException.class, () -> rules.validate(in, out));
    }

    @Test
    void acceptsTodayAsCheckIn() {
        assertDoesNotThrow(() -> rules.validate(LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 27)));
    }

    @Test
    void rejectsCheckInInThePast() {
        ApiException ex = failure(LocalDate.of(2026, 11, 25), LocalDate.of(2026, 11, 27));
        assertThat(ex.getFieldErrors().get(0).field()).isEqualTo("checkIn");
        assertThat(ex.getMessage()).contains("past");
    }

    @Test
    void rejectsCheckOutEqualToCheckIn() {
        ApiException ex = failure(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1));
        assertThat(ex.getFieldErrors().get(0).field()).isEqualTo("checkOut");
    }

    @Test
    void rejectsCheckOutBeforeCheckIn() {
        assertThat(failure(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1)).getCode()).isEqualTo("VALIDATION_ERROR");
    }

    @Test
    void enforcesMaximumStayLength() {
        assertDoesNotThrow(() -> rules.validate(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));   // 30 nights
        assertThat(failure(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1)).getMessage()).contains("30 nights");
    }

    @Test
    void requiresBothDates() {
        assertThat(failure(null, LocalDate.of(2026, 12, 1)).getFieldErrors().get(0).field()).isEqualTo("checkIn");
        assertThat(failure(LocalDate.of(2026, 12, 1), null).getFieldErrors().get(0).field()).isEqualTo("checkOut");
    }

    @Test
    void todayUsesTheHotelTimeZoneNotUtc() {
        Clock lateUtcEvening = Clock.fixed(Instant.parse("2026-11-25T20:00:00Z"), ZoneOffset.UTC); // already Nov 26 in India
        StayRules indiaRules = new StayRules(lateUtcEvening,
                new AppProperties("Asia/Kolkata", "INR", new BigDecimal("0.12"), 30, 30, List.of()));
        assertThat(indiaRules.today()).isEqualTo(LocalDate.of(2026, 11, 26));
    }
}
