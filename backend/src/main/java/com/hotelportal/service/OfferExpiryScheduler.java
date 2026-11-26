package com.hotelportal.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically expires overdue waitlist offers and passes the held room to the next customer. */
@Component
@ConditionalOnProperty(name = "app.expiry-scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class OfferExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(OfferExpiryScheduler.class);

    private final WaitlistService waitlistService;

    public OfferExpiryScheduler(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @Scheduled(fixedDelayString = "${app.expiry-check-interval-ms:30000}",
            initialDelayString = "${app.expiry-check-interval-ms:30000}")
    public void expireOverdueOffers() {
        try {
            int expired = waitlistService.expireDueOffers();
            if (expired > 0) {
                log.info("Expired {} overdue waitlist offer(s)", expired);
            }
        } catch (RuntimeException ex) {
            log.error("Offer expiry run failed", ex);
        }
    }
}
