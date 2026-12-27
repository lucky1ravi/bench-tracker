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
    void req_7_a_the_old_password_stops_and_the_temporary_one_is_taken() throws Exception {
        SignedInUser admin = company("Temp");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(temporaryPassword(admin, user.id(), "twelve chars").ok()).isTrue();
        assertThat(password(new MockHttpSession(), person.email(), OWN_PASSWORD).status())
                .isEqualTo(401);
        // Which step comes next is REQ-7's business (CodeBeforePasswordTest).
        assertThat(password(new MockHttpSession(), person.email(), "twelve chars").status())
                .isEqualTo(200);
    }

    @Test
    void req_7_a_a_temporary_password_of_eleven_characters_is_refused() throws Exception {
        SignedInUser admin = company("Temp short");
        SignedInUser user = staff(admin);
        assertThat(temporaryPassword(admin, user.id(), "eleven char").status()).isEqualTo(400);
        accepted(email(user), PASSWORD, "NEW_PASSWORD");
    }

    @Test
    void req_7_a_an_admin_cannot_set_their_own_temporary_password() throws Exception {
        SignedInUser admin = company("Temp own");
        assertThat(temporaryPassword(admin, admin.id(), TEMPORARY).status()).isEqualTo(409);
        accepted(email(admin), PASSWORD, "NEW_PASSWORD");
    }
}
