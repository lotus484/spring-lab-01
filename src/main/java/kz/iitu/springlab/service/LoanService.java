package kz.iitu.springlab.service;

import kz.iitu.springlab.entity.Loan;
import kz.iitu.springlab.repository.LoanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class LoanService {

    private static final Logger log = LoggerFactory.getLogger(LoanService.class);

    private final LoanRepository loans;
    private final LoanReceiptService receipts;

    public LoanService(LoanRepository loans, LoanReceiptService receipts) {
        this.loans = loans;
        this.receipts = receipts;
    }

    public long createLoan(long bookId, String member, boolean selfInvocation) {
        long id = save(bookId, member);
        log.info("loan {} created on {}", id, Thread.currentThread().getName());
        if (selfInvocation) {
            receipts.renderReceiptViaSelfInvocation(id); // broken on purpose
        } else {
            receipts.renderReceipt(id);                  // through the proxy -> async- thread
        }
        return id;
    }

    private long save(long bookId, String member) {
        return loans.saveAndFlush(new Loan(bookId, member, LocalDate.now().plusDays(14))).getId();
    }
}
