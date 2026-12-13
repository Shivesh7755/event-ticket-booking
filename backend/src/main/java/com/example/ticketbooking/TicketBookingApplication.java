package com.example.ticketbooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the Event Ticket Booking backend.
 *
 * <p>{@code @ConfigurationPropertiesScan} lets us bind groups of settings from application.yml
 * (for example {@code app.jwt.*}) into small typed Java records.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class TicketBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketBookingApplication.class, args);
    }
}
