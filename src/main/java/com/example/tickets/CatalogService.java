package com.example.tickets;

import java.time.Clock;
import java.util.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;

import static com.example.tickets.Dtos.*;

@Service
public class CatalogService {

    private final CustomerRepo customers;
    private final VenueRepo venues;
    private final EventRepo events;
    private final SeatRepo seats;
    private final Clock clock;

    CatalogService(CustomerRepo customers,
                   VenueRepo venues,
                   EventRepo events,
                   SeatRepo seats,
                   Clock clock) {

        this.customers = customers;
        this.venues = venues;
        this.events = events;
        this.seats = seats;
        this.clock = clock;
    }

    @Transactional
    public CustomerView createCustomer(NewCustomer req) {

        Customer c = customers.save(
            new Customer(
                req.name().trim(),
                req.email().trim().toLowerCase(Locale.ROOT)
            )
        );

        return new CustomerView(c.id, c.name, c.email);
    }

    @Transactional
    public VenueView createVenue(NewVenue req) {

        Venue v = venues.save(
            new Venue(
                req.name().trim(),
                req.rows(),
                req.seatsPerRow()
            )
        );

        return new VenueView(
            v.id,
            v.name,
            v.rowCount,
            v.seatsPerRow
        );
    }

    @Transactional
    public EventView createEvent(NewEvent req) {

        Venue v = venues.findById(req.venueId())
            .orElseThrow(() ->
                ApiException.missing("Venue not found")
            );

        if (!req.startsAt().isAfter(clock.instant())) {
            throw ApiException.bad(
                "Event must start in the future"
            );
        }

        Event e = events.save(
            new Event(
                v.id,
                req.title().trim(),
                req.startsAt(),
                req.price()
            )
        );

        List<EventSeat> inventory = new ArrayList<>();

        for (int r = 0; r < v.rowCount; r++) {
            for (int n = 1; n <= v.seatsPerRow; n++) {

                String label = "" + (char) ('A' + r) + n;

                inventory.add(new EventSeat(e.id, label));
            }
        }

        seats.saveAll(inventory);

        return view(e);
    }

    @Transactional(readOnly = true)
    public Page<EventView> search(String q, int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw ApiException.bad("Invalid page or size");
        }

        return events.findByTitleContainingIgnoreCase(
            q,
            PageRequest.of(page, size, Sort.by("id"))
        ).map(CatalogService::view);
    }

    private static EventView view(Event e) {
        return new EventView(
            e.id,
            e.venueId,
            e.title,
            e.startsAt,
            e.price
        );
    }
}
