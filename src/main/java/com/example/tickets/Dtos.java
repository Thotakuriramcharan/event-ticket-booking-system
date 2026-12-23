package com.example.tickets;

import jakarta.validation.constraints.*;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public final class Dtos {

    private Dtos() {}

    public record NewCustomer(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email
    ) {}

    public record CustomerView(
        Long id,
        String name,
        String email
    ) {}

    public record NewVenue(
        @NotBlank @Size(max = 120) String name,
        @Min(1) @Max(26) int rows,
        @Min(1) @Max(50) int seatsPerRow
    ) {}

    public record VenueView(
        Long id,
        String name,
        int rows,
        int seatsPerRow
    ) {}

    public record NewEvent(
        @NotNull @Positive Long venueId,
        @NotBlank @Size(max = 120) String title,
        @NotNull @Future Instant startsAt,
        @NotNull @DecimalMin("0.01")
        @Digits(integer = 10, fraction = 2) BigDecimal price
    ) {}

    public record EventView(
        Long id,
        Long venueId,
        String title,
        Instant startsAt,
        BigDecimal price
    ) {}

    public record SeatView(
        String label,
        SeatStatus status
    ) {}

    public record Reserve(
        @NotNull @Positive Long customerId,
        @NotNull UUID requestId,
        @NotEmpty(message = "Select at least one seat")
        @Size(max = 8, message = "Maximum 8 seats allowed")
        List<@NotBlank @Pattern(regexp = "[A-Z][1-9][0-9]?") String> seats
    ) {}

    public record Confirm(
        @NotNull @Positive Long customerId,
        @NotNull Boolean paymentSuccessful
    ) {}

    public record Cancel(
        @NotNull @Positive Long customerId
    ) {}

    public record BookingView(
        UUID id,
        Long eventId,
        Long customerId,
        BookingStatus status,
        Instant expiresAt,
        Instant createdAt,
        BigDecimal total,
        List<String> seats
    ) {}

    public record ErrorView(String message) {}
}
