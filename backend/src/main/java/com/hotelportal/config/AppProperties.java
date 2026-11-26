package com.hotelportal.config;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Business settings bound from the "app.*" properties. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue("Asia/Kolkata") String timezone,
        @DefaultValue("INR") String currency,
        @DefaultValue("0.12") BigDecimal taxRate,
        @DefaultValue("30") int maxStayNights,
        @DefaultValue("30") int offerValidityMinutes,
        @DefaultValue("http://localhost:4200") List<String> corsAllowedOrigins) {
}
