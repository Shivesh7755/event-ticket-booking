package com.example.ticketbooking.booking;

import com.example.ticketbooking.common.ApiException;
import com.example.ticketbooking.event.Event;
import com.example.ticketbooking.event.EventRepository;
import com.example.ticketbooking.user.User;
import com.example.ticketbooking.user.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for booking tickets. */
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, EventRepository eventRepository,
                          UserRepository userRepository, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    /**
     * Books tickets. Rules: at least 1 ticket, event must not have started, enough seats must be left.
     *
     * <p>The final seat reduction is ONE guarded database statement
     * ("seats = seats - n WHERE seats >= n"). If two people race for the last seats, the database lets
     * only one of them win, so seats can never go below zero and nothing is oversold.
     */
    @Transactional
    public BookingResponse book(Long userId, Long eventId, int tickets) {
        if (tickets < 1) {
            throw ApiException.badRequest("Number of tickets must be a whole number of at least 1");
        }
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> ApiException.notFound("Event " + eventId + " was not found"));

        Instant now = clock.instant();
        if (!event.getEventDateTime().isAfter(now)) {
            throw ApiException.conflict("This event has already started and can no longer be booked");
        }
        int available = event.getSeatsAvailable();
        if (available == 0) {
            throw ApiException.conflict("This event is sold out");
        }
        if (tickets > available) {
            throw ApiException.conflict("Only " + available + " seats are available");
        }
        if (eventRepository.reserveSeats(eventId, tickets) == 0) {
            throw ApiException.conflict("Not enough seats are available any more");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Your account no longer exists"));
        BigDecimal total = event.getTicketPrice().multiply(BigDecimal.valueOf(tickets));
        Booking booking = bookingRepository.save(
                new Booking(user, event, tickets, total, now, BookingStatus.CONFIRMED));
        return BookingResponse.from(booking, now);
    }

    /** The logged-in user's own bookings, newest first. */
    @Transactional(readOnly = true)
    public List<BookingResponse> listMine(Long userId) {
        Instant now = clock.instant();
        return bookingRepository.findAllByUserIdWithEvent(userId).stream()
                .map(booking -> BookingResponse.from(booking, now))
                .toList();
    }

    /**
     * Cancels a booking. Rules: only the owner, only while CONFIRMED, only before the event starts.
     * The tickets go back to the event's seats in one database statement.
     */
    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> ApiException.notFound("Booking " + bookingId + " was not found"));

        if (!booking.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("You can only cancel your own bookings");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw ApiException.conflict("This booking has already been cancelled");
        }
        Instant now = clock.instant();
        Event event = booking.getEvent();
        if (!event.getEventDateTime().isAfter(now)) {
            throw ApiException.conflict("Bookings cannot be cancelled after the event has started");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        eventRepository.increaseSeats(event.getId(), booking.getTickets());
        return BookingResponse.from(booking, now);
    }
}
