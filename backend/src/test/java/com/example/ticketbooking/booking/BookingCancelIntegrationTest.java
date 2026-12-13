package com.example.ticketbooking.booking;

import static com.example.ticketbooking.support.TestEvents.newEvent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ticketbooking.event.Event;
import com.example.ticketbooking.event.EventRepository;
import com.example.ticketbooking.support.AbstractIntegrationTest;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class BookingCancelIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private BookingRepository bookingRepository;

    private User alice;
    private User bob;
    private Event event;

    @BeforeEach
    void setUpData() {
        alice = createUser("alice@example.com", Role.USER);
        bob = createUser("bob@example.com", Role.USER);
        event = eventRepository.save(newEvent("CN-1", Instant.now().plus(10, ChronoUnit.DAYS), "25.00", 10));
    }

    /** Books through the real API and returns the new booking id. */
    private long bookAs(User user, int tickets) throws Exception {
        String body = mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("tickets", tickets))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    private int seats() {
        return eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable();
    }

    @Test
    void myBookingsListsOnlyTheLoggedInUsersBookingsNewestFirst() throws Exception {
        bookAs(alice, 1);
        bookAs(bob, 2);
        long latest = bookAs(alice, 3);

        mockMvc.perform(get("/api/bookings/me").header("Authorization", bearer(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(latest))
                .andExpect(jsonPath("$[0].eventCode").value("CN-1"))
                .andExpect(jsonPath("$[0].tickets").value(3))
                .andExpect(jsonPath("$[0].totalPrice").value(75.0))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].cancellable").value(true));
    }

    @Test
    void myBookingsRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/bookings/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void ownerCanCancelAndSeatsAreReturned() throws Exception {
        long id = bookAs(alice, 4);
        assertThat(seats()).isEqualTo(6);

        mockMvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellable").value(false));

        assertThat(seats()).isEqualTo(10);
        assertThat(bookingRepository.findById(id).orElseThrow().getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void cancellingTwiceIsRejectedAndSeatsAreNotReturnedTwice() throws Exception {
        long id = bookAs(alice, 4);
        mockMvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(alice)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(alice)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());

        assertThat(seats()).isEqualTo(10);
    }

    @Test
    void anotherUserCannotCancelSomeoneElsesBooking() throws Exception {
        long id = bookAs(alice, 4);

        mockMvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(bob)))
                .andExpect(status().isForbidden());

        assertThat(seats()).isEqualTo(6);
        assertThat(bookingRepository.findById(id).orElseThrow().getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void administratorCannotCancelAnotherUsersBookingEither() throws Exception {
        User admin = createUser("admin@example.com", Role.ADMIN);
        long id = bookAs(alice, 1);

        mockMvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(admin)))
                .andExpect(status().isForbidden());
    }

    @Test
    void cannotCancelAfterTheEventHasStarted() throws Exception {
        long id = bookAs(alice, 2);
        // Time passes: the event now lies in the past.
        Event started = eventRepository.findById(event.getId()).orElseThrow();
        started.setEventDateTime(Instant.now().minus(1, ChronoUnit.HOURS));
        eventRepository.save(started);

        mockMvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(alice)))
                .andExpect(status().isConflict());

        assertThat(seats()).isEqualTo(8);
        mockMvc.perform(get("/api/bookings/me").header("Authorization", bearer(alice)))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].cancellable").value(false));
    }

    @Test
    void cancelUnknownBookingIsNotFound() throws Exception {
        mockMvc.perform(post("/api/bookings/9999/cancel").header("Authorization", bearer(alice)))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelRequiresLogin() throws Exception {
        long id = bookAs(alice, 1);

        mockMvc.perform(post("/api/bookings/" + id + "/cancel")).andExpect(status().isUnauthorized());
    }

    @Test
    void cancelledSeatsCanBeBookedAgain() throws Exception {
        long id = bookAs(alice, 10);
        mockMvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(alice)))
                .andExpect(status().isOk());

        bookAs(bob, 10);

        assertThat(seats()).isZero();
    }
}
