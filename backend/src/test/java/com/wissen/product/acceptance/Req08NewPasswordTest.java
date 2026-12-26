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

class Req08NewPasswordTest extends Acceptance {

    private static String of(int length, char last) {
        return "a".repeat(length - 1) + last;
    }

    @Test
    void req_8_a_twelve_characters_are_accepted_and_the_temporary_one_stops() throws Exception {
        SignedInUser admin = company("Twelve");
        MockHttpSession session = accepted(email(admin), PASSWORD, "NEW_PASSWORD");
        assertThat(newPassword(session, "twelve chars").status()).isEqualTo(200);
        assertThat(password(new MockHttpSession(), email(admin), PASSWORD).status()).isEqualTo(401);
    }

    @Test
    void req_8_b_eleven_characters_the_temporary_one_and_129_are_refused() throws Exception {
        SignedInUser admin = company("Eleven");
        MockHttpSession session = accepted(email(admin), PASSWORD, "NEW_PASSWORD");
        assertThat(newPassword(session, "eleven char").status()).isEqualTo(400);
        assertThat(newPassword(session, PASSWORD).status()).isEqualTo(400);
        assertThat(newPassword(session, of(129, 'b')).status()).isEqualTo(400);
    }


    @Test
    void req_8_c_nothing_else_works_before_the_new_password() throws Exception {
        SignedInUser admin = company("Due");
        MockHttpSession session = accepted(email(admin), PASSWORD, "NEW_PASSWORD");
        assertThat(me(session)).isEqualTo(401);
        assertThat(send(get("/api/team").session(session)).status()).isEqualTo(401);
        assertThat(send(get("/api/sign-in/code-setup").session(session)).status())
                .isBetween(400, 499);
    }
}
