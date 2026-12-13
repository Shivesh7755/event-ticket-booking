package com.example.ticketbooking.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/**
 * Builds the database query for event search out of small, reusable filters ("specifications").
 * Each filter is only added when the caller supplied a value, so we never concatenate SQL by hand.
 */
public final class EventSpecifications {

    /** Escape character for LIKE. "!" has no special meaning in SQL string literals (unlike backslash in MySQL). */
    private static final char LIKE_ESCAPE = '!';

    private EventSpecifications() {
    }

    public static Specification<Event> fromCriteria(EventSearchCriteria criteria) {
        Specification<Event> spec = (root, query, builder) -> builder.conjunction(); // "no filter" = match all
        if (StringUtils.hasText(criteria.name())) {
            spec = spec.and(containsIgnoreCase("name", criteria.name()));
        }
        if (StringUtils.hasText(criteria.venue())) {
            spec = spec.and(containsIgnoreCase("venue", criteria.venue()));
        }
        if (StringUtils.hasText(criteria.category())) {
            spec = spec.and(categoryEquals(criteria.category()));
        }
        if (criteria.from() != null) {
            spec = spec.and(startsOnOrAfter(criteria.from()));
        }
        if (criteria.to() != null) {
            spec = spec.and(startsOnOrBefore(criteria.to()));
        }
        if (criteria.minPrice() != null) {
            spec = spec.and(priceAtLeast(criteria.minPrice()));
        }
        if (criteria.maxPrice() != null) {
            spec = spec.and(priceAtMost(criteria.maxPrice()));
        }
        return spec;
    }

    private static Specification<Event> containsIgnoreCase(String field, String text) {
        String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, builder) -> builder.like(builder.lower(root.<String>get(field)), pattern, LIKE_ESCAPE);
    }

    private static Specification<Event> categoryEquals(String category) {
        String wanted = category.trim().toLowerCase(Locale.ROOT);
        return (root, query, builder) -> builder.equal(builder.lower(root.<String>get("category")), wanted);
    }

    private static Specification<Event> startsOnOrAfter(Instant from) {
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.<Instant>get("eventDateTime"), from);
    }

    private static Specification<Event> startsOnOrBefore(Instant to) {
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.<Instant>get("eventDateTime"), to);
    }

    private static Specification<Event> priceAtLeast(BigDecimal min) {
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.<BigDecimal>get("ticketPrice"), min);
    }

    private static Specification<Event> priceAtMost(BigDecimal max) {
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.<BigDecimal>get("ticketPrice"), max);
    }

    /** Makes "%" and "_" typed by the user match literally instead of acting as SQL wildcards. */
    private static String escapeLike(String text) {
        String escape = String.valueOf(LIKE_ESCAPE);
        return text.replace(escape, escape + escape).replace("%", escape + "%").replace("_", escape + "_");
    }
}
