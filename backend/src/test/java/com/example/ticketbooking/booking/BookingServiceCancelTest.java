package com.example.ticketbooking.booking;

import static com.example.ticketbooking.support.ApiAssertions.assertApiException;
import static com.example.ticketbooking.support.TestBookings.booking;
import static com.example.ticketbooking.support.TestEvents.event;
import static com.example.ticketbooking.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ticketbooking.event.Event;
import com.example.ticketbooking.event.EventRepository;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import com.example.ticketbooking.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/** Unit tests for cancelling bookings and listing "my bookings". */
@ExtendWith(MockitoExtension.class)
class BookingServiceCancelTest {

    private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");
    private static final Instant LATER = Instant.parse("2027-03-01T18:00:00Z");

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private EventRepository eventRepository;
    @Mock
    private UserRepository userRepository;

    private BookingService service;
    private final User alice = user(1L, "alice@example.com", Role.USER);
    private final User bob = user(2L, "bob@example.com", Role.USER);

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, eventRepository, userRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Booking stubBooking(User owner, Instant eventTime, BookingStatus status) {
        Event event = event(10L, "E-10", eventTime, "50.00", 7);
        Booking booking = booking(5L, owner, event, 3, status);
        when(bookingRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(booking));
        return booking;
    }

    @Test
    void cancelMarksBookingCancelledAndReturnsSeats() {
        Booking booking = stubBooking(alice, LATER, BookingStatus.CONFIRMED);

        BookingResponse response = service.cancel(1L, 5L);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(response.cancellable()).isFalse();
        verify(eventRepository).increaseSeats(10L, 3);
    }

    @Test
    void cancelByAnotherUserIsForbiddenAndChangesNothing() {
        Booking booking = stubBooking(alice, LATER, BookingStatus.CONFIRMED);

        assertApiException(() -> service.cancel(bob.getId(), 5L), HttpStatus.FORBIDDEN);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(eventRepository, never()).increaseSeats(anyLong(), anyInt());
    }

    @Test
    void cancellingTwiceIsRejectedAndSeatsAreNotReturnedTwice() {
        stubBooking(alice, LATER, BookingStatus.CANCELLED);

        assertApiException(() -> service.cancel(1L, 5L), HttpStatus.CONFLICT);

        verify(eventRepository, never()).increaseSeats(anyLong(), anyInt());
    }

    @Test
    void cancelAfterEventStartedIsRejected() {
        Booking booking = stubBooking(alice, NOW.minusSeconds(1), BookingStatus.CONFIRMED);

        assertApiException(() -> service.cancel(1L, 5L), HttpStatus.CONFLICT);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(eventRepository, never()).increaseSeats(anyLong(), anyInt());
    }

    @Test
    void cancelWhenEventStartsExactlyNowIsRejected() {
        stubBooking(alice, NOW, BookingStatus.CONFIRMED);

        assertApiException(() -> service.cancel(1L, 5L), HttpStatus.CONFLICT);
    }

    @Test
    void cancelUnknownBookingIsNotFound() {
        when(bookingRepository.findByIdForUpdate(5L)).thenReturn(Optional.empty());

        assertApiException(() -> service.cancel(1L, 5L), HttpStatus.NOT_FOUND);
    }

    @Test
    void myBookingsShowsCancellableOnlyForConfirmedFutureBookings() {
        Event future = event(10L, "FUT", LATER, "10.00", 5);
        Event past = event(11L, "PST", NOW.minusSeconds(3600), "10.00", 5);
        List<Booking> bookings = List.of(
                booking(1L, alice, future, 2, BookingStatus.CONFIRMED),
                booking(2L, alice, future, 1, BookingStatus.CANCELLED),
                booking(3L, alice, past, 1, BookingStatus.CONFIRMED));
        when(bookingRepository.findAllByUserIdWithEvent(1L)).thenReturn(bookings);

        List<BookingResponse> result = service.listMine(1L);

        assertThat(result).extracting(BookingResponse::cancellable).containsExactly(true, false, false);
        assertThat(result).extracting(BookingResponse::id).containsExactly(1L, 2L, 3L);
    }
}
