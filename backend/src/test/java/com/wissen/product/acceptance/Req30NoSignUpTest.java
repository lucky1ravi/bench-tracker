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

class Req30NoSignUpTest extends Acceptance {

    @Test
    void req_30_b_a_stranger_cannot_create_a_user() throws Exception {
        String email = newEmail();
        Answer answer = send(post("/api/team").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "Eve", "email", email, "role", "ADMIN",
                        "temporaryPassword", TEMPORARY))));
        assertThat(answer.status()).isEqualTo(401);
        assertThat(accounts.companyOfEmail(email)).isEmpty();
    }
}
