package library;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/** Acceptance tests over HTTP for the first draft. Run: java -cp out library.LibraryAppTest */
public class LibraryAppTest {
    static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        check("checkout, then a second checkout is refused", () -> {
            reset();
            setup();
            call("POST", "/checkout?memberId=m1&isbn=111");
            int status = call("POST", "/checkout?memberId=m2&isbn=111").statusCode();
            assertTrue(status == 400, "second checkout status " + status);
        });
        check("return with a hold clears the hold queue", () -> {
            reset();
            setup();
            String loan = loanId(call("POST", "/checkout?memberId=m1&isbn=111").body());
            call("POST", "/holds?memberId=m2&isbn=111");
            call("POST", "/returns?loanId=" + loan);
            assertTrue(LibraryApp.holds.get("111").isEmpty(), "hold was not cleared");
        });
        check("late return charges 75 cents for 3 days", () -> {
            reset();
            setup();
            String loan = loanId(call("POST", "/checkout?memberId=m1&isbn=111").body());
            LibraryApp.today = LocalDate.now().plusDays(17);
            String body = call("POST", "/returns?loanId=" + loan).body();
            assertTrue(body.contains("\"feeCents\":75"), body);
        });

        System.out.println(passed + " passed, " + failed + " failed");
        LibraryApp.server.stop(0);
        if (failed > 0) System.exit(1);
    }

    static void setup() throws Exception {
        LibraryApp.start(0);
        call("POST", "/books?isbn=111&title=Dune&author=Herbert&copies=1");
        call("POST", "/members?id=m1&name=Ana");
        call("POST", "/members?id=m2&name=Ben");
    }

    static void reset() {
        LibraryApp.books.clear();
        LibraryApp.members.clear();
        LibraryApp.loans.clear();
        LibraryApp.holds.clear();
        LibraryApp.today = LocalDate.now();
        if (LibraryApp.server != null) LibraryApp.server.stop(0);
    }

    static String loanId(String json) {
        return json.replaceAll(".*\"loanId\":\"([^\"]+)\".*", "$1");
    }

    static HttpResponse<String> call(String method, String path) throws Exception {
        int port = LibraryApp.server.getAddress().getPort();
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody()).build();
        return HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
    }

    interface Body { void run() throws Exception; }

    static void check(String name, Body t) {
        try {
            t.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL " + name + " -> " + e);
        }
    }

    static void assertTrue(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
