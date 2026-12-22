package com.example.tickets;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookingRulesTest {

    @Test
    void validSelectionAccepted() {
        List<String> result =
                BookingRules.normalize(List.of("A1", "A2"));

        assertEquals(List.of("A1", "A2"), result);
    }

    @Test
    void seatsAreSorted() {
        List<String> result =
                BookingRules.normalize(List.of("B2", "A1", "B1"));

        assertEquals(List.of("A1", "B1", "B2"), result);
    }

    @Test
    void duplicateSeatsRejected() {
        assertThrows(ApiException.class,
                () -> BookingRules.normalize(
                        List.of("A1", "B2", "A1")));
    }

    @Test
    void emptySelectionRejected() {
        assertThrows(ApiException.class,
                () -> BookingRules.normalize(List.of()));
    }

    @Test
    void nullSelectionRejected() {
        assertThrows(ApiException.class,
                () -> BookingRules.normalize(null));
    }

    @Test
    void moreThanEightSeatsRejected() {
        assertThrows(ApiException.class,
                () -> BookingRules.normalize(
                        List.of("A1", "A2", "A3",
                                "A4", "A5", "A6",
                                "A7", "A8", "A9")));
    }

    @Test
    void exactlyEightSeatsAccepted() {
        List<String> result = BookingRules.normalize(
                List.of("A1", "A2", "A3", "A4",
                        "A5", "A6", "A7", "A8"));

        assertEquals(8, result.size());
    }

    @Test
    void normalizedListIsImmutable() {
        List<String> result =
                BookingRules.normalize(List.of("A1", "B2"));

        assertThrows(UnsupportedOperationException.class,
                () -> result.add("C1"));
    }

    @Test
    void totalPriceCalculatedCorrectly() {
        BigDecimal price = new BigDecimal("250.00");

        BigDecimal result = BookingRules.total(price, 3);

        assertEquals(new BigDecimal("750.00"), result);
    }

    @Test
    void decimalPrecisionPreserved() {
        BigDecimal price = new BigDecimal("0.10");

        BigDecimal result = BookingRules.total(price, 3);

        assertEquals(new BigDecimal("0.30"), result);
    }

    @Test
    void fullHoldDurationAllowed() {
        Instant now = Instant.parse("2030-01-01T10:00:00Z");
        Instant start = Instant.parse("2030-01-01T11:00:00Z");

        Instant result = BookingRules.expiry(now, start, 300);

        assertEquals(
                Instant.parse("2030-01-01T10:05:00Z"),
                result);
    }

    @Test
    void expiryCappedAtEventStart() {
        Instant now = Instant.parse("2030-01-01T10:58:00Z");
        Instant start = Instant.parse("2030-01-01T11:00:00Z");

        Instant result = BookingRules.expiry(now, start, 300);

        assertEquals(start, result);
    }

    @Test
    void expiryExactlyAtEventStart() {
        Instant now = Instant.parse("2030-01-01T10:55:00Z");
        Instant start = Instant.parse("2030-01-01T11:00:00Z");

        Instant result = BookingRules.expiry(now, start, 300);

        assertEquals(start, result);
    }
}
