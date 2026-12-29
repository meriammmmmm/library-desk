package tn.horizon.library;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/** A small web server around LoanRules. */
public final class LibraryServer {

    /** Turns the query parameters of a request into a text answer. */
    private interface Route {
        String answer(Map<String, String> query);
    }

    private LibraryServer() {
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        String version = System.getenv().getOrDefault("APP_VERSION", "dev");
        start(port, version);
        System.out.println("Library desk " + version + " listening on port " + port);
    }

    /** Port 0 lets the system pick a free port: the HTTP tests use it. */
    static HttpServer start(int port, String version) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        server.createContext("/", LibraryServer::homePage);
        addRoute(server, "/health", q -> "OK");
        addRoute(server, "/version", q -> version);
        addRoute(server, "/due-date", q -> LoanRules.dueDate(
                ItemType.parse(required(q, "type")), date(q, "from")).toString());
        addRoute(server, "/fine", q -> LoanRules.formatCents(LoanRules.fineCents(
                ItemType.parse(required(q, "type")), number(q, "days"))));
        addRoute(server, "/can-borrow", q -> LoanRules.canBorrow(
                number(q, "loans"), number(q, "unpaid")) ? "yes" : "no");

        server.start();
        return server;
    }

    private static void addRoute(HttpServer server, String path, Route route) {
        server.createContext(path, exchange -> {
            if (!exchange.getRequestURI().getPath().equals(path)) {
                send(exchange, 404, "text/plain", "not found");
                return;
            }
            try {
                String answer = route.answer(parseQuery(exchange.getRequestURI().getRawQuery()));
                send(exchange, 200, "text/plain", answer);
            } catch (IllegalArgumentException e) {
                send(exchange, 400, "text/plain", "error: " + e.getMessage());
            }
        });
    }

    private static void homePage(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestURI().getPath().equals("/")) {
            send(exchange, 404, "text/plain", "not found");
            return;
        }
        try (InputStream page = LibraryServer.class.getResourceAsStream("/index.html")) {
            send(exchange, 200, "text/html", new String(page.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static void send(HttpExchange exchange, int status, String type, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> query = new HashMap<>();
        if (rawQuery != null) {
            for (String pair : rawQuery.split("&")) {
                String[] parts = pair.split("=", 2);
                query.put(decode(parts[0]), parts.length == 2 ? decode(parts[1]) : "");
            }
        }
        return query;
    }

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }

    private static String required(Map<String, String> query, String name) {
        String value = query.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("missing parameter: " + name);
        }
        return value;
    }

    private static int number(Map<String, String> query, String name) {
        String value = required(query, name);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a whole number");
        }
    }

    private static LocalDate date(Map<String, String> query, String name) {
        String value = required(query, name);
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(name + " must be a date like 2027-01-15");
        }
    }
}
