package library;

import java.time.LocalDate;
import java.util.UUID;

/** Factory pattern: the one place that knows how a loan is built and how long it lasts. */
public final class LoanFactory {
    public static final int LOAN_DAYS = 14;

    public Loan create(String memberId, String isbn, LocalDate checkedOutOn) {
        return new Loan(UUID.randomUUID().toString(), memberId, isbn,
                checkedOutOn, checkedOutOn.plusDays(LOAN_DAYS));
    }
}
