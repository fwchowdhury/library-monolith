package library;

import java.io.IOException;
import java.time.LocalDate;

/** Composition root: builds the object graph once and starts the server. */
public final class Main {
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        HoldQueue holds = new HoldQueue();
        HoldNotifier notifier = new HoldNotifier();
        LibraryFacade facade = new LibraryFacade(
                new InMemoryRepository<Book, String>(Book::isbn),
                new InMemoryRepository<Member, String>(Member::id),
                new InMemoryRepository<Loan, String>(Loan::id),
                holds,
                new StandardReturnProcess(holds, notifier),
                LocalDate::now);
        LibraryServer server = new LibraryServer(facade, port);
        server.start();
        System.out.println("Library running on http://127.0.0.1:" + server.port());
    }
}
