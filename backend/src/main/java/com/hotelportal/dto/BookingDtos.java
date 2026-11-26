package com.hotelportal.dto;

import com.hotelportal.dto.HotelDtos.HotelBrief;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class BookingDtos {

    private BookingDtos() {
    }

    public static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    public record CreateBookingRequest(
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

    public record BookingLookupRequest(
            @NotBlank(message = "Booking reference is required") @Size(max = 20, message = "Booking reference is too long") String reference,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address") String email) {
    }

    public record EmailRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            @Pattern(regexp = EMAIL_REGEX, message = "Enter a valid email address") String email) {
    }

    public record BookingResponse(
            String reference,
            String status,
            String source,
            HotelBrief hotel,
            String customerName,
            String customerEmail,
            LocalDate checkIn,
            LocalDate checkOut,
            int nights,
            BigDecimal pricePerNight,
            BigDecimal subtotal,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            String currency,
            Instant createdAt,
            Instant cancelledAt,
            boolean cancellable) {
    }
}
