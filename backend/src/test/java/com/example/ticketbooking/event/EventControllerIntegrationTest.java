package com.example.ticketbooking.event;

import static com.example.ticketbooking.support.TestEvents.newEvent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ticketbooking.support.AbstractIntegrationTest;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class EventControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EventRepository eventRepository;

    private User admin;
    private User user;

    @BeforeEach
    void createAccounts() {
        admin = createUser("admin@example.com", Role.ADMIN);
        user = createUser("user@example.com", Role.USER);
    }

    private Map<String, Object> eventBody(String code) {
        Map<String, Object> body = new HashMap<>();
        body.put("eventCode", code);
        body.put("name", "Rock Night");
        body.put("venue", "City Arena");
        body.put("category", "concert");
        body.put("eventDateTime", Instant.now().plus(30, ChronoUnit.DAYS).toString());
        body.put("ticketPrice", 49.99);
        body.put("seatsAvailable", 100);
        return body;
    }

    private ResultActions create(User as, Map<String, Object> body) throws Exception {
        var request = post("/api/events").contentType(MediaType.APPLICATION_JSON).content(json(body));
        if (as != null) {
            request.header("Authorization", bearer(as));
        }
        return mockMvc.perform(request);
    }

    // ---- create ----

    @Test
    void adminCanCreateEvent() throws Exception {
        create(admin, eventBody("rock-1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.eventCode").value("ROCK-1"))
                .andExpect(jsonPath("$.name").value("Rock Night"))
                .andExpect(jsonPath("$.venue").value("City Arena"))
                .andExpect(jsonPath("$.category").value("concert"))
                .andExpect(jsonPath("$.ticketPrice").value(49.99))
                .andExpect(jsonPath("$.seatsAvailable").value(100));
        assertThat(eventRepository.count()).isEqualTo(1);
    }

    @Test
    void normalUserCannotCreateEvent() throws Exception {
        create(user, eventBody("ROCK-1")).andExpect(status().isForbidden());
        assertThat(eventRepository.count()).isZero();
    }

    @Test
    void anonymousCannotCreateEvent() throws Exception {
        create(null, eventBody("ROCK-1")).andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEventCodeIsRejectedOnCreate() throws Exception {
        create(admin, eventBody("ROCK-1")).andExpect(status().isCreated());

        create(admin, eventBody("rock-1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());
        assertThat(eventRepository.count()).isEqualTo(1);
    }

    @Test
    void invalidEventIsRejectedWithFieldErrors() throws Exception {
        Map<String, Object> body = eventBody("ROCK-1");
        body.put("name", "");
        body.put("ticketPrice", -1);
        body.put("seatsAvailable", -5);
        body.remove("eventDateTime");

        create(admin, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.ticketPrice").exists())
                .andExpect(jsonPath("$.fieldErrors.seatsAvailable").exists())
                .andExpect(jsonPath("$.fieldErrors.eventDateTime").exists());
    }

    // ---- list upcoming ----

    @Test
    void listShowsOnlyUpcomingEventsSortedByDate() throws Exception {
        Instant now = Instant.now();
        eventRepository.save(newEvent("LATER", now.plus(20, ChronoUnit.DAYS), "10.00", 5));
        eventRepository.save(newEvent("PAST", now.minus(2, ChronoUnit.DAYS), "10.00", 5));
        eventRepository.save(newEvent("SOON", now.plus(2, ChronoUnit.DAYS), "10.00", 5));

        mockMvc.perform(get("/api/events").header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].eventCode").value("SOON"))
                .andExpect(jsonPath("$[1].eventCode").value("LATER"));
    }

    @Test
    void listRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
    }

    // ---- update ----

    private ResultActions update(User as, Long id, Map<String, Object> body) throws Exception {
        return mockMvc.perform(put("/api/events/" + id)
                .header("Authorization", bearer(as))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    @Test
    void adminCanUpdateEvent() throws Exception {
        Event saved = eventRepository.save(newEvent("OLD-1", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));
        Map<String, Object> body = eventBody("NEW-1");
        body.put("name", "Renamed");
        body.remove("seatsAvailable");

        update(admin, saved.getId(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventCode").value("NEW-1"))
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.seatsAvailable").value(30));
    }

    @Test
    void normalUserCannotUpdateEvent() throws Exception {
        Event saved = eventRepository.save(newEvent("OLD-1", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        update(user, saved.getId(), eventBody("NEW-1")).andExpect(status().isForbidden());
    }

    @Test
    void updateRejectsCodeBelongingToAnotherEvent() throws Exception {
        eventRepository.save(newEvent("TAKEN", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));
        Event other = eventRepository.save(newEvent("OTHER", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        update(admin, other.getId(), eventBody("taken")).andExpect(status().isConflict());
    }

    @Test
    void updateAllowsKeepingTheSameCode() throws Exception {
        Event saved = eventRepository.save(newEvent("SAME", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        update(admin, saved.getId(), eventBody("SAME")).andExpect(status().isOk());
    }

    @Test
    void updateUnknownEventIsNotFound() throws Exception {
        update(admin, 9999L, eventBody("X-1")).andExpect(status().isNotFound());
    }

    // ---- delete ----

    @Test
    void adminCanDeleteEvent() throws Exception {
        Event saved = eventRepository.save(newEvent("DEL-1", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        mockMvc.perform(delete("/api/events/" + saved.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        assertThat(eventRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    void normalUserCannotDeleteEvent() throws Exception {
        Event saved = eventRepository.save(newEvent("DEL-1", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        mockMvc.perform(delete("/api/events/" + saved.getId()).header("Authorization", bearer(user)))
                .andExpect(status().isForbidden());
        assertThat(eventRepository.existsById(saved.getId())).isTrue();
    }

    @Test
    void deleteUnknownEventIsNotFound() throws Exception {
        mockMvc.perform(delete("/api/events/9999").header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
    }

    // ---- add seats ----

    private ResultActions addSeats(User as, Long id, Object seats) throws Exception {
        return mockMvc.perform(post("/api/events/" + id + "/add-seats")
                .header("Authorization", bearer(as))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("seats", seats))));
    }

    @Test
    void adminCanAddSeats() throws Exception {
        Event saved = eventRepository.save(newEvent("SEAT-1", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        addSeats(admin, saved.getId(), 50)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(80));
        assertThat(eventRepository.findById(saved.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(80);
    }

    @Test
    void normalUserCannotAddSeats() throws Exception {
        Event saved = eventRepository.save(newEvent("SEAT-1", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        addSeats(user, saved.getId(), 50).andExpect(status().isForbidden());
    }

    @Test
    void addSeatsRejectsZero() throws Exception {
        Event saved = eventRepository.save(newEvent("SEAT-1", Instant.now().plus(5, ChronoUnit.DAYS), "10.00", 30));

        addSeats(admin, saved.getId(), 0).andExpect(status().isBadRequest());
        assertThat(eventRepository.findById(saved.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(30);
    }

    @Test
    void addSeatsToUnknownEventIsNotFound() throws Exception {
        addSeats(admin, 9999L, 10).andExpect(status().isNotFound());
    }
}
