package com.hotelportal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** A room category with a fixed physical capacity. Also the pessimistic-lock target for inventory changes. */
@Entity
@Table(name = "room_types")
public class RoomType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(name = "total_rooms", nullable = false)
    private int totalRooms;

    @Column(name = "max_guests", nullable = false)
    private int maxGuests;

    protected RoomType() {
    }

    public RoomType(Hotel hotel, String name, String description, BigDecimal pricePerNight, int totalRooms, int maxGuests) {
        this.hotel = hotel;
        this.name = name;
        this.description = description;
        this.pricePerNight = pricePerNight;
        this.totalRooms = totalRooms;
        this.maxGuests = maxGuests;
    }

    public Long getId() { return id; }
    public Hotel getHotel() { return hotel; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPricePerNight() { return pricePerNight; }
    public int getTotalRooms() { return totalRooms; }
    public int getMaxGuests() { return maxGuests; }
}
