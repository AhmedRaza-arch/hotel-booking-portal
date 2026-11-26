package com.hotelportal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/** A time-limited offer that temporarily holds one room for a waitlisted customer while PENDING. */
@Entity
@Table(name = "booking_offers")
public class BookingOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Unguessable token the customer uses (with their email) to view and accept the offer. */
    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "waitlist_entry_id", nullable = false, unique = true)
    private WaitlistEntry waitlistEntry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;

    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OfferStatus status;

    @Column(name = "offered_at", nullable = false)
    private Instant offeredAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", unique = true)
    private Booking booking;

    protected BookingOffer() {
    }

    public BookingOffer(String reference, WaitlistEntry entry, RoomType roomType, Instant offeredAt, Instant expiresAt) {
        this.reference = reference;
        this.waitlistEntry = entry;
        this.roomType = roomType;
        this.checkIn = entry.getCheckIn();
        this.checkOut = entry.getCheckOut();
        this.status = OfferStatus.PENDING;
        this.offeredAt = offeredAt;
        this.expiresAt = expiresAt;
    }

    public void accept(Booking booking, Instant now) {
        this.status = OfferStatus.ACCEPTED;
        this.booking = booking;
        this.respondedAt = now;
    }

    public void decline(Instant now) {
        this.status = OfferStatus.DECLINED;
        this.respondedAt = now;
    }

    public void expire(Instant now) {
        this.status = OfferStatus.EXPIRED;
        this.respondedAt = now;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public WaitlistEntry getWaitlistEntry() { return waitlistEntry; }
    public RoomType getRoomType() { return roomType; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public OfferStatus getStatus() { return status; }
    public Instant getOfferedAt() { return offeredAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Booking getBooking() { return booking; }
}
