package com.hotelportal.repository;

import com.hotelportal.entity.WaitlistEntry;
import com.hotelportal.entity.WaitlistStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, Long> {

    boolean existsByReference(String reference);

    @Query("select w from WaitlistEntry w join fetch w.roomType r join fetch r.hotel where w.reference = :reference")
    Optional<WaitlistEntry> findByReference(@Param("reference") String reference);

    @Query("""
            select w.roomType.id from WaitlistEntry w
            where w.reference = :reference and lower(w.customerEmail) = lower(:email)
            """)
    Optional<Long> findRoomTypeIdByReferenceAndEmail(@Param("reference") String reference, @Param("email") String email);

    /** The queue for one room type, oldest request first (id breaks timestamp ties). */
    @Query("""
            select w from WaitlistEntry w
            where w.roomType.id = :roomTypeId and w.status = :status
            order by w.createdAt asc, w.id asc
            """)
    List<WaitlistEntry> findQueue(@Param("roomTypeId") Long roomTypeId, @Param("status") WaitlistStatus status);

    @Query("""
            select count(w) from WaitlistEntry w
            where w.roomType.id = :roomTypeId and w.status = :status
              and (w.createdAt < :createdAt or (w.createdAt = :createdAt and w.id < :id))
            """)
    long countAhead(@Param("roomTypeId") Long roomTypeId, @Param("status") WaitlistStatus status,
                    @Param("createdAt") Instant createdAt, @Param("id") Long id);

    @Query("""
            select count(w) from WaitlistEntry w
            where w.roomType.id = :roomTypeId and lower(w.customerEmail) = lower(:email)
              and w.checkIn = :checkIn and w.checkOut = :checkOut and w.status in :statuses
            """)
    long countActiveDuplicates(@Param("roomTypeId") Long roomTypeId, @Param("email") String email,
                               @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
                               @Param("statuses") Collection<WaitlistStatus> statuses);

    default boolean existsActiveDuplicate(Long roomTypeId, String email, LocalDate checkIn, LocalDate checkOut,
                                          Collection<WaitlistStatus> statuses) {
        return countActiveDuplicates(roomTypeId, email, checkIn, checkOut, statuses) > 0;
    }
}
