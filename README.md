# Event Ticket Booking System

A RESTful backend for managing events, seat availability,
reservations and ticket bookings, built with Java,
Spring Boot and PostgreSQL.

## Tech Stack

- Java 21
- Spring Boot
- Spring Data JPA
- Hibernate
- PostgreSQL
- Maven
- JUnit 5

## Features

Planned functionality:

- Customer and venue management
- Event creation and search
- Event-specific seat availability
- Temporary seat reservations with automatic expiry
- Concurrent booking protection
- Booking confirmation and cancellation
- Idempotent reservation requests
- Booking history

## Architecture

The application follows a layered architecture:

- Controller — HTTP request and response handling
- Service — Business logic and transaction management
- Repository — Database access through Spring Data JPA
- PostgreSQL — Persistent storage and data integrity

## Database Design

The relational schema consists of six tables:

- customers
- venues
- events
- bookings
- booking_seats
- event_seats

## Project Status

Under active development. The Maven project configuration
and PostgreSQL schema are established. Business modules
are being implemented incrementally.