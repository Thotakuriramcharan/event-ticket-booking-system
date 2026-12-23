package com.example.tickets;

import org.junit.jupiter.api.Test;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EventSeatTest {

    @Test
    void newSeatIsAvailable() {
        EventSeat seat = new EventSeat(1L, "A1");

        assertEquals(SeatStatus.AVAILABLE, seat.status);
        assertNull(seat.bookingId);
    }

    @Test
    void availableSeatCanBeReserved() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID bookingId = UUID.randomUUID();

        seat.reserve(bookingId);

        assertEquals(SeatStatus.RESERVED, seat.status);
        assertEquals(bookingId, seat.bookingId);
    }

    @Test
    void reservedSeatCannotBeReservedAgain() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID owner = UUID.randomUUID();

        seat.reserve(owner);

        assertThrows(
            IllegalStateException.class,
            () -> seat.reserve(UUID.randomUUID())
        );

        assertEquals(owner, seat.bookingId);
        assertEquals(SeatStatus.RESERVED, seat.status);
    }

    @Test
    void ownerCanConfirmReservation() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID owner = UUID.randomUUID();

        seat.reserve(owner);
        seat.confirm(owner);

        assertEquals(SeatStatus.BOOKED, seat.status);
        assertEquals(owner, seat.bookingId);
    }

    @Test
    void anotherBookingCannotConfirmSeat() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        seat.reserve(owner);

        assertThrows(
            IllegalStateException.class,
            () -> seat.confirm(other)
        );

        assertEquals(SeatStatus.RESERVED, seat.status);
        assertEquals(owner, seat.bookingId);
    }

    @Test
    void anotherBookingCannotReleaseSeat() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        seat.reserve(owner);

        assertThrows(
            IllegalStateException.class,
            () -> seat.release(other)
        );

        assertEquals(SeatStatus.RESERVED, seat.status);
        assertEquals(owner, seat.bookingId);
    }

    @Test
    void ownerCanReleaseSeat() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID owner = UUID.randomUUID();

        seat.reserve(owner);
        seat.release(owner);

        assertEquals(SeatStatus.AVAILABLE, seat.status);
        assertNull(seat.bookingId);
    }

    @Test
    void bookedSeatCannotBeReservedAgain() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID owner = UUID.randomUUID();

        seat.reserve(owner);
        seat.confirm(owner);

        assertThrows(
            IllegalStateException.class,
            () -> seat.reserve(UUID.randomUUID())
        );

        assertEquals(SeatStatus.BOOKED, seat.status);
        assertEquals(owner, seat.bookingId);
    }

    @Test
    void releasedSeatCanBeReservedAgain() {
        EventSeat seat = new EventSeat(1L, "A1");
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        seat.reserve(first);
        seat.release(first);
        seat.reserve(second);

        assertEquals(SeatStatus.RESERVED, seat.status);
        assertEquals(second, seat.bookingId);
    }
    @Test
void previousBookingCannotConfirmReallocatedSeat() {
    EventSeat seat = new EventSeat(1L, "A1");

    UUID oldBooking = UUID.randomUUID();
    UUID newBooking = UUID.randomUUID();

    seat.reserve(oldBooking);
    seat.release(oldBooking);
    seat.reserve(newBooking);

    assertThrows(IllegalStateException.class,
            () -> seat.confirm(oldBooking));

    assertEquals(SeatStatus.RESERVED, seat.status);
    assertEquals(newBooking, seat.bookingId);
}
@Test
void previousBookingCannotReleaseReallocatedSeat() {
    EventSeat seat = new EventSeat(1L, "A1");

    UUID oldBooking = UUID.randomUUID();
    UUID newBooking = UUID.randomUUID();

    seat.reserve(oldBooking);
    seat.release(oldBooking);
    seat.reserve(newBooking);

    assertThrows(IllegalStateException.class,
            () -> seat.release(oldBooking));

    assertEquals(SeatStatus.RESERVED, seat.status);
    assertEquals(newBooking, seat.bookingId);
}
}
