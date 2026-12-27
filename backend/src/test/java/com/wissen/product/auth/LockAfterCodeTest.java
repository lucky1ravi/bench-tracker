package com.wissen.product.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.TemporaryWithAuthenticator;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/** A lock that starts between the code and the new password still holds. */
class LockAfterCodeTest extends TemporaryWithAuthenticator {

    @Test
    void aLockedAccountCannotSaveTheNewPassword() throws Exception {
        SignedInUser admin = company("Locked after code");
        SignedInUser user = staff(admin);
        Person person = withTemporaryPassword(admin, user);
        MockHttpSession session = atCodeStep(person);
        rightCode(session, person);

        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(passwordStatus(person.email(), "a wrong password")).isEqualTo(401);
        }

        assertThat(newPassword(session, CHOSEN).status()).isEqualTo(401);
        assertThat(me(session)).isEqualTo(401);
        assertThat(scope.call(user.companyId(),
                () -> accounts.byId(user.id()).orElseThrow().mustChangePassword())).isTrue();
    }
}
