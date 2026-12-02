package kz.iitu.springlab.service;

import kz.iitu.springlab.repository.LoanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Variant 6: the loan receipt PDF is rendered off the request thread. */
@Service
public class LoanReceiptService {

    private static final Logger log = LoggerFactory.getLogger(LoanReceiptService.class);

    private final LoanRepository loans;
    private final Path outDir = Path.of("target", "receipts");

    public LoanReceiptService(LoanRepository loans) {
        this.loans = loans;
    }

    /** Takes the identifier, not the Loan: this runs outside the caller's transaction. */
    @Async
    public CompletableFuture<Path> renderReceipt(long loanId) {
        log.info("rendering receipt PDF for loan {} on {}", loanId, Thread.currentThread().getName());
        sleep(Duration.ofSeconds(2)); // stands in for a slow PDF renderer
        var loan = loans.findById(loanId).orElseThrow();
        try {
            Files.createDirectories(outDir);
            Path file = outDir.resolve("loan-" + loanId + ".pdf");
            Files.write(file, minimalPdf("Loan #" + loanId + " book " + loan.getBookId()
                    + " for " + loan.getMemberName() + ", due " + loan.getDueDate()));
            log.info("receipt for loan {} written to {} on {}", loanId, file, Thread.currentThread().getName());
            return CompletableFuture.completedFuture(file);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * Deliberately broken: self-invocation. "this.renderReceipt" does not go through
     * the Spring proxy, so @Async is ignored and the caller waits the full 2 seconds.
     */
    public void renderReceiptViaSelfInvocation(long loanId) {
        log.info("self-invocation caller on {}", Thread.currentThread().getName());
        this.renderReceipt(loanId);
    }

    private static byte[] minimalPdf(String text) {
        String safe = text.replace("(", "[").replace(")", "]");
        String content = "BT /F1 14 Tf 72 720 Td (" + safe + ") Tj ET";
        String pdf = "%PDF-1.4\n"
                + "1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n"
                + "2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n"
                + "3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 612 792]/Contents 4 0 R"
                + "/Resources<</Font<</F1 5 0 R>>>>>>endobj\n"
                + "4 0 obj<</Length " + content.length() + ">>stream\n" + content + "\nendstream endobj\n"
                + "5 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj\n"
                + "trailer<</Root 1 0 R>>\n%%EOF\n";
        return pdf.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static void sleep(Duration d) {
        try {
            Thread.sleep(d);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
