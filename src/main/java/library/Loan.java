package library;

import java.time.LocalDate;

/** Domain entity: one copy of one book checked out by one member. */
public final class Loan {
    private final String id;
    private final String memberId;
    private final String isbn;
    private final LocalDate checkedOutOn;
    private final LocalDate dueDate;
    private LocalDate returnedOn;

    public Loan(String id, String memberId, String isbn, LocalDate checkedOutOn, LocalDate dueDate) {
        this.id = id;
        this.memberId = memberId;
        this.isbn = isbn;
        this.checkedOutOn = checkedOutOn;
        this.dueDate = dueDate;
    }

    public String id() { return id; }
    public String memberId() { return memberId; }
    public String isbn() { return isbn; }
    public LocalDate checkedOutOn() { return checkedOutOn; }
    public LocalDate dueDate() { return dueDate; }
    public boolean isOpen() { return returnedOn == null; }

    void close(LocalDate date) { returnedOn = date; }
}
