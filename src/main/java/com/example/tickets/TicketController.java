package com.example.tickets;

import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;

import static com.example.tickets.Dtos.*;

@RestController
@RequestMapping("/api")
public class TicketController {

    private final CatalogService catalog;
    private final BookingService booking;

    TicketController(
            CatalogService catalog,
            BookingService booking) {

        this.catalog = catalog;
        this.booking = booking;
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerView customer(
            @Valid @RequestBody NewCustomer req) {

        return catalog.createCustomer(req);
    }

    @PostMapping("/venues")
    @ResponseStatus(HttpStatus.CREATED)
    public VenueView venue(
            @Valid @RequestBody NewVenue req) {

        return catalog.createVenue(req);
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.CREATED)
    public EventView event(
            @Valid @RequestBody NewEvent req) {

        return catalog.createEvent(req);
    }

    @GetMapping("/events")
    public Page<EventView> events(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return catalog.search(q, page, size);
    }

    @GetMapping("/events/{eventId}/seats")
    public List<SeatView> seats(
            @PathVariable Long eventId) {

        return booking.availability(eventId);
    }

    @PostMapping("/events/{eventId}/reservations")
    public BookingView reserve(
            @PathVariable Long eventId,
            @Valid @RequestBody Reserve req) {

        return booking.reserve(eventId, req);
    }

    @PostMapping("/events/{eventId}/bookings/{id}/confirm")
    public BookingView confirm(
            @PathVariable Long eventId,
            @PathVariable UUID id,
            @Valid @RequestBody Confirm req) {

        return booking.confirm(eventId, id, req);
    }

    @PostMapping("/events/{eventId}/bookings/{id}/cancel")
    public BookingView cancel(
            @PathVariable Long eventId,
            @PathVariable UUID id,
            @Valid @RequestBody Cancel req) {

        return booking.cancel(eventId, id, req);
    }

    @GetMapping("/customers/{customerId}/bookings")
    public List<BookingView> history(
            @PathVariable Long customerId) {

        return booking.history(customerId);
    }
}