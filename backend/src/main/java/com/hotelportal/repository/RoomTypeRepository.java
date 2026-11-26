package com.hotelportal.repository;

import com.hotelportal.entity.RoomType;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {

    Optional<RoomType> findFirstByHotelIdOrderByIdAsc(Long hotelId);

    /** SELECT ... FOR UPDATE on the room-type row: serialises all inventory changes for this category. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RoomType r where r.id = :id")
    Optional<RoomType> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RoomType r where r.hotel.id = :hotelId order by r.id")
    List<RoomType> findAllByHotelIdForUpdate(@Param("hotelId") Long hotelId);
}
