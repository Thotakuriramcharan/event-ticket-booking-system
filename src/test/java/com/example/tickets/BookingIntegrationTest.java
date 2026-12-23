package com.example.tickets;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.stream.Stream;

import jakarta.persistence.EntityManager;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static com.example.tickets.Dtos.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=${TEST_DB_URL}",
    "booking.hold-seconds=60"
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(
    named = "TEST_DB_URL",
    matches = "jdbc:postgresql://localhost:5432/tickettest"
)
class BookingIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CatalogService catalog;

    @Autowired
    BookingService booking;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    PlatformTransactionManager transactionManager;

    @Autowired
    EntityManager entityManager;

    private Long user() {

        return catalog.createCustomer(
            new NewCustomer(
                "Test Customer",
                UUID.randomUUID() + "@example.com"
            )
        ).id();
    }

    private Long event() {

        Long venueId = catalog.createVenue(
            new NewVenue("Test Auditorium", 2, 3)
        ).id();

        return catalog.createEvent(
            new NewEvent(
                venueId,
                "Test Concert",
                Instant.now().plusSeconds(86400),
                new BigDecimal("500.00")
            )
        ).id();
    }

    private Reserve request(Long customerId, String... labels) {

        return new Reserve(
            customerId,
            UUID.randomUUID(),
            List.of(labels)
        );
    }

    private long bookingCount(Long eventId) {

        return jdbc.queryForObject(
            "SELECT COUNT(*) FROM bookings WHERE event_id = ?",
            Long.class,
            eventId
        );
    }

    private long bookingSeatCount(Long eventId) {

        return jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM booking_seats bs
            JOIN bookings b ON b.id = bs.booking_id
            WHERE b.event_id = ?
            """,
            Long.class,
            eventId
        );
    }

    private UUID seatOwner(Long eventId, String label) {

        return jdbc.queryForObject(
            """
            SELECT booking_id
            FROM event_seats
            WHERE event_id = ? AND label = ?
            """,
            UUID.class,
            eventId,
            label
        );
    }

    private String seatStatus(Long eventId, String label) {

        return jdbc.queryForObject(
            """
            SELECT status
            FROM event_seats
            WHERE event_id = ? AND label = ?
            """,
            String.class,
            eventId,
            label
        );
    }

    private void assertAvailable(Long eventId, String label) {

        assertEquals("AVAILABLE", seatStatus(eventId, label));
        assertNull(seatOwner(eventId, label));
    }

    private MvcResult reserveSeat(
            Long eventId,
            Long customerId,
            CountDownLatch ready,
            CountDownLatch start) throws Exception {

        Reserve req = request(customerId, "A1");

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new TimeoutException("Start signal timed out");
        }

        return mockMvc.perform(
                post("/api/events/{eventId}/reservations", eventId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(req))
            )
            .andReturn();
    }

    @Test
    void connectsToTestDatabase() {

        String database = jdbc.queryForObject(
            "SELECT current_database()",
            String.class
        );

        assertEquals("tickettest", database);
    }

    @Test
    void eventsEndpointWorks() throws Exception {

        mockMvc.perform(get("/api/events"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void createsEventWithAvailableSeats() {

        Long customerId = user();
        Long eventId = event();

        assertNotNull(customerId);
        assertNotNull(eventId);

        List<SeatView> seats = booking.availability(eventId);

        assertEquals(6, seats.size());

        assertEquals(
            List.of("A1", "A2", "A3", "B1", "B2", "B3"),
            seats.stream().map(SeatView::label).toList()
        );

        assertTrue(
            seats.stream()
                .allMatch(s -> s.status() == SeatStatus.AVAILABLE)
        );
    }

    @Test
    void onlyOneCustomerCanReserveSameSeat() throws Exception {

        Long eventId = event();

        Long customerA = user();
        Long customerB = user();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService pool = Executors.newFixedThreadPool(2);

        try {
            Future<MvcResult> first = pool.submit(
                () -> reserveSeat(eventId, customerA, ready, start)
            );

            Future<MvcResult> second = pool.submit(
                () -> reserveSeat(eventId, customerB, ready, start)
            );

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            MvcResult resultA = first.get(15, TimeUnit.SECONDS);
            MvcResult resultB = second.get(15, TimeUnit.SECONDS);

            int statusA = resultA.getResponse().getStatus();
            int statusB = resultB.getResponse().getStatus();

            List<Integer> statuses = Stream.of(statusA, statusB)
                .sorted()
                .toList();

            assertEquals(List.of(200, 409), statuses);

            MvcResult winner = statusA == 200 ? resultA : resultB;

            BookingView successful = mapper.readValue(
                winner.getResponse().getContentAsString(),
                BookingView.class
            );

            assertEquals(
                statusA == 200 ? customerA : customerB,
                successful.customerId()
            );

            assertEquals(eventId, successful.eventId());
            assertEquals(BookingStatus.RESERVED, successful.status());
            assertEquals(List.of("A1"), successful.seats());

            assertEquals(1L, bookingCount(eventId));
            assertEquals(1L, bookingSeatCount(eventId));

            assertEquals("RESERVED", seatStatus(eventId, "A1"));
            assertEquals(successful.id(), seatOwner(eventId, "A1"));

        } finally {
            start.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void unavailableSeatPreventsPartialReservation() throws Exception {

        Long eventId = event();

        Long customerA = user();
        Long customerB = user();

        BookingView original = booking.reserve(
            eventId,
            request(customerA, "A2")
        );

        Reserve req = request(customerB, "A1", "A2", "A3");

        mockMvc.perform(
                post("/api/events/{eventId}/reservations", eventId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(req))
            )
            .andExpect(status().isConflict());

        assertAvailable(eventId, "A1");
        assertAvailable(eventId, "A3");

        assertEquals("RESERVED", seatStatus(eventId, "A2"));
        assertEquals(original.id(), seatOwner(eventId, "A2"));

        assertEquals(1L, bookingCount(eventId));
        assertEquals(1L, bookingSeatCount(eventId));
    }

    @Test
    void transactionRollbackRestoresInventory() {

        Long eventId = event();
        Long customerId = user();

        TransactionTemplate transaction =
            new TransactionTemplate(transactionManager);

        IllegalStateException failure = assertThrows(
            IllegalStateException.class,
            () -> transaction.executeWithoutResult(status -> {

                BookingView reserved = booking.reserve(
                    eventId,
                    request(customerId, "A1", "A2")
                );

                entityManager.flush();

                assertEquals(1L, bookingCount(eventId));
                assertEquals(2L, bookingSeatCount(eventId));

                assertEquals("RESERVED", seatStatus(eventId, "A1"));
                assertEquals("RESERVED", seatStatus(eventId, "A2"));

                assertEquals(reserved.id(), seatOwner(eventId, "A1"));
                assertEquals(reserved.id(), seatOwner(eventId, "A2"));

                throw new IllegalStateException("Simulated failure");
            })
        );

        assertEquals("Simulated failure", failure.getMessage());

        assertEquals(0L, bookingCount(eventId));
        assertEquals(0L, bookingSeatCount(eventId));

        assertAvailable(eventId, "A1");
        assertAvailable(eventId, "A2");
    }

    @Test
    void repeatedReservationIsIdempotent() throws Exception {

        Long eventId = event();
        Long customerId = user();

        Reserve req = request(customerId, "A1", "B2");

        BookingView first = booking.reserve(eventId, req);
        BookingView retry = booking.reserve(eventId, req);

        assertEquals(first.id(), retry.id());
        assertEquals(first.customerId(), retry.customerId());
        assertEquals(first.seats(), retry.seats());
        assertEquals(first.total(), retry.total());

        assertEquals(new BigDecimal("1000.00"), first.total());

        assertEquals(1L, bookingCount(eventId));
        assertEquals(2L, bookingSeatCount(eventId));

        Reserve changed = new Reserve(
            customerId,
            req.requestId(),
            List.of("A2", "B3")
        );

        mockMvc.perform(
                post("/api/events/{eventId}/reservations", eventId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(changed))
            )
            .andExpect(status().isConflict());

        assertAvailable(eventId, "A2");
        assertAvailable(eventId, "B3");

        assertEquals(1L, bookingCount(eventId));
    }

    @Test
    void confirmationAndCancellationReleaseSeats() {

        Long eventId = event();

        Long customerA = user();
        Long customerB = user();

        BookingView reserved = booking.reserve(
            eventId,
            request(customerA, "A1", "A2")
        );

        BookingView confirmed = booking.confirm(
            eventId,
            reserved.id(),
            new Confirm(customerA, true)
        );

        assertEquals(BookingStatus.CONFIRMED, confirmed.status());

        assertEquals("BOOKED", seatStatus(eventId, "A1"));
        assertEquals("BOOKED", seatStatus(eventId, "A2"));

        BookingView retry = booking.confirm(
            eventId,
            reserved.id(),
            new Confirm(customerA, true)
        );

        assertEquals(confirmed.id(), retry.id());
        assertEquals(BookingStatus.CONFIRMED, retry.status());

        assertThrows(
            ApiException.class,
            () -> booking.cancel(
                eventId,
                reserved.id(),
                new Cancel(customerB)
            )
        );

        assertEquals("BOOKED", seatStatus(eventId, "A1"));

        BookingView cancelled = booking.cancel(
            eventId,
            reserved.id(),
            new Cancel(customerA)
        );

        assertEquals(BookingStatus.CANCELLED, cancelled.status());

        assertAvailable(eventId, "A1");
        assertAvailable(eventId, "A2");

        BookingView retryCancel = booking.cancel(
            eventId,
            reserved.id(),
            new Cancel(customerA)
        );

        assertEquals(BookingStatus.CANCELLED, retryCancel.status());

        BookingView rebooked = booking.reserve(
            eventId,
            request(customerB, "A1", "A2")
        );

        assertNotEquals(reserved.id(), rebooked.id());

        assertEquals(rebooked.id(), seatOwner(eventId, "A1"));
        assertEquals(rebooked.id(), seatOwner(eventId, "A2"));
    }

    @Test
    void failedPaymentReleasesSeats() {

        Long eventId = event();

        Long customerA = user();
        Long customerB = user();

        BookingView reserved = booking.reserve(
            eventId,
            request(customerA, "B1", "B2")
        );

        BookingView failed = booking.confirm(
            eventId,
            reserved.id(),
            new Confirm(customerA, false)
        );

        assertEquals(BookingStatus.PAYMENT_FAILED, failed.status());

        assertAvailable(eventId, "B1");
        assertAvailable(eventId, "B2");

        BookingView rebooked = booking.reserve(
            eventId,
            request(customerB, "B1", "B2")
        );

        BookingView oldRetry = booking.confirm(
            eventId,
            reserved.id(),
            new Confirm(customerA, true)
        );

        assertEquals(BookingStatus.PAYMENT_FAILED, oldRetry.status());

        assertEquals("RESERVED", seatStatus(eventId, "B1"));
        assertEquals("RESERVED", seatStatus(eventId, "B2"));

        assertEquals(rebooked.id(), seatOwner(eventId, "B1"));
        assertEquals(rebooked.id(), seatOwner(eventId, "B2"));
    }

    @Test
    void expiredReservationReleasesSeats() {

        Long eventId = event();

        Long customerA = user();
        Long customerB = user();

        BookingView reserved = booking.reserve(
            eventId,
            request(customerA, "A1", "A2")
        );

        assertEquals(BookingStatus.RESERVED, reserved.status());

        int updated = jdbc.update(
            """
            UPDATE bookings
            SET created_at = CURRENT_TIMESTAMP - INTERVAL '2 minutes',
                expires_at = CURRENT_TIMESTAMP - INTERVAL '1 minute'
            WHERE id = ?
            """,
            reserved.id()
        );

        assertEquals(1, updated);

        booking.reap(eventId);

        String status = jdbc.queryForObject(
            "SELECT status FROM bookings WHERE id = ?",
            String.class,
            reserved.id()
        );

        assertEquals("EXPIRED", status);

        assertAvailable(eventId, "A1");
        assertAvailable(eventId, "A2");

        BookingView rebooked = booking.reserve(
            eventId,
            request(customerB, "A1", "A2")
        );

        assertEquals(BookingStatus.RESERVED, rebooked.status());

        assertEquals(rebooked.id(), seatOwner(eventId, "A1"));
        assertEquals(rebooked.id(), seatOwner(eventId, "A2"));
    }

    @Test
    void invalidReservationsAreRejected() throws Exception {

        Long eventId = event();
        Long customerId = user();

        List<Reserve> invalidRequests = List.of(
            request(customerId),
            request(customerId, "A1", "A1"),
            request(customerId, "A01"),
            request(customerId, "a1"),
            request(customerId, " "),
            request(customerId, "Z99"),
            request(
                customerId,
                "A1", "A2", "A3",
                "A4", "A5", "A6",
                "A7", "A8", "A9"
            )
        );

        for (Reserve req : invalidRequests) {

            mockMvc.perform(
                    post("/api/events/{eventId}/reservations", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isBadRequest());
        }

        mockMvc.perform(
                post("/api/events/{eventId}/reservations", eventId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"customerId\":")
            )
            .andExpect(status().isBadRequest());

        Reserve missingCustomer = request(Long.MAX_VALUE, "A1");

        mockMvc.perform(
                post("/api/events/{eventId}/reservations", eventId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(missingCustomer))
            )
            .andExpect(status().isNotFound());

        assertEquals(0L, bookingCount(eventId));
        assertEquals(0L, bookingSeatCount(eventId));

        assertTrue(
            booking.availability(eventId)
                .stream()
                .allMatch(s -> s.status() == SeatStatus.AVAILABLE)
        );
    }
}