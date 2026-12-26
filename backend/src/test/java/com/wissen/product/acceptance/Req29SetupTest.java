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

class Req29SetupTest extends Acceptance {

    @Test
    void req_29_a_b_d_setup_makes_the_eight_users_with_the_supplied_passwords() throws Exception {
        SetupRun run = SetupRun.fresh(databasePort());
        Map<String, String> supplied = run.complete();
        List<Map<String, Object>> users = run.users();
        assertThat(users).hasSize(8);
        assertThat(users).filteredOn(u -> u.get("role").equals("ADMIN")).hasSize(2)
                .allSatisfy(u -> assertThat(u.get("active")).isEqualTo(true));
        assertThat(users).filteredOn(u -> u.get("role").equals("RECRUITER")).hasSize(3);
        assertThat(users).filteredOn(u -> u.get("role").equals("DELIVERY_MANAGER")).hasSize(3);
        assertThat(users).filteredOn(u -> u.get("active").equals(false)).hasSize(1);
        assertThat(users).allSatisfy(u -> {
            String email = (String) u.get("email");
            assertThat(email).endsWith("@example.com");
            assertThat((String) u.get("name")).isNotBlank();
            assertThat(u.get("must_change_password")).isEqualTo(true);
            assertThat(passwords.matches(supplied.get(email), (String) u.get("password_hash")))
                    .isTrue();
        });
    }

    @Test
    void req_29_c_running_setup_again_adds_nobody_and_keeps_changes() throws Exception {
        SetupRun run = SetupRun.fresh(databasePort());
        Map<String, String> supplied = run.complete();
        run.asOwner("UPDATE users SET name = 'Changed Since' WHERE role = 'ADMIN'");
        List<Map<String, Object>> before = run.users();
        run.start(json(supplied));
        assertThat(run.users()).isEqualTo(before);
    }
}
