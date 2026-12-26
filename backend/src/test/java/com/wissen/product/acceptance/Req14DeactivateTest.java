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

class Req14DeactivateTest extends Acceptance {

    @Test
    void req_14_a_a_deactivated_user_is_out_at_once_and_cannot_sign_in() throws Exception {
        SignedInUser admin = company("Off");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(action(admin, user.id(), "deactivate").ok()).isTrue();
        assertThat(me(person.session())).isEqualTo(401);
        assertThat(password(new MockHttpSession(), person.email(), OWN_PASSWORD).status())
                .isEqualTo(401);
    }

    @Test
    void req_14_b_a_second_deactivation_adds_no_entry() throws Exception {
        SignedInUser admin = company("Twice");
        SignedInUser user = staff(admin);
        assertThat(action(admin, user.id(), "deactivate").status()).isEqualTo(204);
        assertThat(action(admin, user.id(), "deactivate").status()).isEqualTo(204);
        assertThat(listed(admin, user.id())).containsEntry("active", false);
        assertThat(log(admin)).hasSize(1);
    }
}
