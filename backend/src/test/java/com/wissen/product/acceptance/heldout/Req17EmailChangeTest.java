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

class Req17EmailChangeTest extends Acceptance {

    @Test
    void req_17_a_an_email_change_ends_the_session() throws Exception {
        SignedInUser admin = company("Email out");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(change(admin, user.id(), Map.of("email", newEmail())).ok()).isTrue();
        assertThat(me(person.session())).isEqualTo(401);
    }

    @Test
    void req_17_a_a_temporary_password_ends_the_session() throws Exception {
        SignedInUser admin = company("Password change");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(temporaryPassword(admin, user.id(), TEMPORARY).ok()).isTrue();
        assertThat(me(person.session())).isEqualTo(401);
    }
}
