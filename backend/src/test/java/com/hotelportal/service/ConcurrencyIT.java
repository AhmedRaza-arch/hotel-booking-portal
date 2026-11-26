package com.hotelportal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotelportal.dto.BookingDtos.BookingResponse;
import com.hotelportal.dto.BookingDtos.CreateBookingRequest;
import com.hotelportal.entity.BookingStatus;
import com.hotelportal.entity.RoomType;
import com.hotelportal.exception.ApiException;
import com.hotelportal.support.IntegrationTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * Real simultaneous requests against the real services and database. The pessimistic lock on the room-type row
 * must make exactly {@code capacity} requests succeed, never more.
 */
class ConcurrencyIT extends IntegrationTestBase {

    /** Runs all tasks at the same instant and returns how many returned true. */
    private int runSimultaneously(List<Callable<Boolean>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (Callable<Boolean> task : tasks) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return task.call();
            }));
        }
        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (f.get(60, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        pool.shutdownNow();
        return successes;
    }

    private Callable<Boolean> bookingAttempt(RoomType rt, int i) {
        return () -> {
            try {
                bookingService.create(new CreateBookingRequest(hotelId(rt), day(10), day(13),
                        "Guest " + i, "guest" + i + "@example.com"));
                return true;
            } catch (ApiException ex) {
                assertThat(ex.getCode()).isEqualTo("ROOM_UNAVAILABLE");
                return false;
            }
        };
    }

    @Test
    void twoUsersRacingForTheLastRoomOnlyOneWins() throws Exception {
        RoomType rt = createRoomType(1);

        int successes = runSimultaneously(List.of(bookingAttempt(rt, 1), bookingAttempt(rt, 2)));

        assertThat(successes).isEqualTo(1);
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CONFIRMED)).isEqualTo(1);
    }

    @Test
    void manyUsersRacingForAFewRoomsNeverOversell() throws Exception {
        RoomType rt = createRoomType(3);
        List<Callable<Boolean>> attempts = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            attempts.add(bookingAttempt(rt, i));
        }

        int successes = runSimultaneously(attempts);

        assertThat(successes).isEqualTo(3);
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CONFIRMED)).isEqualTo(3);
        assertThat(available(rt, 10, 13)).isZero();
    }

    @Test
    void simultaneousCancellationsOfTheSameBookingSucceedExactlyOnce() throws Exception {
        RoomType rt = createRoomType(1);
        BookingResponse booking = book(rt, 10, 13, "owner@example.com");
        Callable<Boolean> cancel = () -> {
            try {
                bookingService.cancel(booking.reference(), "owner@example.com");
                return true;
            } catch (ApiException ex) {
                assertThat(ex.getCode()).isEqualTo("ALREADY_CANCELLED");
                return false;
            }
        };

        int successes = runSimultaneously(List.of(cancel, cancel, cancel, cancel));

        assertThat(successes).isEqualTo(1);
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CANCELLED)).isEqualTo(1);
        assertThat(available(rt, 10, 13)).isEqualTo(1);     // released once, not four times
    }

    @Test
    void acceptingTheSameOfferSimultaneouslyCreatesOnlyOneBooking() throws Exception {
        RoomType rt = createRoomType(1);
        BookingResponse booking = book(rt, 10, 13, "owner@example.com");
        join(rt, 10, 13, "waiter@example.com");
        bookingService.cancel(booking.reference(), "owner@example.com");
        String offerRef = waitlistService.lookup(waitlistRepo.findAll().get(0).getReference(), "waiter@example.com")
                .offerReference();

        Callable<Boolean> accept = () -> {
            try {
                waitlistService.acceptOffer(offerRef, "waiter@example.com");
                return true;
            } catch (ApiException ex) {
                assertThat(ex.getCode()).isEqualTo("OFFER_ALREADY_ACCEPTED");
                return false;
            }
        };

        int successes = runSimultaneously(List.of(accept, accept, accept));

        assertThat(successes).isEqualTo(1);
        assertThat(bookingRepo.countByRoomTypeIdAndStatus(rt.getId(), BookingStatus.CONFIRMED)).isEqualTo(1);
    }
}
