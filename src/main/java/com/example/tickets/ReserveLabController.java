package com.example.tickets;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import static com.example.tickets.Dtos.*;

@RestController
class ReserveLabController {

    private final BookingService booking;

    ReserveLabController(BookingService booking) {
        this.booking = booking;
    }

    @PostMapping("/api/events/{eventId}/reservations")
    public BookingView reserve(
            @PathVariable Long eventId,
            @Valid @RequestBody Reserve req) {

        return booking.reserve(eventId, req);
    }
}
