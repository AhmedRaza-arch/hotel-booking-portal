package com.hotelportal.service;

import com.hotelportal.dto.HotelDtos.AvailabilityResponse;
import com.hotelportal.dto.HotelDtos.AvailabilitySummary;
import com.hotelportal.dto.HotelDtos.HotelResponse;
import com.hotelportal.dto.PriceQuote;
import com.hotelportal.entity.Hotel;
import com.hotelportal.entity.RoomType;
import com.hotelportal.exception.ApiException;
import com.hotelportal.repository.HotelRepository;
import com.hotelportal.repository.RoomTypeRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HotelService {

    private final HotelRepository hotels;
    private final RoomTypeRepository roomTypes;
    private final AvailabilityService availability;
    private final PricingService pricing;
    private final StayRules stayRules;
    private final DtoMapper mapper;

    public HotelService(HotelRepository hotels, RoomTypeRepository roomTypes, AvailabilityService availability,
                        PricingService pricing, StayRules stayRules, DtoMapper mapper) {
        this.hotels = hotels;
        this.roomTypes = roomTypes;
        this.availability = availability;
        this.pricing = pricing;
        this.stayRules = stayRules;
        this.mapper = mapper;
    }

    /** Lists hotels matching a location text. When dates are supplied each hotel carries availability and a quote. */
    @Transactional(readOnly = true)
    public List<HotelResponse> search(String location, LocalDate checkIn, LocalDate checkOut) {
        boolean datesGiven = checkIn != null || checkOut != null;
        if (datesGiven) {
            stayRules.validate(checkIn, checkOut);
        }
        String text = location == null ? "" : location.trim().toLowerCase(Locale.ROOT);
        List<HotelResponse> result = new ArrayList<>();
        for (Hotel h : hotels.search("%" + text + "%")) {
            roomTypes.findFirstByHotelIdOrderByIdAsc(h.getId())
                    .ifPresent(rt -> result.add(mapper.hotel(h, rt, datesGiven ? summary(rt, checkIn, checkOut) : null)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public HotelResponse get(Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        boolean datesGiven = checkIn != null || checkOut != null;
        if (datesGiven) {
            stayRules.validate(checkIn, checkOut);
        }
        Hotel hotel = hotels.findById(hotelId).orElseThrow(() -> ApiException.notFound("Hotel not found."));
        RoomType rt = roomType(hotelId);
        return mapper.hotel(hotel, rt, datesGiven ? summary(rt, checkIn, checkOut) : null);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        stayRules.validate(checkIn, checkOut);
        RoomType rt = roomType(hotelId);
        int free = availability.availableRooms(rt, checkIn, checkOut);
        return new AvailabilityResponse(hotelId, rt.getId(), checkIn, checkOut, stayRules.nights(checkIn, checkOut),
                rt.getTotalRooms(), free, free > 0);
    }

    @Transactional(readOnly = true)
    public PriceQuote quote(Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        stayRules.validate(checkIn, checkOut);
        return pricing.quote(roomType(hotelId), checkIn, checkOut);
    }

    private AvailabilitySummary summary(RoomType rt, LocalDate checkIn, LocalDate checkOut) {
        int free = availability.availableRooms(rt, checkIn, checkOut);
        return new AvailabilitySummary(checkIn, checkOut, stayRules.nights(checkIn, checkOut), free, free == 0,
                pricing.quote(rt, checkIn, checkOut));
    }

    private RoomType roomType(Long hotelId) {
        return roomTypes.findFirstByHotelIdOrderByIdAsc(hotelId)
                .orElseThrow(() -> ApiException.notFound("Hotel not found."));
    }
}
