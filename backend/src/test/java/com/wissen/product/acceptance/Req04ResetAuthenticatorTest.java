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

class Req04ResetAuthenticatorTest extends Acceptance {

    @Test
    void req_4_a_reset_removes_authenticator_and_codes_and_keeps_the_password() throws Exception {
        SignedInUser admin = company("Lost");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(action(admin, user.id(), "reset-authenticator").ok()).isTrue();
        MockHttpSession session = accepted(person.email(), OWN_PASSWORD, "SET_UP_CODE");
        assertThat(recovery(session, person.recoveryCodes().getFirst()).status())
                .isNotEqualTo(200);
        Person fresh = setUp(session, person.email());
        assertThat(fresh.secret()).isNotEqualTo(person.secret());
    }

    @Test
    void req_4_b_reset_ends_the_signed_in_session() throws Exception {
        SignedInUser admin = company("Lost session");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(action(admin, user.id(), "reset-authenticator").ok()).isTrue();
        assertThat(me(person.session())).isEqualTo(401);
    }

    @Test
    void req_4_c_an_admin_cannot_reset_their_own_authenticator() throws Exception {
        SignedInUser admin = company("Own reset");
        Person person = signUp(admin);
        assertThat(action(admin, admin.id(), "reset-authenticator").status()).isEqualTo(409);
        assertThat(me(person.session())).isEqualTo(200);
        accepted(person.email(), OWN_PASSWORD, "CODE");
    }
}
