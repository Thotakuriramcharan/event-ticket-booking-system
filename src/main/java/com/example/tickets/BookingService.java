package com.example.tickets;

import java.time.*;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.tickets.Dtos.*;

@Service
public class BookingService {

    private final EventRepo events;
    private final CustomerRepo customers;
    private final SeatRepo seats;
    private final BookingRepo bookings;
    private final Clock clock;
    private final long holdSeconds;

    BookingService(
            EventRepo events,
            CustomerRepo customers,
            SeatRepo seats,
            BookingRepo bookings,
            Clock clock,
            @Value("${booking.hold-seconds}") long holdSeconds) {

        if (holdSeconds < 1) {
            throw new IllegalArgumentException("Hold time");
        }

        this.events = events;
        this.customers = customers;
        this.seats = seats;
        this.bookings = bookings;
        this.clock = clock;
        this.holdSeconds = holdSeconds;
    }

    private Event lock(Long id) {

        return events.lockById(id)
                .orElseThrow(() ->
                        ApiException.missing("Event not found"));
    }

    private void release(Booking b, BookingStatus status) {

        seats.findByBookingId(b.id)
                .forEach(s -> s.release(b.id));

        b.status = status;
    }

    private void expire(Long eventId, Instant now) {

        bookings.findByEventIdAndStatusAndExpiresAtLessThanEqual(
                eventId, BookingStatus.RESERVED, now)
                .forEach(b -> release(b, BookingStatus.EXPIRED));
    }

    @Transactional
    public void reap(Long eventId) {

        lock(eventId);

        expire(eventId, clock.instant());
    }

    @Transactional
    public List<SeatView> availability(Long eventId) {

        lock(eventId);

        expire(eventId, clock.instant());

        return seats.findByEventIdOrderByLabel(eventId)
                .stream()
                .map(s -> new SeatView(s.label, s.status))
                .toList();
    }

    @Transactional
    public BookingView reserve(Long eventId, Reserve req) {

        Event e = lock(eventId);

        Instant now = clock.instant();

        expire(eventId, now);

        List<String> labels =
                BookingRules.normalize(req.seats());

        var previous =
                bookings.findByEventIdAndCustomerIdAndRequestId(
                        eventId,
                        req.customerId(),
                        req.requestId()
                );

        if (previous.isPresent()) {

            Booking b = previous.get();

            if (!b.labels.equals(new HashSet<>(labels))) {
                throw ApiException.conflict(
                        "Request ID already used"
                );
            }

            return view(b);
        }

        if (!e.startsAt.isAfter(now)) {
            throw ApiException.conflict(
                    "Event has started"
            );
        }

        if (!customers.existsById(req.customerId())) {
            throw ApiException.missing(
                    "Customer not found"
            );
        }

        List<EventSeat> chosen =
                seats.findByEventIdAndLabelIn(eventId, labels);

        if (chosen.size() != labels.size()) {
            throw ApiException.bad(
                    "Unknown seat label"
            );
        }

        if (chosen.stream().anyMatch(
                s -> s.status != SeatStatus.AVAILABLE)) {

            throw ApiException.conflict(
                    "One or more seats unavailable"
            );
        }

        Booking b = new Booking(
                eventId,
                req.customerId(),
                req.requestId(),
                labels,
                now,
                BookingRules.expiry(
                        now, e.startsAt, holdSeconds
                ),
                BookingRules.total(
                        e.price, labels.size()
                )
        );

        b = bookings.saveAndFlush(b);

        UUID bookingId = b.id;

        chosen.forEach(s -> s.reserve(bookingId));

        return view(b);
    }

    private Booking owned(
            Long eventId,
            UUID id,
            Long customerId) {

        return bookings.findByIdAndEventIdAndCustomerId(
                id, eventId, customerId
        ).orElseThrow(() ->
                ApiException.missing("Booking not found"));
    }

    @Transactional
    public BookingView confirm(
            Long eventId,
            UUID id,
            Confirm req) {

        lock(eventId);

        expire(eventId, clock.instant());

        Booking b = owned(eventId, id, req.customerId());

        if (b.status != BookingStatus.RESERVED) {
            return view(b);
        }

        if (Boolean.TRUE.equals(req.paymentSuccessful())) {

            seats.findByBookingId(id)
                    .forEach(s -> s.confirm(id));

            b.status = BookingStatus.CONFIRMED;

        } else {
            release(b, BookingStatus.PAYMENT_FAILED);
        }

        return view(b);
    }

    @Transactional
    public BookingView cancel(
            Long eventId,
            UUID id,
            Cancel req) {

        Event e = lock(eventId);

        Instant now = clock.instant();

        expire(eventId, now);

        Booking b = owned(eventId, id, req.customerId());

        if (b.status == BookingStatus.RESERVED ||
                b.status == BookingStatus.CONFIRMED) {

            if (!e.startsAt.isAfter(now)) {
                throw ApiException.conflict(
                        "Event has started"
                );
            }

            release(b, BookingStatus.CANCELLED);
        }

        return view(b);
    }

    @Transactional(readOnly = true)
    public List<BookingView> history(Long customerId) {

        if (!customers.existsById(customerId)) {
            throw ApiException.missing(
                    "Customer not found"
            );
        }

        return bookings.findByCustomerIdOrderByCreatedAtDesc(
                customerId
        ).stream()
         .map(BookingService::view)
         .toList();
    }

    private static BookingView view(Booking b) {

        return new BookingView(
                b.id,
                b.eventId,
                b.customerId,
                b.status,
                b.expiresAt,
                b.createdAt,
                b.total,
                b.labels.stream().sorted().toList()
        );
    }
}