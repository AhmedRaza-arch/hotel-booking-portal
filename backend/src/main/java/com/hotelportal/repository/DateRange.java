package com.hotelportal.repository;

import java.time.LocalDate;

/** Projection holding only a stay's dates (used for occupancy calculation). */
public interface DateRange {
    LocalDate getCheckIn();

    LocalDate getCheckOut();
}
