package com.hotelportal.controller;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.BookingDtos.EmailRequest;
import com.hotelportal.dto.WaitlistDtos.OfferLookupRequest;
import com.hotelportal.dto.WaitlistDtos.OfferResponse;
import com.hotelportal.service.WaitlistService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/offers")
public class OfferController {

    private final WaitlistService waitlistService;

    public OfferController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping("/lookup")
    public OfferResponse lookup(@Valid @RequestBody OfferLookupRequest request) {
        return waitlistService.lookupOffer(request.offerReference(), request.email());
    }

    /** Accepting an offer creates a booking, so the response is 201 with the new booking. */
    @PostMapping("/{reference}/accept")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse accept(@PathVariable String reference, @Valid @RequestBody EmailRequest request) {
        return waitlistService.acceptOffer(reference, request.email());
    }

    @PostMapping("/{reference}/decline")
    public OfferResponse decline(@PathVariable String reference, @Valid @RequestBody EmailRequest request) {
        return waitlistService.declineOffer(reference, request.email());
    }
}
