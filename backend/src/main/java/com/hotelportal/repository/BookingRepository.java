package com.hotelportal.repository;

import com.hotelportal.entity.Booking;
import com.hotelportal.entity.BookingStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByReference(String reference);

    @Query("select b from Booking b join fetch b.roomType r join fetch r.hotel where b.reference = :reference")
    Optional<Booking> findByReference(@Param("reference") String reference);

    /** Resolves ownership WITHOUT loading the Booking entity (so no stale copy exists before the lock is taken). */
    @Query("""
            select b.roomType.id from Booking b
            where b.reference = :reference and lower(b.customerEmail) = lower(:email)
            """)
    Optional<Long> findRoomTypeIdByReferenceAndEmail(@Param("reference") String reference, @Param("email") String email);

    /**
     * Stays of the given status that overlap [checkIn, checkOut) using the half-open rule:
     * existing.checkIn < requested.checkOut AND existing.checkOut > requested.checkIn.
     */
    @Query("""
            select b.checkIn as checkIn, b.checkOut as checkOut from Booking b
            where b.roomType.id = :roomTypeId and b.status = :status
              and b.checkIn < :checkOut and b.checkOut > :checkIn
            """)
    List<DateRange> findOverlapping(@Param("roomTypeId") Long roomTypeId,
                                    @Param("status") BookingStatus status,
                                    @Param("checkIn") LocalDate checkIn,
                                    @Param("checkOut") LocalDate checkOut);

    long countByRoomTypeIdAndStatus(Long roomTypeId, BookingStatus status);
}
