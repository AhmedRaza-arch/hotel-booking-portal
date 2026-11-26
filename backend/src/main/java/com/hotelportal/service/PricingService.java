package com.hotelportal.service;

import com.hotelportal.config.AppProperties;
import com.hotelportal.dto.PriceQuote;
import com.hotelportal.entity.RoomType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

/**
 * Deterministic pricing: subtotal = nights x nightly rate; tax = flat configurable rate (GST) on the subtotal.
 * All money is BigDecimal with scale 2, rounded HALF_UP.
 */
@Service
public class PricingService {

    private final AppProperties props;

    public PricingService(AppProperties props) {
        this.props = props;
    }

    public PriceQuote quote(RoomType roomType, LocalDate checkIn, LocalDate checkOut) {
        return quote(roomType.getPricePerNight(), checkIn, checkOut);
    }

    public PriceQuote quote(BigDecimal pricePerNight, LocalDate checkIn, LocalDate checkOut) {
        int nights = (int) ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal rate = pricePerNight.setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = rate.multiply(BigDecimal.valueOf(nights)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = subtotal.multiply(props.taxRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(taxAmount);
        return new PriceQuote(nights, rate, subtotal, props.taxRate(), taxAmount, total, props.currency());
    }
}
