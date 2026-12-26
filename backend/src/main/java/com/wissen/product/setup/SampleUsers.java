package com.wissen.product.setup;

import com.wissen.product.account.AccountRepository;
import com.wissen.product.account.PasswordRules;
import com.wissen.product.account.Role;
import com.wissen.product.config.ProductProperties;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.history.History;
import com.wissen.product.web.AppException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Makes the company, its two admins and the sample users, once. Only the command "setup"
 * calls it. The temporary passwords come from the person who runs it, so no message here
 * may hold anything of what they typed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SampleUsers {

    /** Why setup made nobody. The message is safe to show: it never repeats the input. */
    public static class Refused extends RuntimeException {
        Refused(String message) {
            super(message);
        }
    }

    private record Sample(String email, String name, Role role, boolean active) {
    }

    private static final List<Sample> USERS = List.of(
            new Sample("helen.okafor@example.com", "Helen Okafor", Role.ADMIN, true),
            new Sample("daniel.reyes@example.com", "Daniel Reyes", Role.ADMIN, true),
            new Sample("lena.fischer@example.com", "Lena Fischer", Role.RECRUITER, true),
            new Sample("nadia.kowalski@example.com", "Nadia Kowalski", Role.RECRUITER, true),
            new Sample("hannah.cohen@example.com", "Hannah Cohen", Role.RECRUITER, true),
            new Sample("fatima.elamrani@example.com", "Fatima El Amrani", Role.DELIVERY_MANAGER, true),
            new Sample("marco.silva@example.com", "Marco Silva", Role.DELIVERY_MANAGER, true),
            new Sample("owen.price@example.com", "Owen Price", Role.DELIVERY_MANAGER, false));

    // Any fixed number: it only has to be the same for every setup.
    private static final long ONE_SETUP_AT_A_TIME = 7_305_001;

    private final ProductProperties properties;
    private final JdbcClient database;
    private final CompanyScope scope;
    private final AccountRepository accounts;
    private final History history;
    private final PasswordEncoder passwords;

    /** Takes one JSON object from email to temporary password. */
    public void create(String json) {
        Map<String, String> supplied = read(json);
        Map<String, String> hashes = new HashMap<>();
        supplied.forEach((email, password) -> hashes.put(email, passwords.encode(password)));
        String companyName = StringUtils.hasText(properties.firstCompany())
                ? properties.firstCompany() : "Wissen";
        UUID company = UUID.randomUUID();
        scope.run(company, () -> {
            database.sql("SELECT pg_advisory_xact_lock(:key)")
                    .param("key", ONE_SETUP_AT_A_TIME)
                    .query((row, number) -> number)
                    .single();
            if (database.sql("SELECT has_any_company()").query(Boolean.class).single()) {
                log.info("There are users already, so setup changed nothing.");
                return;
            }
            database.sql("INSERT INTO companies (id, name) VALUES (:id, :name)")
                    .param("id", company)
                    .param("name", companyName)
                    .update();
            USERS.forEach(user -> add(company, user, hashes.get(user.email())));
            log.info("Setup made {} users.", USERS.size());
        });
    }

    private void add(UUID company, Sample user, String hash) {
        UUID id = UUID.randomUUID();
        History.Subject subject = new History.Subject("User", id, user.name());
        accounts.add(id, company, user.email(), user.name(), user.role(), hash);
        history.add(company, History.Who.SYSTEM, subject, "User",
                null, "Added as " + user.role().label());
        if (!user.active()) {
            accounts.deactivate(id);
            history.add(company, History.Who.SYSTEM, subject, "Status", "Active", "Deactivated");
        }
    }

    /** A password for each user of the list, all of them acceptable and no two alike. */
    private static Map<String, String> read(String json) {
        JsonNode object = parse(Objects.requireNonNullElse(json, ""));
        Map<String, String> supplied = new HashMap<>();
        List<String> problems = new ArrayList<>();
        var used = new HashSet<String>();
        for (Sample user : USERS) {
            JsonNode value = object.get(user.email());
            if (value == null) {
                problems.add("no password for " + user.email());
                continue;
            }
            String password = value.stringValue();
            try {
                PasswordRules.check(password);
            } catch (AppException broken) {
                problems.add("the password for " + user.email() + " must have 12 to 128 characters");
                continue;
            }
            if (!used.add(password)) {
                problems.add("the password for " + user.email() + " is already used for another user");
            }
            supplied.put(user.email(), password);
        }
        // An unknown name is not repeated: it could be a password typed in the wrong place.
        if (object.propertyNames().stream()
                .anyMatch(name -> USERS.stream().noneMatch(user -> user.email().equals(name)))) {
            problems.add("it has a name that is not the email of a set-up user");
        }
        if (!problems.isEmpty()) {
            throw new Refused("Setup made nobody. SETUP_PASSWORDS: " + String.join("; ", problems) + ".");
        }
        return supplied;
    }

    /** An object with text values only. The reader's own errors can show the input. */
    private static JsonNode parse(String json) {
        Refused unreadable = new Refused("SETUP_PASSWORDS is not valid JSON");
        JsonNode tree;
        try {
            tree = JsonMapper.builder()
                    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .build()
                    .readTree(json);
        } catch (JacksonException problem) {
            // Without its message and cause, on purpose.
            throw unreadable;
        }
        if (!tree.isObject() || !tree.values().stream().allMatch(JsonNode::isString)) {
            throw unreadable;
        }
        return tree;
    }
}
