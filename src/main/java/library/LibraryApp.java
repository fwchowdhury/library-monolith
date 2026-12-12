package library;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** First draft: the whole library in one class. Storage, rules, and HTTP are all mixed together. */
public class LibraryApp {
    static Map<String, String[]> books = new LinkedHashMap<>();  // isbn -> title, author, copies left
    static Map<String, String[]> members = new HashMap<>();      // id -> name, owed cents
    static Map<String, String[]> loans = new HashMap<>();        // loan id -> member, isbn, due, returned
    static Map<String, List<String>> holds = new HashMap<>();    // isbn -> waiting member ids
    static LocalDate today = LocalDate.now();
    static HttpServer server;

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        start(port);
        System.out.println("Library running on port " + server.getAddress().getPort());
    }

    static void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", LibraryApp::handle);
        server.start();
    }

    static void handle(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        Map<String, String> p = params(ex.getRequestURI().getRawQuery());
        int code = 200;
        String out;
        try {
            if (method.equals("GET") && path.equals("/books")) {
                out = searchBooks(p.getOrDefault("q", "").toLowerCase());
            } else if (method.equals("POST") && path.equals("/books")) {
                books.put(p.get("isbn"), new String[]{p.get("title"), p.get("author"), p.get("copies")});
                code = 201;
                out = "{\"status\":\"added\"}";
            } else if (method.equals("POST") && path.equals("/members")) {
                members.put(p.get("id"), new String[]{p.get("name"), "0"});
                code = 201;
                out = "{\"status\":\"registered\"}";
            } else if (method.equals("POST") && path.equals("/checkout")) {
                code = 201;
                out = checkout(p.get("memberId"), p.get("isbn"));
            } else if (method.equals("POST") && path.equals("/holds")) {
                code = 201;
                out = placeHold(p.get("memberId"), p.get("isbn"));
            } else if (method.equals("POST") && path.equals("/returns")) {
                out = returnBook(p.get("loanId"));
            } else {
                code = 404;
                out = "{\"error\":\"not found\"}";
            }
        } catch (Exception e) {
            code = 400;
            out = "{\"error\":\"" + e.getMessage() + "\"}";
        }
        byte[] bytes = out.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    static String searchBooks(String term) {
        List<String> found = new ArrayList<>();
        for (Map.Entry<String, String[]> e : books.entrySet()) {
            String[] b = e.getValue();
            if (b[0].toLowerCase().contains(term) || b[1].toLowerCase().contains(term)) {
                found.add("{\"isbn\":\"" + e.getKey() + "\",\"title\":\"" + b[0] + "\",\"available\":" + b[2] + "}");
            }
        }
        return "[" + String.join(",", found) + "]";
    }

    static String checkout(String memberId, String isbn) {
        if (!members.containsKey(memberId)) throw new RuntimeException("no member " + memberId);
        String[] book = books.get(isbn);
        if (book == null) throw new RuntimeException("no book " + isbn);
        int copies = Integer.parseInt(book[2]);
        if (copies == 0) throw new RuntimeException("no copies left");
        book[2] = String.valueOf(copies - 1);
        String loanId = UUID.randomUUID().toString();
        LocalDate due = today.plusDays(14);
        loans.put(loanId, new String[]{memberId, isbn, due.toString(), ""});
        return "{\"loanId\":\"" + loanId + "\",\"dueDate\":\"" + due + "\"}";
    }

    static String placeHold(String memberId, String isbn) {
        if (!members.containsKey(memberId)) throw new RuntimeException("no member " + memberId);
        String[] book = books.get(isbn);
        if (book == null) throw new RuntimeException("no book " + isbn);
        if (Integer.parseInt(book[2]) > 0) throw new RuntimeException("book is available");
        holds.computeIfAbsent(isbn, k -> new ArrayList<>()).add(memberId);
        return "{\"position\":" + holds.get(isbn).size() + "}";
    }

    static String returnBook(String loanId) {
        String[] loan = loans.get(loanId);
        if (loan == null) throw new RuntimeException("no loan " + loanId);
        if (!loan[3].isEmpty()) throw new RuntimeException("already returned");
        loan[3] = today.toString();
        long late = Math.max(0, ChronoUnit.DAYS.between(LocalDate.parse(loan[2]), today));
        long fee = Math.min(late * 25, 2000);
        String[] book = books.get(loan[1]);
        book[2] = String.valueOf(Integer.parseInt(book[2]) + 1);
        String[] member = members.get(loan[0]);
        member[1] = String.valueOf(Long.parseLong(member[1]) + fee);
        List<String> queue = holds.get(loan[1]);
        if (queue != null && !queue.isEmpty()) {
            String next = queue.remove(0);
            System.out.println("notify " + next + ": " + loan[1] + " is back");
        }
        return "{\"feeCents\":" + fee + "}";
    }

    static Map<String, String> params(String raw) throws IOException {
        Map<String, String> out = new HashMap<>();
        if (raw == null) return out;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            out.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return out;
    }
}
