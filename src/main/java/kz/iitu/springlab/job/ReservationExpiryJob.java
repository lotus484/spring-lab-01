package kz.iitu.springlab.job;

import kz.iitu.springlab.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/** Variant 6: reservation expiry, fixedDelay 60 s (it touches the database, so not fixedRate). */
@Component
public class ReservationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);

    private final ReservationRepository reservations;

    public ReservationExpiryJob(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    @Scheduled(fixedDelay = 60, initialDelay = 10, timeUnit = TimeUnit.SECONDS)
    @Transactional
    public void expireReservations() {
        int n = reservations.expireBefore(LocalDateTime.now());
        log.info("{} reservations expired (thread {})", n, Thread.currentThread().getName());
    }
}
