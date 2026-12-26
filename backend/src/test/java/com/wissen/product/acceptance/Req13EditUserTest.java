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

class Req13EditUserTest extends Acceptance {

    @Test
    void req_13_a_a_new_name_shows_and_the_user_stays_signed_in() throws Exception {
        SignedInUser admin = company("Rename");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        Object role = listed(admin, user.id()).get("role");
        assertThat(change(admin, user.id(), Map.of("name", "New Name")).ok()).isTrue();
        assertThat(listed(admin, user.id())).containsEntry("name", "New Name")
                .containsEntry("role", role).containsEntry("email", person.email());
        assertThat(me(person.session())).isEqualTo(200);
    }

    @Test
    void req_13_b_an_email_in_use_is_refused_and_nothing_changes() throws Exception {
        SignedInUser admin = company("Taken");
        SignedInUser user = staff(admin);
        String before = email(user);
        Answer answer = change(admin, user.id(),
                Map.of("name", "Other", "email", email(admin).toUpperCase(Locale.ROOT)));
        assertThat(answer.status()).isEqualTo(409);
        assertThat(listed(admin, user.id())).containsEntry("email", before)
                .doesNotContainEntry("name", "Other");
    }

    @Test
    void req_13_c_after_an_email_change_only_the_new_one_signs_in() throws Exception {
        SignedInUser admin = company("Email");
        SignedInUser user = staff(admin);
        String before = email(user);
        String after = newEmail();
        assertThat(change(admin, user.id(), Map.of("email", after)).ok()).isTrue();
        assertThat(password(new MockHttpSession(), before, PASSWORD).status()).isEqualTo(401);
        accepted(after, PASSWORD, "NEW_PASSWORD");
    }
}
