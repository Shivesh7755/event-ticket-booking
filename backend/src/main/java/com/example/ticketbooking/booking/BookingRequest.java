package com.example.ticketbooking.booking;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/events/{id}/book, e.g. { "tickets": 2 }. */
public record BookingRequest(@NotNull @Min(1) Integer tickets) {
}
