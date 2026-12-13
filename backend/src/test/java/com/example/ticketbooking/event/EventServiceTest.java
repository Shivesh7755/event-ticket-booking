package com.example.ticketbooking.event;

import static com.example.ticketbooking.support.ApiAssertions.assertApiException;
import static com.example.ticketbooking.support.TestEvents.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ticketbooking.booking.BookingRepository;
import java.math.BigDecimal;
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

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");
    private static final Instant LATER = Instant.parse("2027-03-01T18:00:00Z");

    @Mock
    private EventRepository eventRepository;
    @Mock
    private BookingRepository bookingRepository;

    private EventService service;

    @BeforeEach
    void setUp() {
        service = new EventService(eventRepository, bookingRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private CreateEventRequest createRequest(String code) {
        return new CreateEventRequest(code, "Tech Summit", "Expo Hall", "conference", LATER,
                new BigDecimal("99.50"), 200);
    }

    private UpdateEventRequest updateRequest(String code, Integer seats) {
        return new UpdateEventRequest(code, "New Name", "New Venue", "sports", LATER.plusSeconds(3600),
                new BigDecimal("10.00"), seats);
    }

    // ---- create ----

    @Test
    void createSavesEventWithNormalizedCode() {
        when(eventRepository.existsByEventCode("TECH-2027")).thenReturn(false);
        when(eventRepository.saveAndFlush(any(Event.class))).thenAnswer(call -> call.getArgument(0));

        EventResponse response = service.create(createRequest("  tech-2027 "));

        assertThat(response.eventCode()).isEqualTo("TECH-2027");
        assertThat(response.name()).isEqualTo("Tech Summit");
        assertThat(response.seatsAvailable()).isEqualTo(200);
        assertThat(response.ticketPrice()).isEqualByComparingTo("99.50");
    }

    @Test
    void createRejectsDuplicateEventCode() {
        when(eventRepository.existsByEventCode("TECH-2027")).thenReturn(true);

        assertApiException(() -> service.create(createRequest("TECH-2027")), HttpStatus.CONFLICT);

        verify(eventRepository, never()).saveAndFlush(any());
    }

    // ---- list ----

    @Test
    void listUpcomingAsksRepositoryForEventsAfterNow() {
        Event upcoming = event(1L, "UP-1", LATER, "10.00", 5);
        when(eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(NOW)).thenReturn(List.of(upcoming));

        List<EventResponse> result = service.listUpcoming();

        assertThat(result).extracting(EventResponse::eventCode).containsExactly("UP-1");
    }

    // ---- update ----

    @Test
    void updateChangesDetailsAndKeepsSeatsWhenNotProvided() {
        Event existing = event(1L, "OLD-1", LATER, "50.00", 40);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeAndIdNot("NEW-1", 1L)).thenReturn(false);
        when(eventRepository.saveAndFlush(any(Event.class))).thenAnswer(call -> call.getArgument(0));

        EventResponse response = service.update(1L, updateRequest("new-1", null));

        assertThat(response.eventCode()).isEqualTo("NEW-1");
        assertThat(response.name()).isEqualTo("New Name");
        assertThat(response.venue()).isEqualTo("New Venue");
        assertThat(response.category()).isEqualTo("sports");
        assertThat(response.ticketPrice()).isEqualByComparingTo("10.00");
        assertThat(response.seatsAvailable()).isEqualTo(40);
    }

    @Test
    void updateAppliesSeatsWhenProvided() {
        Event existing = event(1L, "OLD-1", LATER, "50.00", 40);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeAndIdNot("OLD-1", 1L)).thenReturn(false);
        when(eventRepository.saveAndFlush(any(Event.class))).thenAnswer(call -> call.getArgument(0));

        EventResponse response = service.update(1L, updateRequest("OLD-1", 75));

        assertThat(response.seatsAvailable()).isEqualTo(75);
    }

    @Test
    void updateRejectsCodeUsedByAnotherEvent() {
        Event existing = event(1L, "OLD-1", LATER, "50.00", 40);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeAndIdNot("TAKEN", 1L)).thenReturn(true);

        assertApiException(() -> service.update(1L, updateRequest("TAKEN", null)), HttpStatus.CONFLICT);

        verify(eventRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateFailsForUnknownEvent() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertApiException(() -> service.update(99L, updateRequest("X", null)), HttpStatus.NOT_FOUND);
    }

    // ---- delete ----

    @Test
    void deleteRemovesEvent() {
        Event existing = event(1L, "DEL-1", LATER, "50.00", 40);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEventId(1L)).thenReturn(false);

        service.delete(1L);

        verify(eventRepository).delete(existing);
    }

    @Test
    void deleteRejectsEventThatHasBookings() {
        Event existing = event(1L, "DEL-1", LATER, "50.00", 40);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEventId(1L)).thenReturn(true);

        assertApiException(() -> service.delete(1L), HttpStatus.CONFLICT);

        verify(eventRepository, never()).delete(any(Event.class));
    }

    @Test
    void deleteFailsForUnknownEvent() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertApiException(() -> service.delete(99L), HttpStatus.NOT_FOUND);
    }

    // ---- add seats ----

    @Test
    void addSeatsIncreasesAvailableSeats() {
        when(eventRepository.increaseSeats(1L, 50)).thenReturn(1);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event(1L, "SEAT-1", LATER, "50.00", 90)));

        EventResponse response = service.addSeats(1L, 50);

        assertThat(response.seatsAvailable()).isEqualTo(90);
        verify(eventRepository).increaseSeats(1L, 50);
    }

    @Test
    void addSeatsRejectsZeroOrNegativeAmount() {
        assertApiException(() -> service.addSeats(1L, 0), HttpStatus.BAD_REQUEST);
        assertApiException(() -> service.addSeats(1L, -5), HttpStatus.BAD_REQUEST);

        verify(eventRepository, never()).increaseSeats(anyLong(), anyInt());
    }

    @Test
    void addSeatsFailsForUnknownEvent() {
        when(eventRepository.increaseSeats(99L, 10)).thenReturn(0);

        assertApiException(() -> service.addSeats(99L, 10), HttpStatus.NOT_FOUND);
    }
}
