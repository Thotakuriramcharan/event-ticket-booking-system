package com.example.tickets;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "event_seats")
public class EventSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "event_id", nullable = false)
    Long eventId;

    @Column(nullable = false, length = 12)
    String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    SeatStatus status;

    @Column(name = "booking_id")
    UUID bookingId;

    protected EventSeat() {}

    EventSeat(Long eventId, String label) {
        this.eventId = eventId;
        this.label = label;
        this.status = SeatStatus.AVAILABLE;
    }

    void reserve(UUID id) {
        if (status != SeatStatus.AVAILABLE)
            throw new IllegalStateException("Seat not available");

        bookingId = id;
        status = SeatStatus.RESERVED;
    }

    void confirm(UUID id) {
        if (status != SeatStatus.RESERVED || !id.equals(bookingId))
            throw new IllegalStateException("Reservation mismatch");

        status = SeatStatus.BOOKED;
    }

    void release(UUID id) {
        if (!id.equals(bookingId))
            throw new IllegalStateException("Booking mismatch");

        bookingId = null;
        status = SeatStatus.AVAILABLE;
    }
}