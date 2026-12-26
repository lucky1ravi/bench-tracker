package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import com.wissen.product.support.ApiTest;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** What the acceptance tests share. Everything goes through the app's addresses. */
public abstract class Acceptance extends ApiTest {

    protected static final String OWN_PASSWORD = "my own longer password";
    protected static final String TEMPORARY = "temporary-words-1";

    protected record Answer(int status, String body) {
        public boolean ok() {
            return status >= 200 && status < 300;
        }
    }

    /** One line of the change log CSV, by the column order of the requirements. */
    protected record Entry(String time, String who, String kind, String record, String field,
            String oldValue, String newValue) {
        public String text() {
            return String.join("|", who, kind, record, field, oldValue, newValue);
        }
    }

    /** A signed-up person: their session and what the authenticator setup gave them. */
    protected record Person(MockHttpSession session, String email, String secret,
            List<String> recoveryCodes) {
    }

    /** Someone signed in with a real session, added through the app with this role. */
    protected record Member(UUID id, MockHttpSession session) {
    }

    protected Member member(SignedInUser admin, String role) throws Exception {
        String email = newEmail();
        Answer added = add(admin, "Asha Rao", email, role, TEMPORARY);
        assertThat(added.status()).as("adding a " + role).isEqualTo(201);
        MockHttpSession session = accepted(email, TEMPORARY, "NEW_PASSWORD");
        assertThat(newPassword(session, OWN_PASSWORD).status()).isEqualTo(200);
        setUp(session, email);
        return new Member(UUID.fromString(JsonPath.read(added.body(), "$.id")), session);
    }

    protected static String newEmail() {
        return "p-" + UUID.randomUUID() + "@example.com";
    }

    /** A user who is no admin: a recruiter where that role exists. */
    protected SignedInUser staff(SignedInUser admin) {
        for (Role role : Role.values()) {
            if (role.name().equals("RECRUITER")) {
                return user(admin.companyId(), role);
            }
        }
        for (Role role : Role.values()) {
            if (role != Role.ADMIN) {
                return user(admin.companyId(), role);
            }
        }
        throw new AssertionError("There is no role but admin.");
    }

    protected Answer send(MockHttpServletRequestBuilder request) throws Exception {
        MockHttpServletResponse response = api.perform(request).andReturn().getResponse();
        return new Answer(response.getStatus(), response.getContentAsString(StandardCharsets.UTF_8));
    }

    protected static String json(Map<String, String> fields) {
        StringBuilder text = new StringBuilder("{");
        fields.forEach((key, value) -> {
            if (text.length() > 1) {
                text.append(',');
            }
            text.append(quoted(key)).append(':').append(quoted(value));
        });
        return text.append('}').toString();
    }

    private static String quoted(String value) {
        return '"' + value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r") + '"';
    }

