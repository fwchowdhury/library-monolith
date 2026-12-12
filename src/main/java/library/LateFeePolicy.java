package library;

/** Strategy pattern: each fee rule is one implementation of this interface. */
public interface LateFeePolicy {
    long cents(long daysLate);
}
