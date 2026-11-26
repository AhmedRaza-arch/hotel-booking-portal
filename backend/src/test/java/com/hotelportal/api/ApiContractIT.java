package com.hotelportal.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotelportal.entity.RoomType;
import com.hotelportal.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** HTTP-level checks: status codes, JSON shapes and the consistent error format. */
@AutoConfigureMockMvc
class ApiContractIT extends IntegrationTestBase {

    @Autowired MockMvc mvc;

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String bookingJson(Long hotelId, String in, String out, String name, String email) {
        return """
                {"hotelId": %d, "checkIn": "%s", "checkOut": "%s", "customerName": "%s", "customerEmail": "%s"}
                """.formatted(hotelId, in, out, name, email);
    }

    @Test
    void listsHotelsWithRoomPricingAndNoAvailabilityBlockWhenNoDatesGiven() throws Exception {
        createRoomType(4);
        mvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Test Hotel"))
                .andExpect(jsonPath("$[0].location").value("Mumbai, Maharashtra"))
                .andExpect(jsonPath("$[0].room.pricePerNight").value(5000.00))
                .andExpect(jsonPath("$[0].room.totalRooms").value(4))
                .andExpect(jsonPath("$[0].availability").doesNotExist());
    }

    @Test
    void searchFiltersByLocationText() throws Exception {
        createRoomType(1);
        mvc.perform(get("/api/hotels").param("location", "mumb")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/hotels").param("location", "goa")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void searchWithDatesReportsAvailabilityAndSoldOut() throws Exception {
        RoomType rt = createRoomType(1);
        book(rt, 10, 13, "a@example.com");

        mvc.perform(get("/api/hotels").param("checkIn", day(10).toString()).param("checkOut", day(13).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availability.soldOut").value(true))
                .andExpect(jsonPath("$[0].availability.availableRooms").value(0));
        mvc.perform(get("/api/hotels").param("checkIn", day(13).toString()).param("checkOut", day(15).toString()))
                .andExpect(jsonPath("$[0].availability.soldOut").value(false))
                .andExpect(jsonPath("$[0].availability.quote.totalAmount").value(11200.00));
    }

    @Test
    void searchWithOnlyOneDateIsABadRequest() throws Exception {
        createRoomType(1);
        mvc.perform(get("/api/hotels").param("checkIn", day(10).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("checkOut"));
    }

    @Test
    void unknownHotelIs404WithTheStandardErrorShape() throws Exception {
        mvc.perform(get("/api/hotels/424242"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/hotels/424242"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void createBookingReturns201AndTheNewBooking() throws Exception {
        RoomType rt = createRoomType(2);
        postJson("/api/bookings", bookingJson(hotelId(rt), day(10).toString(), day(12).toString(), "Asha Rao", "asha@example.com"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference", matchesPattern("HB-[A-Z0-9]{8}")))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.nights").value(2))
                .andExpect(jsonPath("$.totalAmount").value(11200.00))
                .andExpect(jsonPath("$.currency").value("INR"));
    }

    @Test
    void invalidBodyReportsEveryFieldProblem() throws Exception {
        RoomType rt = createRoomType(1);
        postJson("/api/bookings", bookingJson(hotelId(rt), day(10).toString(), day(12).toString(), "", "not-an-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[?(@.field=='customerName')]").exists())
                .andExpect(jsonPath("$.fieldErrors[?(@.field=='customerEmail')]").exists());
    }

    @Test
    void pastCheckInIsRejectedWithAFieldError() throws Exception {
        RoomType rt = createRoomType(1);
        postJson("/api/bookings", bookingJson(hotelId(rt), day(-3).toString(), day(2).toString(), "Asha", "asha@example.com"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("checkIn"))
                .andExpect(jsonPath("$.fieldErrors[0].message", containsString("past")));
    }

    @Test
    void malformedDateIs400WithoutLeakingInternals() throws Exception {
        RoomType rt = createRoomType(1);
        postJson("/api/bookings", bookingJson(hotelId(rt), "10/12/2026", day(12).toString(), "Asha", "asha@example.com"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message", not(containsString("Exception"))))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void fullyBookedStayIs409AndLookupWithWrongEmailIs404() throws Exception {
        RoomType rt = createRoomType(1);
        postJson("/api/bookings", bookingJson(hotelId(rt), day(10).toString(), day(12).toString(), "Asha", "asha@example.com"))
                .andExpect(status().isCreated());
        postJson("/api/bookings", bookingJson(hotelId(rt), day(10).toString(), day(12).toString(), "Ben", "ben@example.com"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_UNAVAILABLE"));

        String ref = bookingRepo.findAll().get(0).getReference();
        postJson("/api/bookings/lookup", "{\"reference\": \"" + ref + "\", \"email\": \"ben@example.com\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        postJson("/api/bookings/lookup", "{\"reference\": \"" + ref + "\", \"email\": \"asha@example.com\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hotel.name").value("Test Hotel"))
                .andExpect(jsonPath("$.customerName").value("Asha"));
    }

    @Test
    void cancelThenDuplicateCancelIs409() throws Exception {
        RoomType rt = createRoomType(1);
        String ref = book(rt, 10, 12, "asha@example.com").reference();
        String body = "{\"email\": \"asha@example.com\"}";

        postJson("/api/bookings/" + ref + "/cancel", body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        postJson("/api/bookings/" + ref + "/cancel", body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_CANCELLED"));
    }

    @Test
    void waitlistFlowOverHttp() throws Exception {
        RoomType rt = createRoomType(1);
        String ownerRef = book(rt, 10, 12, "owner@example.com").reference();
        String joinBody = """
                {"hotelId": %d, "checkIn": "%s", "checkOut": "%s", "customerName": "Wendy", "customerEmail": "wendy@example.com"}
                """.formatted(hotelId(rt), day(10), day(12));

        postJson("/api/waitlist", joinBody)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.queuePosition").value(1));
        postJson("/api/bookings/" + ownerRef + "/cancel", "{\"email\": \"owner@example.com\"}").andExpect(status().isOk());

        String wlRef = waitlistRepo.findAll().get(0).getReference();
        postJson("/api/waitlist/lookup", "{\"reference\": \"" + wlRef + "\", \"email\": \"wendy@example.com\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFFERED"))
                .andExpect(jsonPath("$.offerReference", matchesPattern("OFR-[A-Z0-9]{20}")));

        String offerRef = offerRepo.findAll().get(0).getReference();
        postJson("/api/offers/lookup", "{\"offerReference\": \"" + offerRef + "\", \"email\": \"wendy@example.com\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.quote.totalAmount").value(11200.00));
        postJson("/api/offers/" + offerRef + "/accept", "{\"email\": \"wendy@example.com\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("WAITLIST_OFFER"));
        postJson("/api/offers/" + offerRef + "/accept", "{\"email\": \"wendy@example.com\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OFFER_ALREADY_ACCEPTED"));
    }

    @Test
    void joiningTheWaitlistWhileRoomsAreFreeIs409() throws Exception {
        RoomType rt = createRoomType(2);
        postJson("/api/waitlist", """
                {"hotelId": %d, "checkIn": "%s", "checkOut": "%s", "customerName": "Wendy", "customerEmail": "wendy@example.com"}
                """.formatted(hotelId(rt), day(10), day(12)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOMS_AVAILABLE"));
    }
}
