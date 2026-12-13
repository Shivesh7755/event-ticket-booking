package com.example.ticketbooking.event;

import static com.example.ticketbooking.support.ApiAssertions.assertApiException;
import static com.example.ticketbooking.support.TestEvents.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ticketbooking.booking.BookingRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class EventServiceSearchTest {

    private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");

    @Mock
    private EventRepository eventRepository;
    @Mock
    private BookingRepository bookingRepository;

    private EventService service;

    @BeforeEach
    void setUp() {
        service = new EventService(eventRepository, bookingRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static EventSearchCriteria criteria(Instant from, Instant to, String minPrice, String maxPrice) {
        return new EventSearchCriteria(null, null, null, from, to,
                minPrice == null ? null : new BigDecimal(minPrice),
                maxPrice == null ? null : new BigDecimal(maxPrice));
    }

    @Test
    void searchReturnsEventsFoundByTheRepository() {
        Event match = event(1L, "MATCH", NOW.plusSeconds(86400), "20.00", 10);
        when(eventRepository.findAll(ArgumentMatchers.<Specification<Event>>any(), any(Sort.class)))
                .thenReturn(List.of(match));

        List<EventResponse> result = service.search(criteria(null, null, null, null));

        assertThat(result).extracting(EventResponse::eventCode).containsExactly("MATCH");
    }

    @Test
    void searchRejectsMinPriceGreaterThanMaxPrice() {
        assertApiException(() -> service.search(criteria(null, null, "50", "10")), HttpStatus.BAD_REQUEST);

        verify(eventRepository, never()).findAll(ArgumentMatchers.<Specification<Event>>any(), any(Sort.class));
    }

    @Test
    void searchRejectsDateRangeThatEndsBeforeItStarts() {
        assertApiException(() -> service.search(criteria(NOW.plusSeconds(100), NOW, null, null)),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void searchAcceptsEqualBoundaries() {
        when(eventRepository.findAll(ArgumentMatchers.<Specification<Event>>any(), any(Sort.class)))
                .thenReturn(List.of());

        assertThat(service.search(criteria(NOW, NOW, "10", "10"))).isEmpty();
    }
}
