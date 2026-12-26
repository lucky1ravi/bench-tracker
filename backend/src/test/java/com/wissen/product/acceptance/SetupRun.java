package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Starts the app as a person who sets it up does: its own process, the argument "setup"
 * and the passwords in SETUP_PASSWORDS, against an empty database of its own.
 */
public final class SetupRun {

    public record Result(boolean ended, int exit, String output) {
    }

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._+-]+@example\\.com");

    private final int port;
    private final String database;
    private final StringBuilder all = new StringBuilder();

    private SetupRun(int port, String database) {
        this.port = port;
        this.database = database;
    }

    public static SetupRun fresh(int port) throws SQLException {
        String name = "setup_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection owner = connect(port, "postgres");
                Statement statement = owner.createStatement()) {
            statement.execute("CREATE DATABASE " + name);
        }
        return new SetupRun(port, name);
    }

    private static Connection connect(int port, String database) throws SQLException {
        return DriverManager.getConnection(
                "jdbc:postgresql://localhost:" + port + "/" + database, "postgres", "postgres");
    }

    public Result start(String passwords) throws IOException, InterruptedException {
        Path log = Files.createTempFile("setup", ".log");
        ProcessBuilder builder = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djava.io.tmpdir=" + System.getProperty("java.io.tmpdir"),
                "-cp", System.getProperty("java.class.path"),
                "com.wissen.product.Application", "setup");
        Map<String, String> env = builder.environment();
        env.put("DB_URL", "jdbc:postgresql://localhost:" + port + "/" + database);
        env.put("DB_APP_USER", "app");
        env.put("DB_APP_PASSWORD", "only-for-tests");
        env.put("DB_OWNER_USER", "postgres");
        env.put("DB_OWNER_PASSWORD", "postgres");
        env.put("APP_SECRET_KEY", "dGVzdC1vbmx5LWtleS10aGlydHktdHdvLWJ5dGVzISE=");
        env.put("SERVER_PORT", "0");
        env.put("SETUP_PASSWORDS", passwords);
        Process process = builder.redirectErrorStream(true).redirectOutput(log.toFile()).start();
        // Setup ends by itself. An app that only starts and keeps serving is stopped.
        boolean ended = false;
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(150);
        long started = 0;
        try {
            while (!ended && System.nanoTime() < limit) {
                ended = process.waitFor(500, TimeUnit.MILLISECONDS);
                if (started == 0 && Files.readString(log, StandardCharsets.ISO_8859_1)
                        .contains("Started Application")) {
                    started = System.nanoTime();
                }
                if (started != 0 && System.nanoTime() - started > TimeUnit.SECONDS.toNanos(30)) {
                    break;
                }
            }
        } finally {
            if (!ended) {
                process.destroyForcibly().waitFor();
            }
        }
        String output = Files.readString(log, StandardCharsets.ISO_8859_1);
        all.append(output);
        return new Result(ended, ended ? process.exitValue() : -1, output);
    }

    /**
     * Supplies a password for every user that setup asks for, by the email it names, until
     * it succeeds. Returns the passwords by email.
     */
    public Map<String, String> complete() throws Exception {
        Map<String, String> supplied = new LinkedHashMap<>();
        for (int run = 0; run < 10; run++) {
            Result result = start(Acceptance.json(supplied));
            assertThat(result.ended()).as("setup ends by itself").isTrue();
            if (result.exit() == 0) {
                return supplied;
            }
            int known = supplied.size();
            EMAIL.matcher(result.output()).results().forEach(found -> supplied.putIfAbsent(
                    found.group(), "supplied-secret-" + UUID.randomUUID()));
            assertThat(supplied.size()).as("setup names the email that has no password:\n"
                    + result.output()).isGreaterThan(known);
        }
        throw new AssertionError("Setup did not succeed with a password for every named email.");
    }

    public String allOutput() {
        return all.toString();
    }

    public void asOwner(String sql) throws SQLException {
        try (Connection owner = connect(port, database); Statement statement = owner.createStatement()) {
            statement.execute(sql);
        }
    }

    /** The users that are in the database, or none where setup never made the tables. */
    public List<Map<String, Object>> users() throws SQLException {
        List<Map<String, Object>> users = new ArrayList<>();
        try (Connection owner = connect(port, database); Statement statement = owner.createStatement()) {
            try (ResultSet there = statement.executeQuery("SELECT to_regclass('users') IS NOT NULL")) {
                there.next();
                if (!there.getBoolean(1)) {
                    return users;
                }
            }
            try (ResultSet rows = statement.executeQuery("SELECT * FROM users ORDER BY email")) {
                while (rows.next()) {
                    Map<String, Object> user = new LinkedHashMap<>();
                    for (int column = 1; column <= rows.getMetaData().getColumnCount(); column++) {
                        user.put(rows.getMetaData().getColumnName(column), rows.getObject(column));
                    }
                    users.add(user);
                }
            }
        }
        return users;
    }
}
