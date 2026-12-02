package kz.iitu.springlab.web;

import kz.iitu.springlab.service.LoanService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loans;

    public LoanController(LoanService loans) {
        this.loans = loans;
    }

    /** Receipt PDF rendered by @Async: answers in milliseconds. */
    @PostMapping
    public Map<String, Object> create(@RequestParam long bookId, @RequestParam String member) {
        long id = loans.createLoan(bookId, member, false);
        return Map.of("loanId", id, "receipt", "rendering asynchronously",
                "thread", Thread.currentThread().getName());
    }

    /** The same call, but via self-invocation: @Async is bypassed, ~2 s. */
    @PostMapping("/self-invocation")
    public Map<String, Object> createBroken(@RequestParam long bookId, @RequestParam String member) {
        long id = loans.createLoan(bookId, member, true);
        return Map.of("loanId", id, "receipt", "rendered synchronously (self-invocation)",
                "thread", Thread.currentThread().getName());
    }
}
