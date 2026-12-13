package com.example.ticketbooking.event;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for an event. Entities never leave the service layer. */
public record EventResponse(
        Long id,
        String eventCode,
        String name,
        String venue,
        String category,
        Instant eventDateTime,
        BigDecimal ticketPrice,
        int seatsAvailable) {

    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getEventCode(),
                event.getName(),
                event.getVenue(),
                event.getCategory(),
                event.getEventDateTime(),
                event.getTicketPrice(),
                event.getSeatsAvailable());
    }
}
