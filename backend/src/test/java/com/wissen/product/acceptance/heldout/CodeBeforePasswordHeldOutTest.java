package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.TemporaryWithAuthenticator;
import com.wissen.product.auth.SignedInUser;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class CodeBeforePasswordHeldOutTest extends TemporaryWithAuthenticator {

    @Test
    void req_7_c_five_wrong_codes_lock_the_temporary_password_too() throws Exception {
        SignedInUser admin = company("Five codes");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        for (int i = 0; i < 5; i++) {
            assertThat(code(session, wrongCode(person)).status()).isEqualTo(401);
        }
        assertThat(code(session, totp(person.secret())).status()).isEqualTo(401);
        assertThat(newPassword(session, CHOSEN).status()).isBetween(400, 499);
        assertThat(passwordStatus(person.email(), TEMPORARY)).isEqualTo(401);
    }

    @Test
    void req_7_d_an_admin_with_a_temporary_password_cannot_skip_the_code() throws Exception {
        SignedInUser admin = company("Admin skips");
        SignedInUser other = user(admin.companyId(), admin.role());
        Person person = withTemporaryPassword(admin, other);
        MockHttpSession session = atCodeStep(person);
        assertThat(newPassword(session, CHOSEN).status()).isBetween(400, 499);
        assertThat(me(session)).isEqualTo(401);
        // The code still leads on, in a new sign-in.
        MockHttpSession again = atCodeStep(person);
        rightCode(again, person);
        assertThat(newPassword(again, CHOSEN).status()).isEqualTo(200);
        assertThat(me(again)).isEqualTo(200);
    }

    @Test
    void req_8_c_a_used_recovery_code_does_not_open_the_new_password() throws Exception {
        SignedInUser admin = company("Used before");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        String one = person.recoveryCodes().get(3);
        assertThat(recovery(accepted(person.email(), OWN_PASSWORD, "CODE"), one).status())
                .isEqualTo(200);
        assertThat(temporaryPassword(admin, user.id(), TEMPORARY).ok()).isTrue();
        MockHttpSession session = atCodeStep(person);
        assertThat(recovery(session, one).status()).isEqualTo(401);
        assertThat(failedTries(user)).isEqualTo(1);
        assertThat(newPassword(session, CHOSEN).status()).isBetween(400, 499);
        atCodeStep(person);
    }
}
