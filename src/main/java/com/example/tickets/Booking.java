package com.example.tickets;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    UUID id;

    @Column(name = "event_id", nullable = false)
    Long eventId;

    @Column(name = "customer_id", nullable = false)
    Long customerId;

    @Column(name = "request_id", nullable = false)
    UUID requestId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    BookingStatus status;

    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    Instant expiresAt;

    @Column(nullable = false, precision = 14, scale = 2)
    BigDecimal total;

    @ElementCollection
    @CollectionTable(
        name = "booking_seats",
        joinColumns = @JoinColumn(name = "booking_id")
    )
    @Column(name = "seat_label", nullable = false, length = 12)
    Set<String> labels = new HashSet<>();

    protected Booking() {}

    Booking(Long eventId, Long customerId, UUID requestId,
            Collection<String> labels, Instant now,
            Instant expiry, BigDecimal total) {

        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.customerId = customerId;
        this.requestId = requestId;
        this.labels.addAll(labels);
        this.createdAt = now;
        this.expiresAt = expiry;
        this.total = total;
        this.status = BookingStatus.RESERVED;
    }
}
