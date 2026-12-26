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

class Req15ReactivateTest extends Acceptance {

    @Test
    void req_15_a_a_reactivated_user_signs_in_as_before() throws Exception {
        SignedInUser admin = company("Back");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(action(admin, user.id(), "deactivate").ok()).isTrue();
        assertThat(action(admin, user.id(), "reactivate").ok()).isTrue();
        assertThat(me(signInAgain(user, person))).isEqualTo(200);
    }

    @Test
    void req_15_b_reactivating_an_active_user_adds_no_entry() throws Exception {
        SignedInUser admin = company("Already");
        SignedInUser user = staff(admin);
        assertThat(action(admin, user.id(), "reactivate").status()).isEqualTo(204);
        assertThat(log(admin)).isEmpty();
    }
}
