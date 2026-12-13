package com.example.ticketbooking.event;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/events/{id}/add-seats, e.g. { "seats": 50 }. */
public record AddSeatsRequest(@NotNull @Min(1) Integer seats) {
}
