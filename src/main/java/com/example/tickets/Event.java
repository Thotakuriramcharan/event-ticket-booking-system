package com.example.tickets;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "venue_id", nullable = false)
    Long venueId;

    @Column(nullable = false, length = 120)
    String title;

    @Column(name = "starts_at", nullable = false)
    Instant startsAt;

    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal price;

    protected Event() {}

    Event(Long venueId, String title, Instant startsAt, BigDecimal price) {
        this.venueId = venueId;
        this.title = title;
        this.startsAt = startsAt;
        this.price = price;
    }
}