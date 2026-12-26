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

class Req01SignInMessageTest extends Acceptance {

    private static final String MESSAGE =
            "Sign-in failed. Check your details, or try again in 15 minutes.";

    @Test
    void req_1_b_wrong_password_and_unknown_email_get_the_one_message() throws Exception {
        SignedInUser admin = company("Message");
        Answer wrong = password(new MockHttpSession(), email(admin), "a wrong password");
        Answer unknown = password(new MockHttpSession(), newEmail(), PASSWORD);
        assertThat(wrong.status()).isEqualTo(401);
        assertThat(unknown.status()).isEqualTo(401);
        assertThat(JsonPath.<String>read(wrong.body(), "$.detail")).isEqualTo(MESSAGE);
        assertThat(JsonPath.<String>read(unknown.body(), "$.detail")).isEqualTo(MESSAGE);
    }

    @Test
    void req_1_c_a_deactivated_user_gets_the_one_message() throws Exception {
        SignedInUser admin = company("Gone");
        SignedInUser user = staff(admin);
        assertThat(action(admin, user.id(), "deactivate").ok()).isTrue();
        Answer answer = password(new MockHttpSession(), email(user), PASSWORD);
        assertThat(answer.status()).isEqualTo(401);
        assertThat(JsonPath.<String>read(answer.body(), "$.detail"))
                .isEqualTo("Sign-in failed. Check your details, or try again in 15 minutes.");
    }
}
