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

class Req11UserListTest extends Acceptance {

    @Test
    void req_11_a_thirty_users_are_listed_by_name_with_role_and_state() throws Exception {
        SignedInUser admin = company("Thirty");
        for (int i = 29; i >= 1; i--) {
            assertThat(add(admin, "Person %02d".formatted(i), newEmail(), "RECRUITER", TEMPORARY)
                    .status()).isEqualTo(201);
        }
        Answer answer = send(get("/api/team").with(as(admin)));
        List<String> names = JsonPath.read(answer.body(), "$[*].name");
        assertThat(names).hasSize(30).isSortedAccordingTo(String.CASE_INSENSITIVE_ORDER);
        assertThat(JsonPath.<List<String>>read(answer.body(), "$[*].email")).hasSize(30);
        assertThat(JsonPath.<List<String>>read(answer.body(), "$[?(@.role == 'RECRUITER')].name"))
                .hasSize(29);
        assertThat(JsonPath.<List<Boolean>>read(answer.body(), "$[*].active")).containsOnly(true);
    }
}
