package com.example.tickets;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpiryJob {

    private static final Logger log =
            LoggerFactory.getLogger(ExpiryJob.class);

    private final BookingRepo bookings;
    private final BookingService service;
    private final Clock clock;

    ExpiryJob(BookingRepo bookings,
              BookingService service,
              Clock clock) {

        this.bookings = bookings;
        this.service = service;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 10000)
    public void sweep() {

        for (Long eventId : bookings.expiredEventIds(
                BookingStatus.RESERVED, clock.instant())) {

            try {
                service.reap(eventId);
            } catch (RuntimeException ex) {
                log.warn(
                    "Expiry sweep failed for event {}",
                    eventId,
                    ex
                );
            }
        }
    }
}