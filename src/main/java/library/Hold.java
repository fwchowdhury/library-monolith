package library;

/** A member waiting for a book that has no copies left. */
public record Hold(String memberId, String isbn) {}
