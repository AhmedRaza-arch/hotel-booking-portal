package com.hotelportal.service;

import com.hotelportal.config.AppProperties;
import com.hotelportal.exception.ApiException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/** Date rules shared by search, booking and waitlist. A stay is the half-open interval [checkIn, checkOut). */
@Component
public class StayRules {

    private final Clock clock;
    private final AppProperties props;

    public StayRules(Clock clock, AppProperties props) {
        this.clock = clock;
        this.props = props;
    }

    /** "Today" in the hotel's local time zone (not the server's). */
    public LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneId.of(props.timezone())));
    }

    public void validate(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null) {
            throw ApiException.validation("checkIn", "Check-in date is required");
        }
        if (checkOut == null) {
            throw ApiException.validation("checkOut", "Check-out date is required");
        }
        if (checkIn.isBefore(today())) {
            throw ApiException.validation("checkIn", "Check-in date cannot be in the past");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw ApiException.validation("checkOut", "Check-out date must be after the check-in date");
        }
        if (nights(checkIn, checkOut) > props.maxStayNights()) {
            throw ApiException.validation("checkOut",
                    "Stays are limited to " + props.maxStayNights() + " nights");
        }
    }

    public int nights(LocalDate checkIn, LocalDate checkOut) {
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }
}
