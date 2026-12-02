package kz.iitu.springlab.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bookId;

    @Column(nullable = false)
    private String memberName;

    @Column(nullable = false)
    private LocalDate dueDate;

    private boolean returned;

    protected Loan() {
    }

    public Loan(Long bookId, String memberName, LocalDate dueDate) {
        this.bookId = bookId;
        this.memberName = memberName;
        this.dueDate = dueDate;
    }

    public Long getId() { return id; }
    public Long getBookId() { return bookId; }
    public String getMemberName() { return memberName; }
    public LocalDate getDueDate() { return dueDate; }
    public boolean isReturned() { return returned; }
    public void setReturned(boolean returned) { this.returned = returned; }
}
