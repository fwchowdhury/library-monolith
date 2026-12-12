package library;

/** Domain entity: a title with a count of copies currently on the shelf. */
public final class Book {
    private final String isbn;
    private final String title;
    private final String author;
    private int availableCopies;

    public Book(String isbn, String title, String author, int copies) {
        if (isbn == null || isbn.isBlank()) throw new IllegalArgumentException("isbn is required");
        if (copies < 0) throw new IllegalArgumentException("copies must be 0 or more");
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.availableCopies = copies;
    }

    public String isbn() { return isbn; }
    public String title() { return title; }
    public String author() { return author; }
    public int availableCopies() { return availableCopies; }
    public boolean isAvailable() { return availableCopies > 0; }

    void checkOutCopy() {
        if (availableCopies == 0) throw new IllegalStateException("no copies available; place a hold instead");
        availableCopies--;
    }

    void returnCopy() { availableCopies++; }
}
