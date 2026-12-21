package com.example.tickets;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Locale;

@RestController
@RequestMapping("/api")
public class CustomerLabController {

    public record Input(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email
    ) {}

    public record Output(
        Long id,
        String name,
        String email
    ) {}

    private final CustomerRepo repo;

    CustomerLabController(CustomerRepo repo) {
        this.repo = repo;
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public Output create(@Valid @RequestBody Input in) {

        Customer c = repo.save(
            new Customer(
                in.name().trim(),
                in.email().trim().toLowerCase(Locale.ROOT)
            )
        );

        return new Output(c.id, c.name, c.email);
    }
}