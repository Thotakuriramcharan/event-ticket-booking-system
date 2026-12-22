package com.example.tickets;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

final class BookingRules {

    private BookingRules() {}

    static List<String> normalize(List<String> labels) {

        if (labels == null || labels.isEmpty() || labels.size() > 8) {
            throw ApiException.bad("Choose one to eight seats");
        }

        TreeSet<String> distinct = new TreeSet<>(labels);

        if (distinct.size() != labels.size()) {
            throw ApiException.bad("Duplicate seat labels");
        }

        return List.copyOf(distinct);
    }

    static BigDecimal total(BigDecimal price, int count) {
        return price.multiply(BigDecimal.valueOf(count));
    }

    static Instant expiry(Instant now, Instant start, long seconds) {

        Instant end = now.plusSeconds(seconds);

        return end.isBefore(start) ? end : start;
    }
}
