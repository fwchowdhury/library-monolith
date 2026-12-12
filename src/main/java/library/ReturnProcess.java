package library;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Template Method pattern: the return steps are fixed here (order matters),
 * and subclasses only decide which fee policy applies.
 */
public abstract class ReturnProcess {
    private final HoldQueue holds;
    private final HoldObserver observer;

    protected ReturnProcess(HoldQueue holds, HoldObserver observer) {
        this.holds = holds;
        this.observer = observer;
    }

    /** Hook: subclasses choose the fee rule. */
    protected abstract LateFeePolicy feePolicy();

    /** Template method. Final, so the step order cannot be changed by a subclass. */
    public final long process(Loan loan, Book book, LocalDate returnDate) {
        if (!loan.isOpen()) throw new IllegalStateException("loan " + loan.id() + " is already returned");
        long daysLate = Math.max(0, ChronoUnit.DAYS.between(loan.dueDate(), returnDate));
        loan.close(returnDate);
        long fee = feePolicy().cents(daysLate);
        book.returnCopy();
        holds.next(book.isbn()).ifPresent(h -> observer.bookAvailable(book.isbn(), h.memberId()));
        return fee;
    }
}
