package com.hotelportal.dto;

import static com.hotelportal.dto.BookingDtos.EMAIL_REGEX;

import com.hotelportal.dto.HotelDtos.HotelBrief;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

public final class WaitlistDtos {

    private WaitlistDtos() {
    }

    public record JoinWaitlistRequest(
            @NotNull(message = "Hotel is required") Long hotelId,
            @NotNull(message = "Check-in date is required") LocalDate checkIn,
            @NotNull(message = "Check-out date is required") LocalDate checkOut,
            @NotBlank(message = "Name is required")
            @Size(max = 100, message = "Name must be at most 100 characters") String customerName,
            @NotBlank(message = "Email is required")
            @Size(max = 254, message = "Email must be at most 254 characters")
            @Email(message = "Enter a valid email address")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address") String customerEmail) {
    }

    public record WaitlistLookupRequest(
            @NotBlank(message = "Waitlist reference is required") @Size(max = 20, message = "Waitlist reference is too long") String reference,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address") String email) {
    }

    public record OfferLookupRequest(
            @NotBlank(message = "Offer reference is required") @Size(max = 40, message = "Offer reference is too long") String offerReference,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address") String email) {
    }

    /**
     * Status of a waitlist request. {@code status} is the effective status: an OFFERED entry whose offer deadline
     * has passed is reported as EXPIRED right away. {@code offerReference} is only present while an offer is live.
     */
    public record WaitlistEntryResponse(
            String reference,
            String status,
            HotelBrief hotel,
            String customerName,
            String customerEmail,
            LocalDate checkIn,
            LocalDate checkOut,
            int nights,
            Long queuePosition,
            String offerReference,
            Instant offerExpiresAt,
            String bookingReference,
            Instant createdAt) {
    }

    public record OfferResponse(
            String offerReference,
            String status,
            String waitlistReference,
            HotelBrief hotel,
            String customerName,
            LocalDate checkIn,
            LocalDate checkOut,
            int nights,
            PriceQuote quote,
            Instant offeredAt,
            Instant expiresAt,
            long secondsRemaining,
            String bookingReference) {
    }
}
