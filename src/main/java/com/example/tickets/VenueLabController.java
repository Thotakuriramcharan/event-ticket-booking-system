package com.example.tickets;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class VenueLabController {

    record Input(
        @NotBlank @Size(max = 120) String name,
        @Min(1) @Max(26) int rows,
        @Min(1) @Max(50) int seatsPerRow
    ) {}

    record Output(
        Long id,
        String name,
        int rows,
        int seatsPerRow
    ) {}

    private final VenueRepo repo;

    VenueLabController(VenueRepo repo) {
        this.repo = repo;
    }

    @PostMapping("/venues")
    @ResponseStatus(HttpStatus.CREATED)
    public Output create(@Valid @RequestBody Input req) {

        Venue v = repo.save(
            new Venue(
                req.name().trim(),
                req.rows(),
                req.seatsPerRow()
            )
        );

        return new Output(
            v.id,
            v.name,
            v.rowCount,
            v.seatsPerRow
        );
    }
}