package com.hotelportal.service;

import com.hotelportal.config.AppProperties;
import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.HotelDtos.AvailabilitySummary;
import com.hotelportal.dto.HotelDtos.HotelBrief;
import com.hotelportal.dto.HotelDtos.HotelResponse;
import com.hotelportal.dto.HotelDtos.RoomInfo;
import com.hotelportal.dto.PriceQuote;
import com.hotelportal.dto.WaitlistDtos.OfferResponse;
import com.hotelportal.dto.WaitlistDtos.WaitlistEntryResponse;
import com.hotelportal.entity.Booking;
import com.hotelportal.entity.BookingOffer;
import com.hotelportal.entity.BookingStatus;
import com.hotelportal.entity.Hotel;
import com.hotelportal.entity.OfferStatus;
import com.hotelportal.entity.RoomType;
import com.hotelportal.entity.WaitlistEntry;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import org.springframework.stereotype.Component;

/** Entity -> DTO conversion. Entities are never serialised directly. Call inside a transaction (lazy associations). */
@Component
public class DtoMapper {

    private final AppProperties props;
    private final StayRules stayRules;

    public DtoMapper(AppProperties props, StayRules stayRules) {
        this.props = props;
        this.stayRules = stayRules;
    }

    public HotelBrief hotelBrief(RoomType roomType) {
        Hotel h = roomType.getHotel();
        String image = h.getImages().isEmpty() ? null : h.getImages().get(0);
        return new HotelBrief(h.getId(), h.getName(), h.getCity(), h.getRegion(), h.getAddressLine(),
                roomType.getName(), image);
    }

    public HotelResponse hotel(Hotel h, RoomType rt, AvailabilitySummary availability) {
        RoomInfo room = new RoomInfo(rt.getId(), rt.getName(), rt.getDescription(), rt.getPricePerNight(),
                rt.getTotalRooms(), rt.getMaxGuests());
        return new HotelResponse(h.getId(), h.getName(), h.getCity(), h.getRegion(),
                h.getCity() + ", " + h.getRegion(), h.getAddressLine(), h.getDescription(), h.getStarRating(),
                new ArrayList<>(h.getAmenities()), new ArrayList<>(h.getImages()), room, availability);
    }

    public BookingResponse booking(Booking b) {
        boolean cancellable = b.getStatus() == BookingStatus.CONFIRMED && !b.getCheckIn().isBefore(stayRules.today());
        return new BookingResponse(b.getReference(), b.getStatus().name(), b.getSource().name(),
                hotelBrief(b.getRoomType()), b.getCustomerName(), b.getCustomerEmail(), b.getCheckIn(),
                b.getCheckOut(), b.getNights(), b.getPricePerNight(), b.getSubtotal(), b.getTaxRate(),
                b.getTaxAmount(), b.getTotalAmount(), props.currency(), b.getCreatedAt(), b.getCancelledAt(),
                cancellable);
    }

    public WaitlistEntryResponse waitlistEntry(WaitlistEntry e, String effectiveStatus, Long queuePosition,
                                               String offerReference, Instant offerExpiresAt, String bookingReference) {
        return new WaitlistEntryResponse(e.getReference(), effectiveStatus, hotelBrief(e.getRoomType()),
                e.getCustomerName(), e.getCustomerEmail(), e.getCheckIn(), e.getCheckOut(),
                stayRules.nights(e.getCheckIn(), e.getCheckOut()), queuePosition, offerReference, offerExpiresAt,
                bookingReference, e.getCreatedAt());
    }

    /** A PENDING offer past its deadline is reported as EXPIRED immediately, before the scheduler flips the row. */
    public OfferResponse offer(BookingOffer o, PriceQuote quote, Instant now) {
        boolean live = o.getStatus() == OfferStatus.PENDING && o.getExpiresAt().isAfter(now);
        String status = o.getStatus() == OfferStatus.PENDING && !live ? OfferStatus.EXPIRED.name() : o.getStatus().name();
        long remaining = live ? Duration.between(now, o.getExpiresAt()).getSeconds() : 0;
        String bookingRef = o.getBooking() == null ? null : o.getBooking().getReference();
        WaitlistEntry e = o.getWaitlistEntry();
        return new OfferResponse(o.getReference(), status, e.getReference(), hotelBrief(o.getRoomType()),
                e.getCustomerName(), o.getCheckIn(), o.getCheckOut(),
                stayRules.nights(o.getCheckIn(), o.getCheckOut()), quote, o.getOfferedAt(), o.getExpiresAt(),
                remaining, bookingRef);
    }
}
