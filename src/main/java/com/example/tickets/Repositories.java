package com.example.tickets;

import java.time.Instant;
import java.util.*;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;

interface CustomerRepo extends JpaRepository<Customer, Long> {
}

interface VenueRepo extends JpaRepository<Venue, Long> {
}

interface EventRepo extends JpaRepository<Event, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Optional<Event> lockById(@Param("id") Long id);

    Page<Event> findByTitleContainingIgnoreCase(
        String title,
        Pageable p
    );
}

interface SeatRepo extends JpaRepository<EventSeat, Long> {

    List<EventSeat> findByEventIdOrderByLabel(
        Long eventId
    );

    List<EventSeat> findByEventIdAndLabelIn(
        Long eventId,
        Collection<String> labels
    );

    List<EventSeat> findByBookingId(
        UUID bookingId
    );
}

interface BookingRepo extends JpaRepository<Booking, UUID> {

    Optional<Booking> findByEventIdAndCustomerIdAndRequestId(
        Long eventId,
        Long customerId,
        UUID requestId
    );

    Optional<Booking> findByIdAndEventIdAndCustomerId(
        UUID id,
        Long eventId,
        Long customerId
    );

    List<Booking> findByEventIdAndStatusAndExpiresAtLessThanEqual(
        Long eventId,
        BookingStatus status,
        Instant now
    );
    @EntityGraph(attributePaths = "labels")
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(
            Long customerId
    );
    
    @Query("select distinct b.eventId from Booking b " +
           "where b.status = :status and b.expiresAt <= :now")
    List<Long> expiredEventIds(
        @Param("status") BookingStatus status,
        @Param("now") Instant now
    );
}