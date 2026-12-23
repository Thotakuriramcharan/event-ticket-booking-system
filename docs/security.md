# Security and Validation

## Input validation

The application validates incoming requests using
Jakarta Bean Validation.

Validation covers:

- Customer names and email addresses
- Venue dimensions
- Event dates and ticket prices
- Seat label formats and selection limits
- Required identifiers and payment results

Business rules independently verify resource existence,
seat availability and booking ownership.

## Error handling

Centralized exception handling provides consistent
HTTP responses for expected failures.

| Status | Meaning |
|---|---|
| 400 | Invalid request |
| 404 | Resource unavailable or ownership mismatch |
| 409 | Resource or data conflict |
| 503 | Temporary locking failure |

## Credential management

Database passwords are supplied through the DB_PASSWORD
environment variable. Local environment files and generated
build artifacts are excluded from version control.

## Network configuration

The application binds to 127.0.0.1 by default for local
development.

## Current limitations

- Authentication is not implemented.
- Customer IDs are supplied by clients.
- Ownership checks do not establish authenticated identity.
- Payment outcomes are simulated.
- Role-based access control is not implemented.

The application is intended for local demonstration.
Public deployment requires additional security controls.