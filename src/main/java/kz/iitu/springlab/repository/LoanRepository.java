package kz.iitu.springlab.repository;

import kz.iitu.springlab.entity.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, Long> {
}
