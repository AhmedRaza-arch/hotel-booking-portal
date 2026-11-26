package com.hotelportal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotelportal.config.AppProperties;
import com.hotelportal.dto.PriceQuote;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    private final PricingService pricing = new PricingService(
            new AppProperties("Asia/Kolkata", "INR", new BigDecimal("0.12"), 30, 30, List.of("http://localhost:4200")));

    @Test
    void calculatesNightsSubtotalTaxAndTotal() {
        PriceQuote q = pricing.quote(new BigDecimal("12500.00"), LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13));

        assertThat(q.nights()).isEqualTo(3);
        assertThat(q.subtotal()).isEqualByComparingTo("37500.00");
        assertThat(q.taxAmount()).isEqualByComparingTo("4500.00");
        assertThat(q.totalAmount()).isEqualByComparingTo("42000.00");
        assertThat(q.currency()).isEqualTo("INR");
    }

    @Test
    void roundsTaxHalfUpToTwoDecimals() {
        PriceQuote q = pricing.quote(new BigDecimal("999.99"), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4));

        assertThat(q.subtotal()).isEqualByComparingTo("2999.97");
        assertThat(q.taxAmount()).isEqualByComparingTo("360.00");   // 359.9964 -> 360.00
        assertThat(q.totalAmount()).isEqualByComparingTo("3359.97");
        assertThat(q.totalAmount().scale()).isEqualTo(2);
    }

    @Test
    void singleNightStay() {
        PriceQuote q = pricing.quote(new BigDecimal("5400.00"), LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25));

        assertThat(q.nights()).isEqualTo(1);
        assertThat(q.totalAmount()).isEqualByComparingTo("6048.00");
    }

    @Test
    void nightsAreCorrectAcrossMonthYearAndLeapDayBoundaries() {
        assertThat(pricing.quote(BigDecimal.TEN, LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 2)).nights()).isEqualTo(3);
        assertThat(pricing.quote(BigDecimal.TEN, LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2)).nights()).isEqualTo(3);
        assertThat(pricing.quote(BigDecimal.TEN, LocalDate.of(2028, 2, 28), LocalDate.of(2028, 3, 1)).nights()).isEqualTo(2);
    }
}
