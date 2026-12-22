# Transaction Design

## Reservation atomicity

A reservation must create the booking, persist its seat
labels and update seat ownership within a single transaction.

If any requested seat is unavailable, the entire
reservation must fail without retaining partial allocations.

## Transaction boundaries

Each booking operation uses a separate transaction.

- Reservation creates a temporary seat hold.
- Confirmation finalizes the booking.
- Cancellation releases the associated seats.
- Expiry releases outdated reservations.

Database transactions must remain short. The payment
waiting period is represented by persisted reservation
state and an expiry timestamp.

## Isolation and concurrency

The planned concurrency strategy uses PostgreSQL
READ COMMITTED isolation with pessimistic event-level
locking.

A read-then-write sequence without concurrency protection
can allow multiple requests to observe the same available
seat.

Event-level locking provides a straightforward consistency
model at the cost of serializing competing booking
operations for the same event.

## Persistence and rollback

Hibernate dirty checking tracks modifications to managed
entities.

Flushing synchronizes pending changes with PostgreSQL.
Those changes remain reversible until commit.

Unchecked exceptions should propagate through the
transactional service boundary to trigger rollback.

## Verification

PostgreSQL experiments confirmed that:

- Rollback restores the previous seat state.
- Committed changes become visible to subsequent transactions.
- Uncommitted changes remain hidden from other sessions.
- Conditional updates reject an already reserved seat.
- Repeatable Read preserves a consistent snapshot.