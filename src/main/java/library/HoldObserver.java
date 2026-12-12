package library;

/** Observer pattern: anything that wants to hear when a held book comes back. */
public interface HoldObserver {
    void bookAvailable(String isbn, String memberId);
}
