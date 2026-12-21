package com.example.tickets;

import jakarta.persistence.*;

@Entity
@Table(name = "venues")
public class Venue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 120)
    String name;

    @Column(name = "row_count", nullable = false)
    int rowCount;

    @Column(name = "seats_per_row", nullable = false)
    int seatsPerRow;

    protected Venue() {}

    Venue(String name, int rows, int seats) {
        this.name = name;
        this.rowCount = rows;
        this.seatsPerRow = seats;
    }
}