package com.example.tickets;

import org.springframework.data.jpa.repository.JpaRepository;

interface VenueRepo extends JpaRepository<Venue, Long> {
}