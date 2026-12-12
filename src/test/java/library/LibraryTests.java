package library;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Unit tests (sections 1 to 3) and acceptance tests over HTTP (section 4).
 * Runs with no dependencies: java -cp out library.LibraryTests
 */
public final class LibraryTests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        // Unit tests: pricing strategy, factory, domain rules
        run("per-day fee is zero when on time", () -> eq(0L, new PerDayFee(25, 2000).cents(0), "fee"));
        run("per-day fee charges 25 cents a day", () -> eq(75L, new PerDayFee(25, 2000).cents(3), "fee"));
        run("per-day fee stops at the cap", () -> eq(2000L, new PerDayFee(25, 2000).cents(100), "fee"));
        run("loan is due 14 days after checkout", () -> {
            LocalDate d = LocalDate.of(2026, 12, 1);
            eq(d.plusDays(14), new LoanFactory().create("m1", "111", d).dueDate(), "due date");
        });
        run("book with no copies refuses checkout", () -> {
            Book b = new Book("111", "Dune", "Frank Herbert", 0);
            expectThrows(IllegalStateException.class, b::checkOutCopy);
        });
        run("hold queue is first in, first out", () -> {
            HoldQueue q = new HoldQueue();
            q.place(new Hold("a", "111"));
            q.place(new Hold("b", "111"));
            eq("a", q.next("111").orElseThrow().memberId(), "first hold");
        });

        // Unit tests: facade use cases with the real return template and observer
        run("checkout reduces available copies", () -> {
            Setup s = new Setup();
            s.facade.addBook("111", "Dune", "Frank Herbert", 2);
            s.facade.registerMember("m1", "Ana");
            s.facade.checkout("m1", "111");
            eq(1, s.facade.search("dune").get(0).availableCopies(), "copies left");
        });
        run("on-time return charges no fee", () -> {
            Setup s = new Setup();
            s.facade.addBook("111", "Dune", "Frank Herbert", 1);
            s.facade.registerMember("m1", "Ana");
            String loanId = s.facade.checkout("m1", "111").id();
            s.today.set(LocalDate.of(2026, 12, 10));
            eq(0L, s.facade.returnLoan(loanId), "fee");
        });
        run("late return charges 25 cents per late day", () -> {
            Setup s = new Setup();
            s.facade.addBook("111", "Dune", "Frank Herbert", 1);
            s.facade.registerMember("m1", "Ana");
            String loanId = s.facade.checkout("m1", "111").id();   // due Dec 15
            s.today.set(LocalDate.of(2026, 12, 20));                // 5 days late
            eq(125L, s.facade.returnLoan(loanId), "fee");
        });
        run("return notifies the next member on the hold list", () -> {
            Setup s = new Setup();
            s.facade.addBook("111", "Dune", "Frank Herbert", 1);
            s.facade.registerMember("m1", "Ana");
            s.facade.registerMember("m2", "Ben");
            String loanId = s.facade.checkout("m1", "111").id();
            eq(1, s.facade.placeHold("m2", "111"), "queue position");
            s.facade.returnLoan(loanId);
            check(s.notifier.sent().contains("m2 notified: 111 is back"), "notice sent to m2");
        });
        run("hold is refused while a copy is on the shelf", () -> {
            Setup s = new Setup();
            s.facade.addBook("111", "Dune", "Frank Herbert", 1);
            s.facade.registerMember("m1", "Ana");
            expectThrows(IllegalStateException.class, () -> s.facade.placeHold("m1", "111"));
        });
        run("returning the same loan twice is refused", () -> {
            Setup s = new Setup();
            s.facade.addBook("111", "Dune", "Frank Herbert", 1);
            s.facade.registerMember("m1", "Ana");
            String loanId = s.facade.checkout("m1", "111").id();
            s.facade.returnLoan(loanId);
            expectThrows(IllegalStateException.class, () -> s.facade.returnLoan(loanId));
        });

        // Acceptance tests: full request path through HTTP, server, facade, and domain
        run("acceptance: checkout, hold, return, and fee over HTTP", LibraryTests::acceptanceFlow);
        run("acceptance: unknown route returns 404", LibraryTests::acceptanceUnknownRoute);

        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void acceptanceFlow() throws Exception {
        Setup s = new Setup();
        try (LibraryServer server = new LibraryServer(s.facade, 0)) {
            server.start();
            String base = "http://127.0.0.1:" + server.port();
            HttpClient http = HttpClient.newHttpClient();

            eq(201, post(http, base + "/books", "isbn", "111", "title", "Dune", "author", "Frank Herbert", "copies", "1").statusCode(), "add book");
            eq(201, post(http, base + "/members", "id", "m1", "name", "Ana").statusCode(), "register m1");
            eq(201, post(http, base + "/members", "id", "m2", "name", "Ben").statusCode(), "register m2");

            HttpResponse<String> checkout = post(http, base + "/checkout", "memberId", "m1", "isbn", "111");
            eq(201, checkout.statusCode(), "checkout");
            Matcher m = Pattern.compile("\"loanId\":\"([^\"]+)\"").matcher(checkout.body());
            check(m.find(), "response includes loanId");
            String loanId = m.group(1);

            eq(409, post(http, base + "/checkout", "memberId", "m2", "isbn", "111").statusCode(), "second checkout refused");
            eq(201, post(http, base + "/holds", "memberId", "m2", "isbn", "111").statusCode(), "hold placed");

            String search = get(http, base + "/books?q=" + enc("dune")).body();
            check(search.contains("\"available\":0"), "search shows no copies left: " + search);

            s.today.set(LocalDate.of(2026, 12, 18));  // 3 days late
            HttpResponse<String> ret = post(http, base + "/returns", "loanId", loanId);
            eq(200, ret.statusCode(), "return");
            check(ret.body().contains("\"feeCents\":75"), "late fee of 75 cents: " + ret.body());
            check(s.notifier.sent().contains("m2 notified: 111 is back"), "m2 notified over HTTP path");
        }
    }

    private static void acceptanceUnknownRoute() throws Exception {
        Setup s = new Setup();
        try (LibraryServer server = new LibraryServer(s.facade, 0)) {
            server.start();
            HttpClient http = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + "/nope")).GET().build();
            eq(404, http.send(req, HttpResponse.BodyHandlers.ofString()).statusCode(), "status");
        }
    }

    // ---------- helpers ----------

    /** Wires the real objects together, with a clock the test can move. */
    static final class Setup {
        final HoldNotifier notifier = new HoldNotifier();
        final HoldQueue holds = new HoldQueue();
        final AtomicReference<LocalDate> today = new AtomicReference<>(LocalDate.of(2026, 12, 1));
        final LibraryFacade facade = new LibraryFacade(
                new InMemoryRepository<Book, String>(Book::isbn),
                new InMemoryRepository<Member, String>(Member::id),
                new InMemoryRepository<Loan, String>(Loan::id),
                holds,
                new StandardReturnProcess(holds, notifier),
                today::get);
    }

    private static HttpResponse<String> post(HttpClient http, String base, String... kv) throws Exception {
        StringBuilder url = new StringBuilder(base).append('?');
        for (int i = 0; i < kv.length; i += 2) {
            if (i > 0) url.append('&');
            url.append(kv[i]).append('=').append(enc(kv[i + 1]));
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create(url.toString()))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> get(HttpClient http, String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private interface Body { void run() throws Exception; }

    private static void run(String name, Body t) {
        try {
            t.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL " + name + " -> " + e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void eq(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + ": expected " + expected + " but was " + actual);
        }
    }

    private static void expectThrows(Class<? extends Throwable> type, Body body) {
        try {
            body.run();
        } catch (Throwable e) {
            if (type.isInstance(e)) return;
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + e);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
