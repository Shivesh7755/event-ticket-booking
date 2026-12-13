package com.example.ticketbooking.booking;

import static com.example.ticketbooking.support.ApiAssertions.assertApiException;
import static com.example.ticketbooking.support.TestEvents.event;
import static com.example.ticketbooking.support.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.ticketbooking.event.Event;
import com.example.ticketbooking.event.EventRepository;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import com.example.ticketbooking.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/** Unit tests for booking tickets. Repositories are mocked, so no database is needed. */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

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

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, eventRepository, userRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Event stubEvent(Instant when, String price, int seats) {
        Event event = event(10L, "E-10", when, price, seats);
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        return event;
    }

    private void stubSuccessfulBooking(int tickets) {
        when(eventRepository.reserveSeats(10L, tickets)).thenReturn(1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void bookCreatesConfirmedBookingWithTotalPrice() {
        stubEvent(LATER, "50.00", 10);
        stubSuccessfulBooking(3);

        BookingResponse response = service.book(1L, 10L, 3);

        assertThat(response.tickets()).isEqualTo(3);
        assertThat(response.totalPrice()).isEqualByComparingTo("150.00");
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(response.bookedAt()).isEqualTo(NOW);
        assertThat(response.eventId()).isEqualTo(10L);
        assertThat(response.cancellable()).isTrue();
        verify(eventRepository).reserveSeats(10L, 3);
    }

    @Test
    void bookStoresUserEventTicketsPriceAndTime() {
        Event event = stubEvent(LATER, "12.50", 10);
        stubSuccessfulBooking(2);

        service.book(1L, 10L, 2);

        ArgumentCaptor<Booking> saved = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(alice);
        assertThat(saved.getValue().getEvent()).isSameAs(event);
        assertThat(saved.getValue().getTickets()).isEqualTo(2);
        assertThat(saved.getValue().getTotalPrice()).isEqualByComparingTo("25.00");
        assertThat(saved.getValue().getBookedAt()).isEqualTo(NOW);
        assertThat(saved.getValue().getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void bookCanTakeAllRemainingSeats() {
        stubEvent(LATER, "10.00", 4);
        stubSuccessfulBooking(4);

        assertThat(service.book(1L, 10L, 4).tickets()).isEqualTo(4);
    }

    @Test
    void bookRejectsZeroOrNegativeTicketsWithoutTouchingTheDatabase() {
        assertApiException(() -> service.book(1L, 10L, 0), HttpStatus.BAD_REQUEST);
        assertApiException(() -> service.book(1L, 10L, -2), HttpStatus.BAD_REQUEST);

        verifyNoInteractions(eventRepository, bookingRepository, userRepository);
    }

    @Test
    void bookRejectsMoreTicketsThanSeatsAvailableAndChangesNothing() {
        stubEvent(LATER, "10.00", 2);

        assertApiException(() -> service.book(1L, 10L, 3), HttpStatus.CONFLICT);

        verify(eventRepository, never()).reserveSeats(anyLong(), anyInt());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookRejectsSoldOutEvent() {
        stubEvent(LATER, "10.00", 0);

        assertApiException(() -> service.book(1L, 10L, 1), HttpStatus.CONFLICT);

        verify(eventRepository, never()).reserveSeats(anyLong(), anyInt());
    }

    @Test
    void bookRejectsEventThatAlreadyHappened() {
        stubEvent(NOW.minusSeconds(60), "10.00", 10);

        assertApiException(() -> service.book(1L, 10L, 1), HttpStatus.CONFLICT);

        verify(eventRepository, never()).reserveSeats(anyLong(), anyInt());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookRejectsEventThatStartsExactlyNow() {
        stubEvent(NOW, "10.00", 10);

        assertApiException(() -> service.book(1L, 10L, 1), HttpStatus.CONFLICT);
    }

    @Test
    void bookFailsForUnknownEvent() {
        when(eventRepository.findById(10L)).thenReturn(Optional.empty());

        assertApiException(() -> service.book(1L, 10L, 1), HttpStatus.NOT_FOUND);
    }

    @Test
    void bookFailsWhenSomeoneElseTookTheSeatsFirst() {
        stubEvent(LATER, "10.00", 5);
        when(eventRepository.reserveSeats(10L, 5)).thenReturn(0); // lost the race: the guarded UPDATE changed no row

        assertApiException(() -> service.book(1L, 10L, 5), HttpStatus.CONFLICT);

        verify(bookingRepository, never()).save(any());
    }
}
