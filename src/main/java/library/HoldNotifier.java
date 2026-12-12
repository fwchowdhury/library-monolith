package library;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Observer implementation that records notices. A real version would send email. */
public final class HoldNotifier implements HoldObserver {
    private final List<String> sent = new CopyOnWriteArrayList<>();

    @Override
    public void bookAvailable(String isbn, String memberId) {
        sent.add(memberId + " notified: " + isbn + " is back");
    }

    public List<String> sent() { return List.copyOf(sent); }
}
