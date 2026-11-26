package com.hotelportal.dto;

import java.math.BigDecimal;

/** Backend-calculated price breakdown. The backend is the single source of truth for money. */
public record PriceQuote(
        int nights,
        BigDecimal pricePerNight,
        BigDecimal subtotal,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        String currency) {
}
