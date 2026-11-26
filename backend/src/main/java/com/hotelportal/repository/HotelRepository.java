package com.hotelportal.repository;

import com.hotelportal.entity.Hotel;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    /** {@code pattern} is a pre-built lower-case LIKE pattern such as "%mumbai%". */
    @Query("""
            select h from Hotel h
            where lower(h.city) like :pattern
               or lower(h.region) like :pattern
               or lower(h.name) like :pattern
               or lower(h.addressLine) like :pattern
            order by h.name
            """)
    List<Hotel> search(@Param("pattern") String pattern);
}
