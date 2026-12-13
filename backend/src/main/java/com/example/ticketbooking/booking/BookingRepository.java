package com.example.ticketbooking.booking;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByEventId(Long eventId);

    /** A user's bookings, newest first. "join fetch" loads each event in the same query. */
    @Query("select b from Booking b join fetch b.event "
            + "where b.user.id = :userId order by b.bookedAt desc, b.id desc")
    List<Booking> findAllByUserIdWithEvent(@Param("userId") Long userId);

    /**
     * Loads one booking and locks its row until the transaction ends. If the same booking is cancelled
     * twice at the same moment, the second request waits and then sees "already cancelled".
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);
}
