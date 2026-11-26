package com.hotelportal.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class HotelDtos {

    private HotelDtos() {
    }

    public record RoomInfo(Long roomTypeId, String name, String description, BigDecimal pricePerNight,
                           int totalRooms, int maxGuests) {
    }

    /** Availability for a requested stay (present only when dates were supplied). */
    public record AvailabilitySummary(LocalDate checkIn, LocalDate checkOut, int nights, int availableRooms,
                                      boolean soldOut, PriceQuote quote) {
    }

    public record HotelResponse(Long id, String name, String city, String region, String location,
                                String addressLine, String description, int starRating,
                                List<String> amenities, List<String> images, RoomInfo room,
                                AvailabilitySummary availability) {
    }

    public record AvailabilityResponse(Long hotelId, Long roomTypeId, LocalDate checkIn, LocalDate checkOut,
                                       int nights, int totalRooms, int availableRooms, boolean available) {
    }

    /** Compact hotel reference embedded in booking / waitlist responses. */
    public record HotelBrief(Long id, String name, String city, String region, String addressLine,
                             String roomTypeName, String image) {
    }
}
