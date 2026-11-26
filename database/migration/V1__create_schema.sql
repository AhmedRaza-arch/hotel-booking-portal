-- Hotel Booking Portal - schema (MySQL 8.0+, InnoDB, utf8mb4)
-- Applied automatically by Flyway when the backend starts.

CREATE TABLE hotels (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(120) NOT NULL,
    city          VARCHAR(80)  NOT NULL,
    region        VARCHAR(80)  NOT NULL,
    address_line  VARCHAR(200) NOT NULL,
    description   VARCHAR(2000) NOT NULL,
    star_rating   INT          NOT NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT ck_hotels_star CHECK (star_rating BETWEEN 1 AND 5),
    INDEX idx_hotels_city (city),
    INDEX idx_hotels_region (region)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE hotel_amenities (
    hotel_id   BIGINT      NOT NULL,
    sort_order INT         NOT NULL,
    amenity    VARCHAR(80) NOT NULL,
    PRIMARY KEY (hotel_id, sort_order),
    CONSTRAINT fk_amenities_hotel FOREIGN KEY (hotel_id) REFERENCES hotels (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE hotel_images (
    hotel_id   BIGINT       NOT NULL,
    sort_order INT          NOT NULL,
    image_path VARCHAR(200) NOT NULL,
    PRIMARY KEY (hotel_id, sort_order),
    CONSTRAINT fk_images_hotel FOREIGN KEY (hotel_id) REFERENCES hotels (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- One row per room category. total_rooms is the fixed physical capacity.
-- This row is also the lock target (SELECT ... FOR UPDATE) that serialises every
-- operation that changes how many rooms are free for that category.
CREATE TABLE room_types (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    hotel_id        BIGINT        NOT NULL,
    name            VARCHAR(80)   NOT NULL,
    description     VARCHAR(500)  NOT NULL,
    price_per_night DECIMAL(10,2) NOT NULL,
    total_rooms     INT           NOT NULL,
    max_guests      INT           NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_room_types_hotel FOREIGN KEY (hotel_id) REFERENCES hotels (id),
    CONSTRAINT uq_room_types_hotel_name UNIQUE (hotel_id, name),
    CONSTRAINT ck_room_types_price CHECK (price_per_night > 0),
    CONSTRAINT ck_room_types_rooms CHECK (total_rooms > 0),
    CONSTRAINT ck_room_types_guests CHECK (max_guests > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Stay = half-open interval [check_in, check_out). Only CONFIRMED rows consume inventory.
CREATE TABLE bookings (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    reference       VARCHAR(20)   NOT NULL,
    room_type_id    BIGINT        NOT NULL,
    customer_name   VARCHAR(100)  NOT NULL,
    customer_email  VARCHAR(254)  NOT NULL,
    check_in        DATE          NOT NULL,
    check_out       DATE          NOT NULL,
    nights          INT           NOT NULL,
    price_per_night DECIMAL(10,2) NOT NULL,
    subtotal        DECIMAL(12,2) NOT NULL,
    tax_rate        DECIMAL(5,4)  NOT NULL,
    tax_amount      DECIMAL(12,2) NOT NULL,
    total_amount    DECIMAL(12,2) NOT NULL,
    status          VARCHAR(20)   NOT NULL,
    source          VARCHAR(20)   NOT NULL,
    created_at      DATETIME(6)   NOT NULL,
    updated_at      DATETIME(6)   NOT NULL,
    cancelled_at    DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_bookings_reference UNIQUE (reference),
    CONSTRAINT fk_bookings_room_type FOREIGN KEY (room_type_id) REFERENCES room_types (id),
    CONSTRAINT ck_bookings_dates CHECK (check_out > check_in),
    CONSTRAINT ck_bookings_nights CHECK (nights > 0),
    CONSTRAINT ck_bookings_total CHECK (total_amount >= 0),
    CONSTRAINT ck_bookings_status CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    CONSTRAINT ck_bookings_source CHECK (source IN ('DIRECT', 'WAITLIST_OFFER')),
    INDEX idx_bookings_availability (room_type_id, status, check_in, check_out),
    INDEX idx_bookings_email (customer_email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Queue position is derived from (created_at, id): first come, first served.
CREATE TABLE waitlist_entries (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    reference      VARCHAR(20)  NOT NULL,
    room_type_id   BIGINT       NOT NULL,
    customer_name  VARCHAR(100) NOT NULL,
    customer_email VARCHAR(254) NOT NULL,
    check_in       DATE         NOT NULL,
    check_out      DATE         NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_waitlist_reference UNIQUE (reference),
    CONSTRAINT fk_waitlist_room_type FOREIGN KEY (room_type_id) REFERENCES room_types (id),
    CONSTRAINT ck_waitlist_dates CHECK (check_out > check_in),
    CONSTRAINT ck_waitlist_status CHECK (status IN ('WAITING', 'OFFERED', 'BOOKED', 'EXPIRED', 'CANCELLED')),
    INDEX idx_waitlist_queue (room_type_id, status, created_at, id),
    INDEX idx_waitlist_email (customer_email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- A PENDING, unexpired offer temporarily holds one room for [check_in, check_out).
-- The reference is the unguessable token the customer uses to view/accept the offer.
CREATE TABLE booking_offers (
    id                BIGINT      NOT NULL AUTO_INCREMENT,
    reference         VARCHAR(40) NOT NULL,
    waitlist_entry_id BIGINT      NOT NULL,
    room_type_id      BIGINT      NOT NULL,
    check_in          DATE        NOT NULL,
    check_out         DATE        NOT NULL,
    status            VARCHAR(20) NOT NULL,
    offered_at        DATETIME(6) NOT NULL,
    expires_at        DATETIME(6) NOT NULL,
    responded_at      DATETIME(6) NULL,
    booking_id        BIGINT      NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_offers_reference UNIQUE (reference),
    CONSTRAINT uq_offers_entry UNIQUE (waitlist_entry_id),
    CONSTRAINT uq_offers_booking UNIQUE (booking_id),
    CONSTRAINT fk_offers_entry FOREIGN KEY (waitlist_entry_id) REFERENCES waitlist_entries (id),
    CONSTRAINT fk_offers_room_type FOREIGN KEY (room_type_id) REFERENCES room_types (id),
    CONSTRAINT fk_offers_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT ck_offers_dates CHECK (check_out > check_in),
    CONSTRAINT ck_offers_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'EXPIRED')),
    INDEX idx_offers_holds (room_type_id, status, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
