package com.hotelportal.controller;

import com.hotelportal.dto.BookingDtos.EmailRequest;
import com.hotelportal.dto.WaitlistDtos.JoinWaitlistRequest;
import com.hotelportal.dto.WaitlistDtos.WaitlistEntryResponse;
import com.hotelportal.dto.WaitlistDtos.WaitlistLookupRequest;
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
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistEntryResponse join(@Valid @RequestBody JoinWaitlistRequest request) {
        return waitlistService.join(request);
    }

    @PostMapping("/lookup")
    public WaitlistEntryResponse lookup(@Valid @RequestBody WaitlistLookupRequest request) {
        return waitlistService.lookup(request.reference(), request.email());
    }

    @PostMapping("/{reference}/leave")
    public WaitlistEntryResponse leave(@PathVariable String reference, @Valid @RequestBody EmailRequest request) {
        return waitlistService.leave(reference, request.email());
    }
}
