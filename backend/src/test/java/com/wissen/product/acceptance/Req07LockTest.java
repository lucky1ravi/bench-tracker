package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req07LockTest extends Acceptance {

    private void wrongPasswords(String email, int times) throws Exception {
        for (int i = 0; i < times; i++) {
            assertThat(password(new MockHttpSession(), email, "a wrong password").status())
                    .isEqualTo(401);
        }
    }

    private Object lockedUntil(SignedInUser user) {
        return scope.call(user.companyId(),
                () -> accounts.byId(user.id()).orElseThrow().lockedUntil());
    }

    @Test
    void req_7_a_after_five_wrong_tries_the_correct_password_is_refused() throws Exception {
        SignedInUser admin = company("Five");
        wrongPasswords(email(admin), 5);
        assertThat(password(new MockHttpSession(), email(admin), PASSWORD).status()).isEqualTo(401);
    }

    @Test
    void req_7_d_a_temporary_password_does_not_end_the_lock() throws Exception {
        SignedInUser admin = company("No unlock");
        SignedInUser user = staff(admin);
        wrongPasswords(email(user), 5);
        assertThat(temporaryPassword(admin, user.id(), TEMPORARY).ok()).isTrue();
        assertThat(password(new MockHttpSession(), email(user), TEMPORARY).status()).isEqualTo(401);
    }

    @Test
    void req_7_e_tries_during_a_lock_change_nothing_and_one_lock_is_logged() throws Exception {
        SignedInUser admin = company("During");
        SignedInUser user = staff(admin);
        wrongPasswords(email(user), 5);
        Object until = lockedUntil(user);
        wrongPasswords(email(user), 5);
        assertThat(until).isNotNull();
        assertThat(lockedUntil(user)).isEqualTo(until);
        List<Entry> entries = log(admin);
        assertThat(entries).hasSize(1);
        assertThat(entries.getFirst().who()).isEqualTo("System");
        assertThat(entries.getFirst().field()).containsIgnoringCase("account");
        assertThat(entries.getFirst().newValue()).containsIgnoringCase("lock");
    }

    @Test
    void req_7_g_after_a_lock_ends_four_wrong_tries_do_not_lock() throws Exception {
        SignedInUser admin = company("Ended");
        for (int i = 0; i < 5; i++) {
            password(new MockHttpSession(), email(admin), "a wrong password");
        }
        // As if the 15 minutes had passed.
        scope.run(admin.companyId(), () -> database
                .sql("UPDATE users SET locked_until = now() - interval '1 minute' WHERE id = :id")
                .param("id", admin.id())
                .update());
        for (int i = 0; i < 4; i++) {
            password(new MockHttpSession(), email(admin), "a wrong password");
        }
        accepted(email(admin), PASSWORD, "NEW_PASSWORD");
    }
}
