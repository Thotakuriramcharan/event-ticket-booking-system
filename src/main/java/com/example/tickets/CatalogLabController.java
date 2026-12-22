package com.example.tickets;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import static com.example.tickets.Dtos.*;

@RestController
@RequestMapping("/api")
class CatalogLabController {

    private final CatalogService catalog;

    CatalogLabController(CatalogService catalog) {
        this.catalog = catalog;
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
}