package com.hotelportal.repository;

import com.hotelportal.entity.BookingOffer;
import com.hotelportal.entity.OfferStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingOfferRepository extends JpaRepository<BookingOffer, Long> {

    boolean existsByReference(String reference);

    @Query("""
            select o from BookingOffer o
            join fetch o.waitlistEntry w join fetch o.roomType r join fetch r.hotel
            where o.reference = :reference
            """)
    Optional<BookingOffer> findByReference(@Param("reference") String reference);

    @Query("""
            select o.roomType.id from BookingOffer o
            where o.reference = :reference and lower(o.waitlistEntry.customerEmail) = lower(:email)
            """)
    Optional<Long> findRoomTypeIdByReferenceAndEmail(@Param("reference") String reference, @Param("email") String email);

    @Query("select o from BookingOffer o join fetch o.waitlistEntry where o.waitlistEntry.id = :entryId")
    Optional<BookingOffer> findByWaitlistEntryId(@Param("entryId") Long entryId);

    /**
     * Rooms held by live offers: PENDING and not yet expired. An offer whose deadline has passed stops
     * counting immediately, even if the scheduler has not flipped its status yet.
     * {@code ignoreOfferId} lets an offer's own hold be excluded when it is being accepted.
     */
    @Query("""
            select o.checkIn as checkIn, o.checkOut as checkOut from BookingOffer o
            where o.roomType.id = :roomTypeId and o.status = :status and o.expiresAt > :now
              and o.id <> :ignoreOfferId
              and o.checkIn < :checkOut and o.checkOut > :checkIn
            """)
    List<DateRange> findHoldsOverlapping(@Param("roomTypeId") Long roomTypeId,
                                         @Param("status") OfferStatus status,
                                         @Param("now") Instant now,
                                         @Param("ignoreOfferId") Long ignoreOfferId,
                                         @Param("checkIn") LocalDate checkIn,
                                         @Param("checkOut") LocalDate checkOut);

    @Query("""
            select distinct o.roomType.id from BookingOffer o
            where o.status = :status and o.expiresAt <= :now
            """)
    List<Long> findRoomTypeIdsWithDueOffers(@Param("status") OfferStatus status, @Param("now") Instant now);

    @Query("""
            select o from BookingOffer o join fetch o.waitlistEntry
            where o.roomType.id = :roomTypeId and o.status = :status and o.expiresAt <= :now
            order by o.id
            """)
    List<BookingOffer> findDueOffers(@Param("roomTypeId") Long roomTypeId, @Param("status") OfferStatus status,
                                     @Param("now") Instant now);
}
