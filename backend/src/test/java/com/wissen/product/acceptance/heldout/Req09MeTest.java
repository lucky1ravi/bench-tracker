package com.wissen.product.acceptance.heldout;

import com.wissen.product.acceptance.Acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req09MeTest extends Acceptance {

    @Test
    void req_9_a_a_recruiter_and_a_delivery_manager_get_their_name_and_role() throws Exception {
        SignedInUser admin = company("Home");
        for (String role : List.of("RECRUITER", "DELIVERY_MANAGER")) {
            String email = newEmail();
            assertThat(add(admin, "Asha Rao", email, role, TEMPORARY).status()).isEqualTo(201);
            MockHttpSession session = accepted(email, TEMPORARY, "NEW_PASSWORD");
            assertThat(newPassword(session, OWN_PASSWORD).status()).isEqualTo(200);
            setUp(session, email);
            Answer answer = send(get("/api/me").session(session));
            assertThat(answer.status()).isEqualTo(200);
            assertThat(JsonPath.<String>read(answer.body(), "$.name")).isEqualTo("Asha Rao");
            assertThat(JsonPath.<String>read(answer.body(), "$.role")).isEqualTo(role);
        }
    }
}
