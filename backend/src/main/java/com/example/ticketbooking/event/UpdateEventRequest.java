package com.example.ticketbooking.event;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Body of PUT /api/events/{id}. Same as create, except seatsAvailable is optional:
 * when it is left out the current seat count is kept (use add-seats to add seats).
 */
public record UpdateEventRequest(
        @NotBlank @Size(max = 50) String eventCode,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 200) String venue,
        @NotBlank @Size(max = 50) String category,
        @NotNull Instant eventDateTime,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal ticketPrice,
        @Min(0) Integer seatsAvailable) {
}
