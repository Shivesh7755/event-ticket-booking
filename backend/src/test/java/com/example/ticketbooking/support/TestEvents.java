package com.example.ticketbooking.support;

import com.example.ticketbooking.event.Event;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.test.util.ReflectionTestUtils;

/** Builds {@link Event} objects for tests. */
public final class TestEvents {

    private TestEvents() {
    }

    /** A new, unsaved event. */
    public static Event newEvent(String code, Instant dateTime, String price, int seats) {
        return new Event(code, "Test Event " + code, "Test Venue", "concert", dateTime, new BigDecimal(price), seats);
    }

    /** An event that already "has an id", for unit tests that never touch the database. */
    public static Event event(Long id, String code, Instant dateTime, String price, int seats) {
        Event event = newEvent(code, dateTime, price, seats);
        ReflectionTestUtils.setField(event, "id", id);
        return event;
    }
}
