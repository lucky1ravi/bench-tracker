package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.auth.SignedInUser;
import org.springframework.mock.web.MockHttpSession;

/** What the tests of a sign-in with a temporary password and an authenticator share. */
public abstract class TemporaryWithAuthenticator extends Acceptance {

    protected static final String CHOSEN = "the password chosen later";

    /** A user who had set up an authenticator and was then given a temporary password. */
    protected Person withTemporaryPassword(SignedInUser admin, SignedInUser user) throws Exception {
        Person person = signUp(user);
        assertThat(temporaryPassword(admin, user.id(), TEMPORARY).ok()).isTrue();
        forgetUsedCode(user);
        return person;
    }

    /** The session after the temporary password, which must lead to the code step. */
    protected MockHttpSession atCodeStep(Person person) throws Exception {
        return accepted(person.email(), TEMPORARY, "CODE");
    }

    protected void rightCode(MockHttpSession session, Person person) throws Exception {
        assertThat(code(session, totp(person.secret())).ok()).as("the right code").isTrue();
    }

    /** Six digits that the authenticator does not show now. */
    protected static String wrongCode(Person person) throws Exception {
        return "%06d".formatted((Integer.parseInt(totp(person.secret())) + 500_000) % 1_000_000);
    }

    protected int failedTries(SignedInUser user) {
        return scope.call(user.companyId(),
                () -> accounts.byId(user.id()).orElseThrow().failedSignIns());
    }

    protected int passwordStatus(String email, String password) throws Exception {
        return password(new MockHttpSession(), email, password).status();
    }
}
