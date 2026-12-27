package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.auth.SignedInUser;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/** REQ-7: the authenticator code is asked before the new password. */
class CodeBeforePasswordTest extends TemporaryWithAuthenticator {

    @Test
    void req_7_a_after_the_temporary_password_comes_the_code() throws Exception {
        SignedInUser admin = company("Code first");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        assertThat(me(session)).isEqualTo(401);
    }

    @Test
    void req_7_a_without_an_authenticator_the_new_password_still_comes_first() throws Exception {
        SignedInUser admin = company("Reset");
        SignedInUser user = staff(admin);
        signUp(user);
        assertThat(action(admin, user.id(), "reset-authenticator").ok()).isTrue();
        assertThat(temporaryPassword(admin, user.id(), TEMPORARY).ok()).isTrue();
        MockHttpSession session = accepted(email(user), TEMPORARY, "NEW_PASSWORD");
        Answer saved = newPassword(session, CHOSEN);
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.body()).contains("SET_UP_CODE");
    }

    @Test
    void req_7_b_code_then_new_password_signs_in_without_a_second_code() throws Exception {
        SignedInUser admin = company("Then password");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        rightCode(session, person);
        assertThat(me(session)).as("not signed in before the new password").isEqualTo(401);
        assertThat(newPassword(session, CHOSEN).status()).isEqualTo(200);
        assertThat(me(session)).isEqualTo(200);
        assertThat(passwordStatus(person.email(), TEMPORARY)).isEqualTo(401);
        accepted(person.email(), CHOSEN, "CODE");
    }

    @Test
    void req_7_c_a_wrong_code_does_not_open_the_new_password_and_is_counted() throws Exception {
        SignedInUser admin = company("Wrong code");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        assertThat(code(session, wrongCode(person)).status()).isEqualTo(401);
        assertThat(failedTries(user)).isEqualTo(1);
        assertThat(newPassword(session, CHOSEN).status()).isBetween(400, 499);
        assertThat(me(session)).isEqualTo(401);
        atCodeStep(person);
    }

    @Test
    void req_7_d_a_new_password_without_the_code_is_refused() throws Exception {
        SignedInUser admin = company("Skipped");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        assertThat(newPassword(session, CHOSEN).status()).isBetween(400, 499);
        assertThat(me(session)).isEqualTo(401);
        assertThat(passwordStatus(person.email(), CHOSEN)).isEqualTo(401);
        atCodeStep(person);
    }

    @Test
    void req_7_e_stopping_after_the_code_signs_nobody_in_and_asks_again() throws Exception {
        SignedInUser admin = company("Stopped");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        rightCode(session, person);
        assertThat(me(session)).isEqualTo(401);
        atCodeStep(person);
    }

    @Test
    void req_7_g_deactivated_after_the_code_the_new_password_is_not_saved() throws Exception {
        SignedInUser admin = company("Gone");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        rightCode(session, person);
        assertThat(action(admin, user.id(), "deactivate").ok()).isTrue();
        assertThat(newPassword(session, CHOSEN).status()).isBetween(400, 499);
        assertThat(me(session)).isEqualTo(401);
        assertThat(action(admin, user.id(), "reactivate").ok()).isTrue();
        assertThat(passwordStatus(person.email(), CHOSEN)).isEqualTo(401);
        atCodeStep(person);
    }

    @Test
    void req_7_h_a_refused_password_can_be_corrected_without_another_code() throws Exception {
        SignedInUser admin = company("Corrected");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        rightCode(session, person);
        assertThat(newPassword(session, "eleven char").status()).isEqualTo(400);
        assertThat(newPassword(session, "a".repeat(129)).status()).isEqualTo(400);
        assertThat(newPassword(session, TEMPORARY).status()).isEqualTo(400);
        assertThat(me(session)).isEqualTo(401);
        assertThat(newPassword(session, CHOSEN).status()).isEqualTo(200);
        assertThat(me(session)).isEqualTo(200);
    }
}
