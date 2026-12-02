package kz.iitu.springlab.repository;

import kz.iitu.springlab.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Modifying
    @Query("update Reservation r set r.status = :expired where r.status = :active and r.expiresAt < :now")
    int expire(@Param("now") LocalDateTime now,
               @Param("active") Reservation.Status active,
               @Param("expired") Reservation.Status expired);

    default int expireBefore(LocalDateTime now) {
        return expire(now, Reservation.Status.ACTIVE, Reservation.Status.EXPIRED);
    }
}
