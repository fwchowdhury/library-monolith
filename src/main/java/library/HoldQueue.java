package library;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** First-in, first-out waiting list per ISBN. */
public final class HoldQueue {
    private final Map<String, Deque<Hold>> queues = new HashMap<>();

    public synchronized void place(Hold hold) {
        queues.computeIfAbsent(hold.isbn(), k -> new ArrayDeque<>()).addLast(hold);
    }

    public synchronized Optional<Hold> next(String isbn) {
        Deque<Hold> q = queues.get(isbn);
        if (q == null || q.isEmpty()) return Optional.empty();
        return Optional.of(q.pollFirst());
    }

    public synchronized int size(String isbn) {
        Deque<Hold> q = queues.get(isbn);
        return q == null ? 0 : q.size();
    }
}
