package com.example.ticketbooking.booking;

import static com.example.ticketbooking.support.TestEvents.newEvent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class BookingControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private BookingRepository bookingRepository;

    private User alice;

    @BeforeEach
    void createAccount() {
        alice = createUser("alice@example.com", Role.USER);
    }

    private Event futureEvent(String code, String price, int seats) {
        return eventRepository.save(newEvent(code, Instant.now().plus(10, ChronoUnit.DAYS), price, seats));
    }

    private ResultActions book(User as, Long eventId, String rawJson) throws Exception {
        var request = post("/api/events/" + eventId + "/book")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawJson);
        if (as != null) {
            request.header("Authorization", bearer(as));
        }
        return mockMvc.perform(request);
    }

    private ResultActions book(User as, Long eventId, int tickets) throws Exception {
        return book(as, eventId, json(Map.of("tickets", tickets)));
    }

    private int seatsOf(Event event) {
        return eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable();
    }

    @Test
    void bookingReducesSeatsAndStoresTheBooking() throws Exception {
        Event event = futureEvent("BK-1", "50.00", 10);

        book(alice, event.getId(), 3)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.eventId").value(event.getId()))
                .andExpect(jsonPath("$.tickets").value(3))
                .andExpect(jsonPath("$.totalPrice").value(150.0))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.bookedAt").isNotEmpty());

        assertThat(seatsOf(event)).isEqualTo(7);
        assertThat(bookingRepository.count()).isEqualTo(1);
    }

    @Test
    void totalPriceUsesThePriceAtBookingTime() throws Exception {
        Event event = futureEvent("BK-2", "20.00", 10);
        book(alice, event.getId(), 2).andExpect(status().isCreated());

        event = eventRepository.findById(event.getId()).orElseThrow();
        event.setTicketPrice(new java.math.BigDecimal("99.00"));
        eventRepository.save(event);

        Booking stored = bookingRepository.findAll().get(0);
        assertThat(stored.getTotalPrice()).isEqualByComparingTo("40.00");
    }

    @Test
    void invalidTicketCountsAreRejectedAndSeatsDoNotChange() throws Exception {
        Event event = futureEvent("BK-3", "10.00", 10);

        book(alice, event.getId(), 0).andExpect(status().isBadRequest());
        book(alice, event.getId(), -1).andExpect(status().isBadRequest());
        book(alice, event.getId(), "{\"tickets\": 1.5}").andExpect(status().isBadRequest());
        book(alice, event.getId(), "{\"tickets\": \"abc\"}").andExpect(status().isBadRequest());
        book(alice, event.getId(), "{}").andExpect(status().isBadRequest());
        book(alice, event.getId(), "").andExpect(status().isBadRequest());

        assertThat(seatsOf(event)).isEqualTo(10);
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void bookingMoreThanAvailableIsRejectedAndSeatsDoNotChange() throws Exception {
        Event event = futureEvent("BK-4", "10.00", 2);

        book(alice, event.getId(), 3)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());

        assertThat(seatsOf(event)).isEqualTo(2);
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void soldOutEventCannotBeBooked() throws Exception {
        Event event = futureEvent("BK-5", "10.00", 1);
        book(alice, event.getId(), 1).andExpect(status().isCreated());

        book(alice, event.getId(), 1).andExpect(status().isConflict());

        assertThat(seatsOf(event)).isZero();
    }

    @Test
    void pastEventCannotBeBooked() throws Exception {
        Event past = eventRepository.save(newEvent("OLD-1", Instant.now().minus(1, ChronoUnit.DAYS), "10.00", 10));

        book(alice, past.getId(), 1).andExpect(status().isConflict());

        assertThat(seatsOf(past)).isEqualTo(10);
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void unknownEventIsNotFound() throws Exception {
        book(alice, 9999L, 1).andExpect(status().isNotFound());
    }

    @Test
    void bookingRequiresLogin() throws Exception {
        Event event = futureEvent("BK-6", "10.00", 10);

        book(null, event.getId(), 1).andExpect(status().isUnauthorized());

        assertThat(seatsOf(event)).isEqualTo(10);
    }

    @Test
    void eventWithBookingsCannotBeDeleted() throws Exception {
        User admin = createUser("admin@example.com", Role.ADMIN);
        Event event = futureEvent("BK-7", "10.00", 10);
        book(alice, event.getId(), 1).andExpect(status().isCreated());

        mockMvc.perform(delete("/api/events/" + event.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());

        assertThat(eventRepository.existsById(event.getId())).isTrue();
    }

    /**
     * 20 people try to book 1 ticket each while only 5 seats exist.
     * Exactly 5 must succeed and seats must end at 0, never below.
     */
    @Test
    void concurrentBookingsNeverSellMoreSeatsThanExist() throws Exception {
        Event event = futureEvent("RACE-1", "10.00", 5);
        String authorization = bearer(alice);
        String body = json(Map.of("tickets", 1));
        int attempts = 20;

        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch ready = new CountDownLatch(attempts);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            Callable<Integer> attempt = () -> {
                ready.countDown();
                go.await();
                return mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                                .header("Authorization", authorization)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                        .andReturn().getResponse().getStatus();
            };
            results.add(pool.submit(attempt));
        }
        ready.await();
        go.countDown();

        int created = 0;
        int rejected = 0;
        for (Future<Integer> result : results) {
            int httpStatus = result.get(60, TimeUnit.SECONDS);
            if (httpStatus == 201) {
                created++;
            } else if (httpStatus == 409) {
                rejected++;
            }
        }
        pool.shutdown();

        assertThat(created).isEqualTo(5);
        assertThat(rejected).isEqualTo(15);
        assertThat(seatsOf(event)).isZero();
        assertThat(bookingRepository.count()).isEqualTo(5);
    }
}
