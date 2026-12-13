package com.example.ticketbooking.event;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    boolean existsByEventCode(String eventCode);

    boolean existsByEventCodeAndIdNot(String eventCode, Long id);

    List<Event> findByEventDateTimeAfterOrderByEventDateTimeAsc(Instant now);

    /**
     * Adds seats in ONE database statement ("seats = seats + n"), so two admins adding seats at the
     * same moment cannot overwrite each other. Returns how many rows changed (0 = no such event).
     */
    @Modifying
    @Query("update Event e set e.seatsAvailable = e.seatsAvailable + :seats where e.id = :id")
    int increaseSeats(@Param("id") Long id, @Param("seats") int seats);

    /**
     * Takes seats in ONE guarded statement: it only changes the row when enough seats are left.
     * Returns 1 when the seats were reserved and 0 when someone else got there first.
     */
    @Modifying
    @Query("update Event e set e.seatsAvailable = e.seatsAvailable - :tickets "
            + "where e.id = :id and e.seatsAvailable >= :tickets")
    int reserveSeats(@Param("id") Long id, @Param("tickets") int tickets);
}
