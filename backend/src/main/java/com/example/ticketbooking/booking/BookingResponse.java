package com.example.ticketbooking.booking;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * What the API returns for a booking, including a few event details so the UI needs no extra call.
 * {@code cancellable} tells the UI whether to show the "Cancel" button.
 */
public record BookingResponse(
        Long id,
        Long eventId,
        String eventCode,
        String eventName,
        String venue,
        Instant eventDateTime,
        int tickets,
        BigDecimal totalPrice,
        Instant bookedAt,
        BookingStatus status,
        boolean cancellable) {

    public static BookingResponse from(Booking booking, Instant now) {
        var event = booking.getEvent();
        boolean cancellable = booking.getStatus() == BookingStatus.CONFIRMED
                && event.getEventDateTime().isAfter(now);
        return new BookingResponse(
                booking.getId(),
                event.getId(),
                event.getEventCode(),
                event.getName(),
                event.getVenue(),
                event.getEventDateTime(),
                booking.getTickets(),
                booking.getTotalPrice(),
                booking.getBookedAt(),
                booking.getStatus(),
                cancellable);
    }
}
