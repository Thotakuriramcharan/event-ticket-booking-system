# Event Ticket Booking System

I built this Spring Boot API to explore what happens when two people try to book the same seat at the same time. The integration test sends two requests for A1 and checks that one succeeds, the other gets HTTP 409, and PostgreSQL records just one booking.

Customers can hold up to eight seats for five minutes. If any seat is taken, the whole request fails. Retrying the same request with the same ID returns the original booking.

## Run locally

You'll need Java 21, Maven, PostgreSQL and PowerShell 7. On a fresh PostgreSQL installation, open `psql -U postgres -h localhost` and run the following once.

```sql
CREATE ROLE ticketapp LOGIN;
\password ticketapp
CREATE DATABASE ticketdb OWNER ticketapp;
CREATE DATABASE tickettest OWNER ticketapp;
\q
```

From the repository root, enter the password you set for `ticketapp` and run the tests before starting the server.

```powershell
$env:DB_PASSWORD = Read-Host "Database password" -MaskInput
$env:TEST_DB_URL = "jdbc:postgresql://localhost:5432/tickettest"
mvn clean verify
java -jar target/event-ticket-booking-1.0.0.jar
```

The full suite has 24 unit tests and 11 integration tests. Check for zero skipped tests. The integration tests use `tickettest` and skip if the URL above is missing or different.

## Try a booking

Run `.\demo.ps1` in a second PowerShell terminal from the repository root. It creates a concert, reserves A1 and B2, retries the request, then checks confirmation, cancellation and a failed payment. Each run leaves its demo data in `ticketdb`.

Use `.\demo.ps1 -IncludeExpiry` to watch a reservation expire. This takes about five minutes with the default settings.

The API runs at `http://localhost:8080/api`. The [demo script](demo.ps1) shows all nine endpoints in use. Payments are simulated and there's no login, so keep the server local.

## Design choices

I used a PostgreSQL row lock on the event to keep seat changes in one transaction. The trade-off is that requests for different seats at the same event can still make each other wait.

While testing booking history, I found that Hibernate fetched seat labels separately for each booking. Fetching them together with `@EntityGraph` cut the [query count](docs/performance.md) from eight to two for a customer with six bookings.
