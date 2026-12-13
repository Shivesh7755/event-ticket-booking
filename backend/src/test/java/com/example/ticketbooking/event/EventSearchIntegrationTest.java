package com.example.ticketbooking.event;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ticketbooking.support.AbstractIntegrationTest;
import com.example.ticketbooking.user.Role;
import com.example.ticketbooking.user.User;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class EventSearchIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EventRepository eventRepository;

    private User user;
    private final Instant base = Instant.parse("2030-06-10T12:00:00Z");

    @BeforeEach
    void seed() {
        user = createUser("user@example.com", Role.USER);
        save("JAZZ", "Jazz Night", "Blue Note Club", "concert", base, "30.00", 50);
        save("TECH", "Tech Summit", "Expo Hall", "conference", base.plus(10, ChronoUnit.DAYS), "120.00", 500);
        save("FINAL", "Cup Final", "National Stadium", "sports", base.plus(20, ChronoUnit.DAYS), "80.00", 1000);
        save("PAST", "Old Concert", "Blue Note Club", "concert", base.minus(4000, ChronoUnit.DAYS), "15.00", 10);
    }

    private void save(String code, String name, String venue, String category, Instant when, String price, int seats) {
        eventRepository.save(new Event(code, name, venue, category, when, new BigDecimal(price), seats));
    }

    private ResultActions search(String query) throws Exception {
        return mockMvc.perform(get("/api/events/search" + query).header("Authorization", bearer(user)));
    }

    @Test
    void withoutFiltersReturnsEveryEventSortedByDate() throws Exception {
        search("").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].eventCode").value(contains("PAST", "JAZZ", "TECH", "FINAL")));
    }

    @Test
    void searchesByNameIgnoringCase() throws Exception {
        search("?name=tech").andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].eventCode").value("TECH"));
        search("?name=NIGHT").andExpect(jsonPath("$[0].eventCode").value("JAZZ"));
    }

    @Test
    void searchesByVenue() throws Exception {
        search("?venue=blue note").andExpect(jsonPath("$[*].eventCode").value(contains("PAST", "JAZZ")));
    }

    @Test
    void searchesByCategoryIgnoringCase() throws Exception {
        search("?category=SPORTS").andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].eventCode").value("FINAL"));
    }

    @Test
    void searchesByPriceRangeInclusive() throws Exception {
        search("?minPrice=30&maxPrice=80").andExpect(jsonPath("$[*].eventCode").value(contains("JAZZ", "FINAL")));
        search("?minPrice=100").andExpect(jsonPath("$[*].eventCode").value(contains("TECH")));
        search("?maxPrice=15").andExpect(jsonPath("$[*].eventCode").value(contains("PAST")));
    }

    @Test
    void searchesByDateRangeInclusive() throws Exception {
        String from = base.toString();
        String to = base.plus(10, ChronoUnit.DAYS).toString();

        search("?from=" + from + "&to=" + to).andExpect(jsonPath("$[*].eventCode").value(contains("JAZZ", "TECH")));
    }

    @Test
    void combinesSeveralFilters() throws Exception {
        search("?venue=blue&category=concert&minPrice=20")
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].eventCode").value("JAZZ"));
    }

    @Test
    void percentSignIsTreatedAsPlainText() throws Exception {
        search("?name=%25").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void ignoresBlankFilters() throws Exception {
        search("?name=&venue=&category=").andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void rejectsMinPriceAboveMaxPrice() throws Exception {
        search("?minPrice=50&maxPrice=10").andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvertedDateRange() throws Exception {
        search("?from=" + base.plus(5, ChronoUnit.DAYS) + "&to=" + base).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidDate() throws Exception {
        search("?from=yesterday").andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidPrice() throws Exception {
        search("?minPrice=cheap").andExpect(status().isBadRequest());
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(get("/api/events/search")).andExpect(status().isUnauthorized());
    }
}
