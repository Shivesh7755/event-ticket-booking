package com.example.ticketbooking.event;

import static com.example.ticketbooking.support.TestEvents.newEvent;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class EventTest {

    private static final Instant START = Instant.parse("2027-03-01T18:00:00Z");

    @Test
    void hasNotStartedBeforeItsStartTime() {
        assertThat(newEvent("E-1", START, "10.00", 5).hasStarted(START.minusSeconds(1))).isFalse();
    }

    @Test
    void hasStartedExactlyAtItsStartTime() {
        assertThat(newEvent("E-1", START, "10.00", 5).hasStarted(START)).isTrue();
    }

    @Test
    void hasStartedAfterItsStartTime() {
        assertThat(newEvent("E-1", START, "10.00", 5).hasStarted(START.plusSeconds(1))).isTrue();
    }
}
