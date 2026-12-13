package com.example.ticketbooking.event;

import java.math.BigDecimal;
import java.time.Instant;

/** Optional filters for GET /api/events/search. A null (or blank) filter is simply not applied. */
public record EventSearchCriteria(
        String name,
        String venue,
        String category,
        Instant from,
        Instant to,
        BigDecimal minPrice,
        BigDecimal maxPrice) {
}
