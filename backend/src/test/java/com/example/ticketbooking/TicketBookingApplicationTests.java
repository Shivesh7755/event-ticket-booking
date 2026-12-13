package com.example.ticketbooking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Smoke test: the whole application (including the MySQL connection) starts. */
@SpringBootTest
@ActiveProfiles("test")
class TicketBookingApplicationTests {

    @Test
    void contextLoads() {
    }
}
