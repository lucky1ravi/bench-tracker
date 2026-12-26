package com.wissen.product.setup;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.SetupRun;
import com.wissen.product.support.ApiTest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Values of SETUP_PASSWORDS that must make nobody and show no password. */
class SetupRefusedTest extends ApiTest {

    private static final String SECRET = "never-to-be-shown-7351";

    @Test
    void aMissingQuotationMarkShowsNothingOfTheValue() throws Exception {
        refused("{\"helen.okafor@example.com\":" + SECRET + "\"}",
                "SETUP_PASSWORDS is not valid JSON");
    }

    @Test
    void aPasswordInPlaceOfAnEmailIsNotRepeated() throws Exception {
        refused("{\"" + SECRET + "\":\"helen.okafor@example.com\"}",
                "a name that is not the email");
    }

    @Test
    void twoUsersCannotHaveTheSamePassword() throws Exception {
        Map<String, String> passwords = new LinkedHashMap<>();
        for (String name : new String[] {"helen.okafor", "daniel.reyes", "lena.fischer",
                "nadia.kowalski", "hannah.cohen", "fatima.elamrani", "marco.silva", "owen.price"}) {
            passwords.put(name + "@example.com", "a-password-for-" + name);
        }
        passwords.put("daniel.reyes@example.com", SECRET);
        passwords.put("owen.price@example.com", SECRET);
        String json = passwords.entrySet().stream()
                .map(entry -> "\"" + entry.getKey() + "\":\"" + entry.getValue() + "\"")
                .collect(Collectors.joining(",", "{", "}"));
        refused(json, "owen.price@example.com is already used");
    }

    private void refused(String passwords, String message) throws Exception {
        SetupRun run = SetupRun.fresh(databasePort());
        SetupRun.Result result = run.start(passwords);
        assertThat(result.ended()).isTrue();
        assertThat(result.exit()).isNotZero();
        assertThat(result.output()).contains(message).doesNotContain(SECRET);
        assertThat(run.users()).isEmpty();
    }
}
