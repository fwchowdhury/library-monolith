package library;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

/**
 * Facade pattern: one entry point for every library use case.
 * Controllers and tests call this class only.
 */
public final class LibraryFacade {
    private final Repository<Book, String> books;
    private final Repository<Member, String> members;
    private final Repository<Loan, String> loans;
    private final HoldQueue holds;
    private final ReturnProcess returns;
    private final LoanFactory loanFactory = new LoanFactory();
    private final Supplier<LocalDate> today;

    public LibraryFacade(Repository<Book, String> books, Repository<Member, String> members,
                         Repository<Loan, String> loans, HoldQueue holds,
                         ReturnProcess returns, Supplier<LocalDate> today) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.holds = holds;
        this.returns = returns;
        this.today = today;
    }

    /** UC5: add a book with its copies. */
    public void addBook(String isbn, String title, String author, int copies) {
        books.save(new Book(isbn, title, author, copies));
    }

    /** UC1: case-insensitive match on title or author. */
    public List<Book> search(String term) {
        String t = term.toLowerCase();
        return books.findAll().stream()
                .filter(b -> b.title().toLowerCase().contains(t) || b.author().toLowerCase().contains(t))
                .toList();
    }

    public void registerMember(String id, String name) {
        members.save(new Member(id, name));
    }

    /** UC2: check out one copy and create a loan due in 14 days. */
    public Loan checkout(String memberId, String isbn) {
        requireMember(memberId);
        Book book = requireBook(isbn);
        book.checkOutCopy();
        Loan loan = loanFactory.create(memberId, isbn, today.get());
        loans.save(loan);
        books.save(book);
        return loan;
    }

    /** UC3: join the waiting list for a book with no copies left. Returns queue position. */
    public int placeHold(String memberId, String isbn) {
        requireMember(memberId);
        Book book = requireBook(isbn);
        if (book.isAvailable()) throw new IllegalStateException("book is available; check it out instead");
        holds.place(new Hold(memberId, isbn));
        return holds.size(isbn);
    }

    /** UC4 and UC6: close the loan, restock, notify the next hold, and charge any late fee. */
    public long returnLoan(String loanId) {
        Loan loan = loans.findById(loanId)
                .orElseThrow(() -> new NoSuchElementException("no loan " + loanId));
        Book book = requireBook(loan.isbn());
        long fee = returns.process(loan, book, today.get());
        Member member = requireMember(loan.memberId());
        member.addFee(fee);
        loans.save(loan);
        books.save(book);
        members.save(member);
        return fee;
    }

    private Member requireMember(String id) {
        return members.findById(id).orElseThrow(() -> new NoSuchElementException("no member " + id));
    }

    private Book requireBook(String isbn) {
        return books.findById(isbn).orElseThrow(() -> new NoSuchElementException("no book " + isbn));
    }
}
