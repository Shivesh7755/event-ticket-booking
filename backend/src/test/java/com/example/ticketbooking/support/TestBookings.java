package com.example.ticketbooking.support;

import com.example.ticketbooking.booking.Booking;
import com.example.ticketbooking.booking.BookingStatus;
import com.example.ticketbooking.event.Event;
import com.example.ticketbooking.user.User;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.test.util.ReflectionTestUtils;

/** Builds {@link Booking} objects (with an id) for unit tests. */
public final class TestBookings {

    private TestBookings() {
    }

    public static Booking booking(Long id, User user, Event event, int tickets, BookingStatus status) {
        BigDecimal total = event.getTicketPrice().multiply(BigDecimal.valueOf(tickets));
        Booking booking = new Booking(user, event, tickets, total, Instant.parse("2027-01-01T09:00:00Z"), status);
        ReflectionTestUtils.setField(booking, "id", id);
        return booking;
    }
}
