package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;
import com.wissen.product.acceptance.Acceptance;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req17OldSessionTest extends Acceptance {

    @Test
    void req_17_a_an_old_session_stays_ended_after_reactivation() throws Exception {
        SignedInUser admin = company("Stays out");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        MockHttpSession half = accepted(person.email(), OWN_PASSWORD, "CODE");
        assertThat(action(admin, user.id(), "deactivate").ok()).isTrue();
        assertThat(action(admin, user.id(), "reactivate").ok()).isTrue();
        assertThat(me(person.session())).isEqualTo(401);
        forgetUsedCode(user);
        assertThat(code(half, totp(person.secret())).status()).isEqualTo(401);
    }
}