    protected Answer adminPost(SignedInUser admin, String path, Map<String, String> body)
            throws Exception {
        return send(post(path).with(as(admin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    protected Answer add(SignedInUser admin, String name, String email, String role,
            String password) throws Exception {
        return adminPost(admin, "/api/team",
                Map.of("name", name, "email", email, "role", role, "temporaryPassword", password));
    }

    protected Answer change(SignedInUser admin, UUID user, Map<String, String> fields)
            throws Exception {
        return send(patch("/api/team/" + user).with(as(admin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(fields)));
    }

    protected Answer action(SignedInUser admin, UUID user, String action) throws Exception {
        return send(post("/api/team/" + user + "/" + action).with(as(admin)).with(csrf()));
    }

    protected Answer temporaryPassword(SignedInUser admin, UUID user, String password)
            throws Exception {
        return adminPost(admin, "/api/team/" + user + "/temporary-password",
                Map.of("temporaryPassword", password));
    }

    protected Map<String, Object> listed(SignedInUser admin, UUID id) throws Exception {
        Answer answer = send(get("/api/team").with(as(admin)));
        assertThat(answer.status()).isEqualTo(200);
        List<Map<String, Object>> found = JsonPath.read(answer.body(),
                "$[?(@.id == '" + id + "')]");
        assertThat(found).hasSize(1);
        return found.getFirst();
    }

    // Sign-in, step by step.

    protected Answer step(MockHttpSession session, String path, String body) throws Exception {
        return send(post(path).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected Answer password(MockHttpSession session, String email, String password)
            throws Exception {
        return step(session, "/api/sign-in", json(Map.of("email", email, "password", password)));
    }

    /** The session after the password, which must be accepted with this next step. */
    protected MockHttpSession accepted(String email, String password, String next) throws Exception {
        var result = api.perform(post("/api/sign-in").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", password)))).andReturn();
        assertThat(result.getResponse().getStatus()).as("password step").isEqualTo(200);
        assertThat(JsonPath.<String>read(result.getResponse().getContentAsString(), "$.next"))
                .isEqualTo(next);
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected Answer newPassword(MockHttpSession session, String password) throws Exception {
        return step(session, "/api/sign-in/new-password", json(Map.of("password", password)));
    }

    protected Answer code(MockHttpSession session, String code) throws Exception {
        return step(session, "/api/sign-in/code", json(Map.of("code", code)));
    }

    protected Answer recovery(MockHttpSession session, String code) throws Exception {
        return step(session, "/api/sign-in/recovery", json(Map.of("code", code)));
    }

    /** Sets up the authenticator in a session that waits for it. */
    protected Person setUp(MockHttpSession session, String email) throws Exception {
        Answer setup = send(get("/api/sign-in/code-setup").session(session));
        assertThat(setup.status()).as("authenticator setup").isEqualTo(200);
        String secret = JsonPath.read(setup.body(), "$.secret");
        Answer done = code(session, totp(secret));
        assertThat(done.status()).as("authenticator code").isEqualTo(200);
        return new Person(session, email, secret, JsonPath.read(done.body(), "$.recoveryCodes"));
    }

    /** The whole first sign-in of a user made by the test helpers. */
    protected Person signUp(SignedInUser user) throws Exception {
        String email = email(user);
        MockHttpSession session = accepted(email, PASSWORD, "NEW_PASSWORD");
        assertThat(newPassword(session, OWN_PASSWORD).status()).isEqualTo(200);
        return setUp(session, email);
    }

    /** Lets the next code count although it falls in the same 30 seconds as an earlier one. */
    protected void forgetUsedCode(SignedInUser user) {
        scope.run(user.companyId(), () -> database
                .sql("UPDATE users SET second_factor_last_step = 0 WHERE id = :id")
                .param("id", user.id())
                .update());
    }

    protected MockHttpSession signInAgain(SignedInUser user, Person person) throws Exception {
        MockHttpSession session = accepted(person.email(), OWN_PASSWORD, "CODE");
        forgetUsedCode(user);
        assertThat(code(session, totp(person.secret())).status()).isEqualTo(200);
        return session;
    }

    protected int me(MockHttpSession session) throws Exception {
        return send(get("/api/me").session(session)).status();
    }

    protected static String totp(String secret) throws Exception {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        ByteBuffer key = ByteBuffer.allocate(secret.length() * 5 / 8);
        int buffer = 0;
        int bits = 0;
        for (char next : secret.toCharArray()) {
            buffer = buffer << 5 | alphabet.indexOf(next);
            bits += 5;
            if (bits >= 8) {
                key.put((byte) (buffer >> (bits - 8)));
                bits -= 8;
            }
        }
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(key.array(), "HmacSHA1"));
        byte[] hash = mac.doFinal(ByteBuffer.allocate(8)
                .putLong(Instant.now().getEpochSecond() / 30).array());
        int start = hash[hash.length - 1] & 0x0f;
        return "%06d".formatted((ByteBuffer.wrap(hash, start, 4).getInt() & 0x7fffffff) % 1_000_000);
    }

    // The change log and CSV files.

    protected Answer download(SignedInUser admin, String path, Map<String, String> filter)
            throws Exception {
        MockHttpServletRequestBuilder request = get(path).with(as(admin));
        filter.forEach(request::param);
        return send(request);
    }

    protected List<List<String>> csv(SignedInUser admin, String path, Map<String, String> filter)
            throws Exception {
        Answer answer = download(admin, path, filter);
        assertThat(answer.status()).as("download of " + path).isEqualTo(200);
        return parse(answer.body());
    }

    protected static List<List<String>> parse(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean inside = false;
        int from = text.startsWith("\uFEFF") ? 1 : 0;
        for (int i = from; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inside) {
                if (c != '"') {
                    cell.append(c);
                } else if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else {
                    inside = false;
                }
            } else if (c == '"') {
                inside = true;
            } else if (c == ',') {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\n') {
                row.add(cell.toString());
                cell.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else if (c != '\r') {
                cell.append(c);
            }
        }
        if (cell.length() > 0 || !row.isEmpty()) {
            row.add(cell.toString());
            rows.add(row);
        }
        return rows;
    }

    /** The change log of the admin's company, without the header row. */
    protected List<Entry> log(SignedInUser admin, Map<String, String> filter) throws Exception {
        List<List<String>> rows = csv(admin, "/api/history/csv", filter);
        assertThat(rows).isNotEmpty();
        return rows.stream().skip(1).map(row -> {
            assertThat(row).as("columns of the change log").hasSize(7);
            return new Entry(row.get(0), row.get(1), row.get(2), row.get(3), row.get(4),
                    row.get(5), row.get(6));
        }).toList();
    }

    protected List<Entry> log(SignedInUser admin) throws Exception {
        return log(admin, Map.of());
    }

    /** A connection as the database's owner, to arrange what no address can. */
    protected void asOwner(String sql) throws SQLException {
        try (Connection owner = DriverManager.getConnection(
                "jdbc:postgresql://localhost:" + databasePort() + "/postgres", "postgres", "postgres");
                Statement statement = owner.createStatement()) {
            statement.execute(sql);
        }
    }
}
