package com.example.tickets;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import static com.example.tickets.Dtos.*;

@RestController
class AvailabilityLabController {

    private final EventRepo events;
    private final SeatRepo seats;

    AvailabilityLabController(EventRepo events, SeatRepo seats) {
        this.events = events;
        this.seats = seats;
    }

    @GetMapping("/api/events/{eventId}/seats")
    public List<SeatView> availability(
            @PathVariable Long eventId) {

        if (!events.existsById(eventId)) {
            throw ApiException.missing("Event not found");
        }

        return seats.findByEventIdOrderByLabel(eventId)
                .stream()
                .map(s -> new SeatView(s.label, s.status))
                .toList();
    }
}