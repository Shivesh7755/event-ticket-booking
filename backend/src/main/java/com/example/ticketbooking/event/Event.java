package com.example.ticketbooking.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.DynamicUpdate;

/**
 * Something people can buy tickets for.
 *
 * <p>{@code @DynamicUpdate} makes Hibernate update only the columns that really changed. That way
 * editing an event's name can never overwrite a seat count that a booking changed a moment earlier.
 */
@Entity
@Table(name = "events")
@DynamicUpdate
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_code", nullable = false, unique = true, length = 50)
    private String eventCode;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 200)
    private String venue;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(name = "event_date_time", nullable = false)
    private Instant eventDateTime;

    @Column(name = "ticket_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPrice;

    @Column(name = "seats_available", nullable = false)
    private int seatsAvailable;

    /** Required by JPA. */
    protected Event() {
    }

    public Event(String eventCode, String name, String venue, String category,
                 Instant eventDateTime, BigDecimal ticketPrice, int seatsAvailable) {
        this.eventCode = eventCode;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.eventDateTime = eventDateTime;
        this.ticketPrice = ticketPrice;
        this.seatsAvailable = seatsAvailable;
    }

    /**
     * True once the event's start time has been reached. This single rule is used for booking,
     * cancelling and the "cancellable" flag, so it lives here instead of being copied around.
     */
    public boolean hasStarted(Instant now) {
        return !eventDateTime.isAfter(now);
    }

    public Long getId() {
        return id;
    }

    public String getEventCode() {
        return eventCode;
    }

    public void setEventCode(String eventCode) {
        this.eventCode = eventCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Instant getEventDateTime() {
        return eventDateTime;
    }

    public void setEventDateTime(Instant eventDateTime) {
        this.eventDateTime = eventDateTime;
    }

    public BigDecimal getTicketPrice() {
        return ticketPrice;
    }

    public void setTicketPrice(BigDecimal ticketPrice) {
        this.ticketPrice = ticketPrice;
    }

    public int getSeatsAvailable() {
        return seatsAvailable;
    }

    public void setSeatsAvailable(int seatsAvailable) {
        this.seatsAvailable = seatsAvailable;
    }
}
