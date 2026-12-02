package kz.iitu.springlab.config;

import kz.iitu.springlab.entity.Book;
import kz.iitu.springlab.entity.Reservation;
import kz.iitu.springlab.repository.BookRepository;
import kz.iitu.springlab.repository.ReservationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeUsers(
            JdbcTemplate jdbc,
            PasswordEncoder encoder) {

        return args -> {
            jdbc.update(
                    "MERGE INTO users (username, password, enabled) " +
                            "KEY(username) VALUES (?, ?, ?)",
                    "user", encoder.encode("user123"), true
            );

            jdbc.update(
                    "MERGE INTO users (username, password, enabled) " +
                            "KEY(username) VALUES (?, ?, ?)",
                    "admin", encoder.encode("admin123"), true
            );

            jdbc.update(
                    "MERGE INTO authorities (username, authority) " +
                            "KEY(username, authority) VALUES (?, ?)",
                    "user", "ROLE_USER"
            );

            jdbc.update(
                    "MERGE INTO authorities (username, authority) " +
                            "KEY(username, authority) VALUES (?, ?)",
                    "admin", "ROLE_USER"
            );

            jdbc.update(
                    "MERGE INTO authorities (username, authority) " +
                            "KEY(username, authority) VALUES (?, ?)",
                    "admin", "ROLE_ADMIN"
            );
        };
    }

    @Bean
    CommandLineRunner seedCatalogue(BookRepository books, ReservationRepository reservations) {
        return args -> {
            if (books.count() == 0) {
                books.save(new Book("Clean Code", "Robert C. Martin"));
                books.save(new Book("Effective Java", "Joshua Bloch"));
                books.save(new Book("Spring in Action", "Craig Walls"));
                books.save(new Book("Java Concurrency in Practice", "Brian Goetz"));
                books.save(new Book("Designing Data-Intensive Applications", "Martin Kleppmann"));
            }
            if (reservations.count() == 0) {
                reservations.save(new Reservation(1L, "user", LocalDateTime.now().minusHours(1)));
                reservations.save(new Reservation(2L, "user", LocalDateTime.now().minusMinutes(5)));
                reservations.save(new Reservation(3L, "admin", LocalDateTime.now().plusDays(2)));
            }
        };
    }
}
