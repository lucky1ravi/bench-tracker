package com.wissen.product.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.support.ApiTest;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

class SignInTest extends ApiTest {

    private static final String NEW_PASSWORD = "my own longer password";

    private ResultActions send(MockHttpSession session, String path, String body) throws Exception {
        return api.perform(post(path).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions password(MockHttpSession session, String email, String password) throws Exception {
        return send(session, "/api/sign-in",
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private static String currentCode(String secret) {
        return Totp.code(secret, Instant.now().getEpochSecond() / 30);
    }

    @Test
    void theFirstSignInAsksForANewPasswordAndASecondFactor() throws Exception {
        SignedInUser admin = company("First");
        MockHttpSession start = new MockHttpSession();
        var first = password(start, email(admin), PASSWORD)
                .andExpect(jsonPath("$.next").value("NEW_PASSWORD"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) first.getRequest().getSession(false);

        api.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
        send(session, "/api/sign-in/new-password", "{\"password\":\"short\"}")
                .andExpect(status().isBadRequest());
        send(session, "/api/sign-in/new-password", "{\"password\":\"" + NEW_PASSWORD + "\"}")
                .andExpect(jsonPath("$.next").value("SET_UP_CODE"));
        String setup = api.perform(get("/api/sign-in/code-setup").session(session))
                .andReturn().getResponse().getContentAsString();
        String secret = JsonPath.read(setup, "$.secret");
        // Kept, because a new code may be due by the time that it is tried again.
        String used = currentCode(secret);
        send(session, "/api/sign-in/code", "{\"code\":\"" + used + "\"}")
                .andExpect(status().isOk());

        api.perform(get("/api/me").session(session))
                .andExpect(jsonPath("$.role").value("ADMIN"));
        // The secret is locked in the database.
        String stored = scope.call(admin.companyId(),
                () -> accounts.byId(admin.id()).orElseThrow().secondFactorSecret());
        assertThat(stored).isNotBlank().doesNotContain(secret);
        // The same code can't be used again.
        MockHttpSession again = (MockHttpSession) password(new MockHttpSession(), email(admin), NEW_PASSWORD)
                .andExpect(jsonPath("$.next").value("CODE"))
                .andReturn().getRequest().getSession(false);
        send(again, "/api/sign-in/code", "{\"code\":\"" + used + "\"}")
                .andExpect(status().isUnauthorized());
    }

    /** Sets up a new admin's phone, and returns the recovery codes shown once. */
    private List<String> setUpPhone(String address) throws Exception {
        MockHttpSession session = (MockHttpSession) password(new MockHttpSession(), address, PASSWORD)
                .andReturn().getRequest().getSession(false);
        send(session, "/api/sign-in/new-password", "{\"password\":\"" + NEW_PASSWORD + "\"}")
                .andExpect(status().isOk());
        String setup = api.perform(get("/api/sign-in/code-setup").session(session))
                .andReturn().getResponse().getContentAsString();
        String signedIn = send(session, "/api/sign-in/code",
                "{\"code\":\"" + currentCode(JsonPath.read(setup, "$.secret")) + "\"}")
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(signedIn, "$.recoveryCodes");
    }

    private MockHttpSession atTheCodeStep(String address) throws Exception {
        return (MockHttpSession) password(new MockHttpSession(), address, NEW_PASSWORD)
                .andExpect(jsonPath("$.next").value("CODE"))
                .andReturn().getRequest().getSession(false);
    }

    private ResultActions recover(MockHttpSession session, String code) throws Exception {
        return send(session, "/api/sign-in/recovery", "{\"code\":\"" + code + "\"}");
    }

    @Test
    void aRecoveryCodeWorksOnceAndSignsIn() throws Exception {
        SignedInUser admin = company("Lost phone");
        String address = email(admin);
        List<String> codes = setUpPhone(address);
        assertThat(codes).hasSize(10).doesNotHaveDuplicates();
        // Only hashes are kept.
        List<String> stored = scope.call(admin.companyId(), () -> database
                .sql("SELECT code_hash FROM recovery_codes WHERE user_id = :user")
                .param("user", admin.id())
                .query(String.class)
                .list());
        assertThat(stored).hasSize(10).doesNotContainAnyElementsOf(codes);

        MockHttpSession session = atTheCodeStep(address);
        recover(session, codes.getFirst().toLowerCase().replace("-", " "))
                .andExpect(status().isOk());
        api.perform(get("/api/me").session(session)).andExpect(status().isOk());

        // The used code is worth nothing now. The others and the authenticator stay.
        recover(atTheCodeStep(address), codes.getFirst()).andExpect(status().isUnauthorized());
        recover(atTheCodeStep(address), codes.get(1)).andExpect(status().isOk());
    }

    @Test
    void aSignInWithARecoveryCodeStartsTheCountAgain() throws Exception {
        SignedInUser admin = company("Count after code");
        String address = email(admin);
        List<String> codes = setUpPhone(address);
        MockHttpSession session = atTheCodeStep(address);
        for (int attempt = 0; attempt < 4; attempt++) {
            recover(session, "AAAA-AAAA-AAAA-AAAA").andExpect(status().isUnauthorized());
        }
        recover(session, codes.getFirst()).andExpect(status().isOk());
        recover(atTheCodeStep(address), "AAAA-AAAA-AAAA-AAAA").andExpect(status().isUnauthorized());
        recover(atTheCodeStep(address), codes.get(1)).andExpect(status().isOk());
    }

    @Test
    void wrongRecoveryCodesLockTheAccountToo() throws Exception {
        SignedInUser admin = company("Guessing");
        String address = email(admin);
        List<String> codes = setUpPhone(address);
        MockHttpSession session = atTheCodeStep(address);
        for (int attempt = 0; attempt < 5; attempt++) {
            recover(session, "AAAA-AAAA-AAAA-AAAA").andExpect(status().isUnauthorized());
        }
        recover(session, codes.getFirst()).andExpect(status().isUnauthorized());
    }

    @Test
    void aPasswordAloneCanNotUseARecoveryCodeOrANewPhoneOnASetUpAccount() throws Exception {
        SignedInUser admin = company("Skipping");
        String address = email(admin);
        setUpPhone(address);
        MockHttpSession session = atTheCodeStep(address);
        api.perform(get("/api/sign-in/code-setup").session(session)).andExpect(status().isUnauthorized());
        recover(new MockHttpSession(), "AAAA-AAAA-AAAA-AAAA").andExpect(status().isUnauthorized());
    }

    @Test
    void thePasswordAloneSignsNobodyIn() throws Exception {
        SignedInUser admin = company("Half");
        MockHttpSession session = (MockHttpSession) password(new MockHttpSession(), email(admin), PASSWORD)
                .andReturn().getRequest().getSession(false);
        api.perform(get("/api/team").session(session)).andExpect(status().isUnauthorized());
        // The steps can't be skipped either.
        send(session, "/api/sign-in/code", "{\"code\":\"000000\"}").andExpect(status().isUnauthorized());
    }

    @Test
    void fiveWrongPasswordsLockTheAccountAndTellNothing() throws Exception {
        SignedInUser admin = company("Locked");
        String address = email(admin);
        for (int attempt = 0; attempt < 5; attempt++) {
            password(new MockHttpSession(), address, "a wrong password").andExpect(status().isUnauthorized());
        }
        String locked = password(new MockHttpSession(), address, PASSWORD)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String unknown = password(new MockHttpSession(), "nobody@example.com", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<String>read(locked, "$.detail"))
                .isEqualTo(JsonPath.<String>read(unknown, "$.detail"));
    }

    @Test
    void wrongPasswordsAtTheSameMomentAllCount() throws Exception {
        SignedInUser admin = company("Together");
        String address = email(admin);
        // Four, as many as are calculated at once. The fifth then has to start the lock.
        try (ExecutorService others = Executors.newFixedThreadPool(4)) {
            List<Callable<ResultActions>> tries = Collections.nCopies(4,
                    () -> password(new MockHttpSession(), address, "a wrong password"));
            for (var answer : others.invokeAll(tries)) {
                answer.get().andExpect(status().isUnauthorized());
            }
        }
        password(new MockHttpSession(), address, "a wrong password").andExpect(status().isUnauthorized());
        password(new MockHttpSession(), address, PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void theCorrectPasswordAloneDoesNotStartTheCountAgain() throws Exception {
        SignedInUser admin = company("No restart");
        String address = email(admin);
        for (int attempt = 0; attempt < 4; attempt++) {
            password(new MockHttpSession(), address, "a wrong password").andExpect(status().isUnauthorized());
        }
        password(new MockHttpSession(), address, PASSWORD).andExpect(status().isOk());
        password(new MockHttpSession(), address, "a wrong password").andExpect(status().isUnauthorized());
        password(new MockHttpSession(), address, PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void longPasswordsThatDifferOnlyAtTheEndAreToldApart() throws Exception {
        SignedInUser admin = company("Long");
        String address = email(admin);
        MockHttpSession session = (MockHttpSession) password(new MockHttpSession(), address, PASSWORD)
                .andReturn().getRequest().getSession(false);
        String chosen = "a".repeat(127) + "b";
        send(session, "/api/sign-in/new-password", "{\"password\":\"" + chosen + "\"}")
                .andExpect(status().isOk());
        password(new MockHttpSession(), address, "a".repeat(127) + "c").andExpect(status().isUnauthorized());
        password(new MockHttpSession(), address, chosen).andExpect(status().isOk());
    }

    @Test
    void aHalfFinishedSignInEndsWhenTheAccountChanges() throws Exception {
        SignedInUser admin = company("Changed meanwhile");
        String address = email(admin);
        setUpPhone(address);
        MockHttpSession session = atTheCodeStep(address);
        scope.run(admin.companyId(), () -> database
                .sql("UPDATE users SET sign_in_resets = sign_in_resets + 1 WHERE id = :id")
                .param("id", admin.id())
                .update());
        send(session, "/api/sign-in/code", "{\"code\":\"000000\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Sign in with your password again."));
    }

    @Test
    void aRequestFromAnotherSiteIsRefused() throws Exception {
        api.perform(post("/api/sign-in").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void thePageRulesAreSent() throws Exception {
        api.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }
}
