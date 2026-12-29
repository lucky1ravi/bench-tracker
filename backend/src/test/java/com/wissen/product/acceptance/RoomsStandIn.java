package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * A made-up Room Booking that listens on this computer, and what the tests of
 * "Today's rooms" share. The key and the example are those of the agreement.
 */
public abstract class RoomsStandIn extends Acceptance {

    protected static final String CALL = "/api/room-bookings/today";
    protected static final String KEY = "made-up-key-for-tests-only-000001";

    /** The example answer of the agreement. */
    protected static final String EXAMPLE = """
            {
              "bookings": [
                { "room": "Neem", "start": "09:00", "end": "09:30", "title": "Standup", "bookedBy": "Asha" },
                { "room": "Banyan", "start": "10:00", "end": "11:00", "title": "Review", "bookedBy": "Ravi" },
                { "room": "Tulsi", "start": "10:00", "end": "10:30", "title": "Interview panel", "bookedBy": "Farah Sheikh" }
              ]
            }
            """;

    /** What reached the stand-in. */
    protected record Received(String method, String path, String query, List<String> authorization,
            String cookie, String body, Map<String, List<String>> headers) {
    }

    protected interface Reply {
        void to(HttpExchange exchange) throws IOException;
    }

    protected static final List<Received> RECEIVED = new CopyOnWriteArrayList<>();
    private static volatile Reply reply = answering(200, EXAMPLE);
    private static final HttpServer SERVER = listen();

    @BeforeEach
    void freshStandIn() {
        RECEIVED.clear();
        reply = answering(200, EXAMPLE);
    }

    protected static void roomBooking(Reply next) {
        reply = next;
    }

    protected static int port() {
        return SERVER.getAddress().getPort();
    }

    protected static Reply answering(int status, String body) {
        return exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.getResponseHeaders().add("Cache-Control", "no-store");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        };
    }

    /** Settings by the pattern that the app's code has for an app that it calls. */
    protected static void link(DynamicPropertyRegistry settings, String host, String key) {
        settings.add("product.apps.partners.roombooking.url",
                () -> "http://" + host + ":" + port());
        settings.add("product.apps.partners.roombooking.key", () -> key);
        fewConnections(settings);
    }

    /** Several set-ups of the app share one test database. */
    protected static void fewConnections(DynamicPropertyRegistry settings) {
        settings.add("spring.datasource.hikari.maximum-pool-size", () -> "3");
        settings.add("spring.datasource.hikari.minimum-idle", () -> "0");
    }

    private static HttpServer listen() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
            server.createContext("/", exchange -> {
                List<String> authorization = exchange.getRequestHeaders().get("Authorization");
                RECEIVED.add(new Received(exchange.getRequestMethod(),
                        exchange.getRequestURI().getPath(), exchange.getRequestURI().getRawQuery(),
                        authorization == null ? List.of() : List.copyOf(authorization),
                        exchange.getRequestHeaders().getFirst("Cookie"),
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
                        Map.copyOf(exchange.getRequestHeaders())));
                try {
                    reply.to(exchange);
                } finally {
                    exchange.close();
                }
            });
            server.setExecutor(Executors.newCachedThreadPool(task -> {
                Thread thread = new Thread(task, "made-up-room-booking");
                thread.setDaemon(true);
                return thread;
            }));
            server.start();
            return server;
        } catch (IOException problem) {
            throw new UncheckedIOException(problem);
        }
    }

    /** A new person of a new company, signed in the real way. */
    protected MockHttpSession signedIn(Role role) throws Exception {
        SignedInUser admin = company("Rooms");
        SignedInUser person = role == Role.ADMIN ? admin : user(admin.companyId(), role);
        return signUp(person).session();
    }

    protected Answer today(MockHttpSession session) throws Exception {
        return send(get(CALL).session(session));
    }

    protected static List<Map<String, Object>> bookings(String body) {
        return JsonPath.read(body, "$.bookings");
    }

    protected static void assertCannotBeLoaded(Answer answer) {
        assertThat(answer.status()).as("the answer: " + answer.body()).isEqualTo(502);
        assertThat(JsonPath.<String>read(answer.body(), "$.code"))
                .isEqualTo("ROOM_BOOKINGS_UNAVAILABLE");
        assertThat(answer.body()).doesNotContain("bookedBy", "Standup", "Asha", "Banyan");
    }
}
