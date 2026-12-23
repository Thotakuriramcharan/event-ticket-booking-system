# Performance Analysis

## Database indexing

PostgreSQL execution plans were inspected using
EXPLAIN (ANALYZE, BUFFERS).

| Query | Execution time |
|---|---:|
| Seat availability | 0.342 ms |
| Customer booking history | 0.143 ms |
| Reservation expiry | 0.092 ms |

Measurements were collected on a small local dataset.
Production performance may differ.

## Booking history optimization

Hibernate SQL logging revealed an N+1 query problem
when retrieving booking history.

For a customer with six bookings, Hibernate executed
eight SQL queries.

An EntityGraph was introduced to fetch booking labels
alongside booking records.

| Metric | Before | After |
|---|---:|---:|
| Customer verification | 1 | 1 |
| Booking retrieval | 1 | 1 |
| Additional seat queries | 6 | 0 |
| Total SQL queries | 8 | 2 |

The optimization reduced SQL query count by 75%
for the measured request.

## Verification

All 35 automated tests passed after optimization,
including 11 PostgreSQL integration tests.

## Limitations

- Booking history is currently unpaginated.
- Event-level locking limits concurrent operations
  involving the same event.
- Large-scale load testing has not been performed.