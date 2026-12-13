package com.example.ticketbooking.event;

import com.example.ticketbooking.booking.BookingRepository;
import com.example.ticketbooking.common.ApiException;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for managing events. */
@Service
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    public EventService(EventRepository eventRepository, BookingRepository bookingRepository, Clock clock) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.clock = clock;
    }

    @Transactional
    public EventResponse create(CreateEventRequest request) {
        String code = normalizeCode(request.eventCode());
        if (eventRepository.existsByEventCode(code)) {
            throw duplicateCode(code);
        }
        Event event = new Event(code, request.name().trim(), request.venue().trim(), request.category().trim(),
                request.eventDateTime(), request.ticketPrice(), request.seatsAvailable());
        return save(event, code);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listUpcoming() {
        return eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(clock.instant())
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    /**
     * Searches ALL events (past and future) by any combination of filters, soonest first.
     * Invalid ranges are rejected before touching the database.
     */
    @Transactional(readOnly = true)
    public List<EventResponse> search(EventSearchCriteria criteria) {
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw ApiException.badRequest("minPrice cannot be greater than maxPrice");
        }
        if (criteria.from() != null && criteria.to() != null && criteria.from().isAfter(criteria.to())) {
            throw ApiException.badRequest("'from' cannot be after 'to'");
        }
        return eventRepository.findAll(EventSpecifications.fromCriteria(criteria), Sort.by("eventDateTime").ascending())
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional
    public EventResponse update(Long id, UpdateEventRequest request) {
        Event event = findEvent(id);
        String code = normalizeCode(request.eventCode());
        if (eventRepository.existsByEventCodeAndIdNot(code, id)) {
            throw duplicateCode(code);
        }
        event.setEventCode(code);
        event.setName(request.name().trim());
        event.setVenue(request.venue().trim());
        event.setCategory(request.category().trim());
        event.setEventDateTime(request.eventDateTime());
        event.setTicketPrice(request.ticketPrice());
        if (request.seatsAvailable() != null) {
            event.setSeatsAvailable(request.seatsAvailable());
        }
        return save(event, code);
    }

    @Transactional
    public void delete(Long id) {
        Event event = findEvent(id);
        // Deleting would also destroy people's booking history, so it is refused.
        if (bookingRepository.existsByEventId(id)) {
            throw ApiException.conflict("This event already has bookings and cannot be deleted");
        }
        eventRepository.delete(event);
    }

    @Transactional
    public EventResponse addSeats(Long id, int seats) {
        if (seats < 1) {
            throw ApiException.badRequest("Seats to add must be at least 1");
        }
        if (eventRepository.increaseSeats(id, seats) == 0) {
            throw notFound(id);
        }
        return EventResponse.from(findEvent(id));
    }

    private Event findEvent(Long id) {
        return eventRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    /** Saves and flushes now so a database uniqueness violation is reported as a clear 409. */
    private EventResponse save(Event event, String code) {
        try {
            return EventResponse.from(eventRepository.saveAndFlush(event));
        } catch (DataIntegrityViolationException raceCondition) {
            throw duplicateCode(code);
        }
    }

    /** Codes are stored trimmed and upper-case so "rock-1" and "ROCK-1" count as the same code. */
    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static ApiException duplicateCode(String code) {
        return ApiException.conflict("An event with code '" + code + "' already exists");
    }

    private static ApiException notFound(Long id) {
        return ApiException.notFound("Event " + id + " was not found");
    }
}
