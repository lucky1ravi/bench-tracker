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

class Req10AdminOnlyTest extends Acceptance {

    private static final List<String> PATHS = List.of("/api/team", "/api/history", "/api/team/csv", "/api/history/csv");

    @Test
    void req_10_a_a_recruiter_is_refused_every_list_and_file() throws Exception {
        Member recruiter = member(company("Ten a"), "RECRUITER");
        for (String path : PATHS) {
            assertThat(send(get(path).session(recruiter.session())).status()).as(path).isEqualTo(403);
        }
    }

    @Test
    void req_10_b_without_sign_in_every_list_and_file_is_refused() throws Exception {
        for (String path : PATHS) {
            assertThat(send(get(path)).status()).as(path).isEqualTo(401);
        }
    }

    @Test
    void req_10_c_a_delivery_manager_cannot_add_or_change_a_user() throws Exception {
        SignedInUser admin = company("Ten c");
        Member manager = member(admin, "DELIVERY_MANAGER");
        String email = newEmail();
        assertThat(write(manager, post("/api/team"), Map.of("name", "Eve", "email", email,
                "role", "ADMIN", "temporaryPassword", TEMPORARY))).isEqualTo(403);
        assertThat(write(manager, patch("/api/team/" + manager.id()), Map.of("role", "ADMIN")))
                .isEqualTo(403);
        assertThat(write(manager, post("/api/team/" + admin.id() + "/temporary-password"),
                Map.of("temporaryPassword", TEMPORARY))).isEqualTo(403);
        assertThat(write(manager, post("/api/team/" + admin.id() + "/reset-authenticator"),
                Map.of())).isEqualTo(403);
        assertThat(listed(admin, manager.id()).get("role")).isEqualTo("DELIVERY_MANAGER");
    }

    private int write(Member member,
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
            Map<String, String> body) throws Exception {
        return send(request.session(member.session()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json(body))).status();
    }
}
