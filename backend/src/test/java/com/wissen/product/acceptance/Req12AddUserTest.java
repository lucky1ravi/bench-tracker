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

class Req12AddUserTest extends Acceptance {

    @Test
    void req_12_a_a_delivery_manager_is_added_as_active() throws Exception {
        SignedInUser admin = company("Add");
        String email = newEmail();
        Answer answer = add(admin, "Asha", email, "DELIVERY_MANAGER", "twelve chars");
        assertThat(answer.status()).isEqualTo(201);
        Map<String, Object> user = listed(admin, UUID.fromString(JsonPath.read(answer.body(), "$.id")));
        assertThat(user).containsEntry("role", "DELIVERY_MANAGER").containsEntry("active", true)
                .containsEntry("email", email);
    }

    @Test
    void req_12_b_an_email_in_other_capitals_is_in_use() throws Exception {
        SignedInUser admin = company("Capitals");
        Answer answer = add(admin, "Asha", email(admin).toUpperCase(Locale.ROOT), "ADMIN", TEMPORARY);
        assertThat(answer.status()).isEqualTo(409);
        assertThat(answer.body()).contains("EMAIL_IN_USE");
    }


    @Test
    void req_12_c_wrong_input_adds_nobody() throws Exception {
        SignedInUser admin = company("Wrong input");
        assertThat(add(admin, "", newEmail(), "ADMIN", TEMPORARY).status()).isEqualTo(400);
        assertThat(add(admin, "Asha", "not an address", "ADMIN", TEMPORARY).status()).isEqualTo(400);
        assertThat(add(admin, "Asha", newEmail(), "ADMIN", "eleven char").status()).isEqualTo(400);
        assertThat(adminPost(admin, "/api/team", Map.of("name", "Asha", "email", newEmail(),
                "temporaryPassword", TEMPORARY)).status()).isEqualTo(400);
        Answer list = send(get("/api/team").with(as(admin)));
        assertThat(JsonPath.<List<Object>>read(list.body(), "$")).hasSize(1);
    }
}
