package library;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.StringJoiner;

/**
 * HTTP adapter. It only parses requests, calls LibraryFacade, and writes JSON.
 * Business rules live in the domain and facade, not here.
 */
public final class LibraryServer implements AutoCloseable {
    private final HttpServer server;
    private final LibraryFacade facade;

    public LibraryServer(LibraryFacade facade, int port) throws IOException {
        this.facade = facade;
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        this.server.createContext("/", this::route);
    }

    public void start() { server.start(); }
    public int port() { return server.getAddress().getPort(); }
    @Override public void close() { server.stop(0); }

    private void route(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
        try {
            if (method.equals("GET") && path.equals("/books")) {
                send(ex, 200, booksJson(facade.search(q.getOrDefault("q", ""))));
            } else if (method.equals("POST") && path.equals("/books")) {
                facade.addBook(required(q, "isbn"), required(q, "title"), required(q, "author"),
                        Integer.parseInt(required(q, "copies")));
                send(ex, 201, "{\"status\":\"added\"}");
            } else if (method.equals("POST") && path.equals("/members")) {
                facade.registerMember(required(q, "id"), required(q, "name"));
                send(ex, 201, "{\"status\":\"registered\"}");
            } else if (method.equals("POST") && path.equals("/checkout")) {
                var loan = facade.checkout(required(q, "memberId"), required(q, "isbn"));
                send(ex, 201, "{\"loanId\":\"" + esc(loan.id()) + "\",\"dueDate\":\"" + loan.dueDate() + "\"}");
            } else if (method.equals("POST") && path.equals("/holds")) {
                int position = facade.placeHold(required(q, "memberId"), required(q, "isbn"));
                send(ex, 201, "{\"position\":" + position + "}");
            } else if (method.equals("POST") && path.equals("/returns")) {
                long fee = facade.returnLoan(required(q, "loanId"));
                send(ex, 200, "{\"feeCents\":" + fee + "}");
            } else {
                send(ex, 404, "{\"error\":\"not found\"}");
            }
        } catch (IllegalArgumentException e) {
            send(ex, 400, error(e));
        } catch (IllegalStateException e) {
            send(ex, 409, error(e));
        } catch (NoSuchElementException e) {
            send(ex, 404, error(e));
        }
    }

    private static String required(Map<String, String> q, String key) {
        String v = q.get(key);
        if (v == null || v.isBlank()) throw new IllegalArgumentException("missing parameter: " + key);
        return v;
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> out = new HashMap<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String k = eq < 0 ? pair : pair.substring(0, eq);
            String v = eq < 0 ? "" : pair.substring(eq + 1);
            out.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return out;
    }

    private static String booksJson(List<Book> books) {
        StringJoiner j = new StringJoiner(",", "[", "]");
        for (Book b : books) {
            j.add("{\"isbn\":\"" + esc(b.isbn()) + "\",\"title\":\"" + esc(b.title())
                    + "\",\"author\":\"" + esc(b.author()) + "\",\"available\":" + b.availableCopies() + "}");
        }
        return j.toString();
    }

    private static String error(RuntimeException e) {
        return "{\"error\":\"" + esc(e.getMessage()) + "\"}";
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void send(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
