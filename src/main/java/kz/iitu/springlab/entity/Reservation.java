package kz.iitu.springlab.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
public class Reservation {

    public enum Status { ACTIVE, EXPIRED, FULFILLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bookId;

    @Column(nullable = false)
    private String memberName;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    protected Reservation() {
    }

    public Reservation(Long bookId, String memberName, LocalDateTime expiresAt) {
        this.bookId = bookId;
        this.memberName = memberName;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public Long getBookId() { return bookId; }
    public String getMemberName() { return memberName; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
