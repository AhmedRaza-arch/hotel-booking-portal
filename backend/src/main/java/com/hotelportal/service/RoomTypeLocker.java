package com.hotelportal.service;

import com.hotelportal.entity.RoomType;
import com.hotelportal.exception.ApiException;
import com.hotelportal.repository.RoomTypeRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Takes the pessimistic write lock (SELECT ... FOR UPDATE) on a room type's row. The lock is held until the calling
 * transaction commits or rolls back, so concurrent bookings/cancellations/offers for the same room type run one at a time.
 * It MUST be the first database access of the calling transaction. MANDATORY propagation enforces that a transaction exists.
 */
@Component
public class RoomTypeLocker {

    private final RoomTypeRepository roomTypes;

    public RoomTypeLocker(RoomTypeRepository roomTypes) {
        this.roomTypes = roomTypes;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public RoomType lockByHotel(Long hotelId) {
        List<RoomType> found = roomTypes.findAllByHotelIdForUpdate(hotelId);
        if (found.isEmpty()) {
            throw ApiException.notFound("Hotel not found.");
        }
        return found.get(0);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public RoomType lockById(Long roomTypeId) {
        return roomTypes.findByIdForUpdate(roomTypeId)
                .orElseThrow(() -> ApiException.notFound("Room type not found."));
    }
}
