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

class Req16TemporaryPasswordTest extends Acceptance {

    @Test
    void req_16_a_the_old_password_stops_and_the_temporary_one_must_be_replaced() throws Exception {
        SignedInUser admin = company("Temp");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(temporaryPassword(admin, user.id(), "twelve chars").ok()).isTrue();
        assertThat(password(new MockHttpSession(), person.email(), OWN_PASSWORD).status())
                .isEqualTo(401);
        accepted(person.email(), "twelve chars", "NEW_PASSWORD");
    }

    @Test
    void req_16_b_eleven_characters_are_refused_and_the_old_password_works() throws Exception {
        SignedInUser admin = company("Temp short");
        SignedInUser user = staff(admin);
        assertThat(temporaryPassword(admin, user.id(), "eleven char").status()).isEqualTo(400);
        accepted(email(user), PASSWORD, "NEW_PASSWORD");
    }

    @Test
    void req_16_c_an_admin_cannot_set_their_own_temporary_password() throws Exception {
        SignedInUser admin = company("Temp own");
        assertThat(temporaryPassword(admin, admin.id(), TEMPORARY).status()).isEqualTo(409);
        accepted(email(admin), PASSWORD, "NEW_PASSWORD");
    }
}
