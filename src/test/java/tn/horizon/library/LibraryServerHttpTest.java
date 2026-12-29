package tn.horizon.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Starts the real server on a free port and calls it over HTTP. */
@Tag("http")
class LibraryServerHttpTest {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static HttpServer server;

    @BeforeAll
    static void startServer() throws Exception {
        server = LibraryServer.start(0, "test-version");
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    private static HttpResponse<String> get(String path) throws Exception {
        URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + path);
        return CLIENT.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertAnswer(int status, String body, String path) throws Exception {
        HttpResponse<String> response = get(path);
        assertEquals(body, response.body());
        assertEquals(status, response.statusCode());
    }

    @Test
    void healthAnswersOk() throws Exception {
        assertAnswer(200, "OK", "/health");
    }

    @Test
    void versionIsTheDeployedVersion() throws Exception {
        assertAnswer(200, "test-version", "/version");
    }

    @Test
    void fineIsCalculated() throws Exception {
        assertAnswer(200, "2.00", "/fine?type=book&days=10");
    }

    @Test
    void dueDateIsCalculated() throws Exception {
        assertAnswer(200, "2027-01-25", "/due-date?type=book&from=2027-01-04");
    }

    @Test
    void borrowingIsChecked() throws Exception {
        assertAnswer(200, "yes", "/can-borrow?loans=2&unpaid=0");
        assertAnswer(200, "no", "/can-borrow?loans=5&unpaid=0");
    }

    @Test
    void wrongInputIsABadRequest() throws Exception {
        assertAnswer(400, "error: missing parameter: days", "/fine?type=book");
        assertAnswer(400, "error: days must be a whole number", "/fine?type=book&days=ten");
        assertAnswer(400, "error: unknown type: car", "/fine?type=car&days=1");
        assertAnswer(400, "error: from must be a date like 2027-01-15", "/due-date?type=book&from=today");
    }

    @Test
    void homePageIsHtmlAndOtherPagesAreNotFound() throws Exception {
        assertTrue(get("/").body().contains("<h1>Library desk</h1>"));
        assertEquals(404, get("/nothing").statusCode());
    }
}
