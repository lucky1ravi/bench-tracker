package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.auth.SignedInUser;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/** REQ-8: a recovery code may take the place of the code before the new password. */
class RecoveryBeforePasswordTest extends TemporaryWithAuthenticator {

    @Test
    void req_8_a_a_recovery_code_leads_to_the_new_password_and_then_signs_in() throws Exception {
        SignedInUser admin = company("No phone");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        assertThat(recovery(session, person.recoveryCodes().get(0)).ok()).isTrue();
        assertThat(me(session)).as("not signed in before the new password").isEqualTo(401);
        assertThat(newPassword(session, CHOSEN).status()).isEqualTo(200);
        assertThat(me(session)).isEqualTo(200);
    }

    @Test
    void req_8_b_a_recovery_code_is_spent_even_when_the_user_stops() throws Exception {
        SignedInUser admin = company("Spent");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        String one = person.recoveryCodes().get(0);
        MockHttpSession first = atCodeStep(person);
        assertThat(recovery(first, one).ok()).isTrue();
        assertThat(me(first)).isEqualTo(401);
        // The temporary password still works, and the code does not.
        assertThat(recovery(atCodeStep(person), one).status()).isEqualTo(401);
    }

    @Test
    void req_8_c_a_wrong_recovery_code_does_not_open_the_new_password() throws Exception {
        SignedInUser admin = company("Wrong recovery");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        assertThat(recovery(session, "AAAA-AAAA-AAAA-AAAA").status()).isEqualTo(401);
        assertThat(failedTries(user)).isEqualTo(1);
        assertThat(newPassword(session, CHOSEN).status()).isBetween(400, 499);
        assertThat(me(session)).isEqualTo(401);
        atCodeStep(person);
    }

    @Test
    void req_8_d_a_refused_password_needs_no_second_recovery_code() throws Exception {
        SignedInUser admin = company("One code");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        assertThat(recovery(session, person.recoveryCodes().get(0)).ok()).isTrue();
        assertThat(newPassword(session, "eleven char").status()).isEqualTo(400);
        assertThat(newPassword(session, CHOSEN).status()).isEqualTo(200);
        assertThat(me(session)).isEqualTo(200);
    }
}
