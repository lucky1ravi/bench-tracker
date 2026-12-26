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

class Req25UserCsvTest extends Acceptance {

    @Test
    void req_25_a_the_file_holds_all_eight_with_their_state() throws Exception {
        SignedInUser admin = company("Eight");
        Map<String, String> emails = new LinkedHashMap<>();
        UUID off = null;
        for (int i = 7; i >= 1; i--) {
            String email = newEmail();
            Answer added = add(admin, "B person " + i, email, "RECRUITER", TEMPORARY);
            assertThat(added.status()).isEqualTo(201);
            off = UUID.fromString(JsonPath.read(added.body(), "$.id"));
            emails.put("B person " + i, email);
        }
        assertThat(action(admin, off, "deactivate").ok()).isTrue();
        List<List<String>> rows = csv(admin, "/api/team/csv", Map.of());
        assertThat(rows).hasSize(9);
        assertThat(rows).allSatisfy(row -> assertThat(row).hasSize(4));
        // "ADMIN", the admin's name, comes before every "B person".
        assertThat(rows.stream().skip(1).map(row -> row.get(0)).toList())
                .containsExactly("ADMIN", "B person 1", "B person 2", "B person 3",
                        "B person 4", "B person 5", "B person 6", "B person 7");
        for (List<String> row : rows.subList(2, 9)) {
            assertThat(row.get(1)).isEqualTo(emails.get(row.get(0)));
            assertThat(row.get(2)).isEqualToIgnoringCase("Recruiter");
        }
        assertThat(rows.get(2).get(3)).containsIgnoringCase("deactivated");
        assertThat(rows.get(3).get(3)).isEqualToIgnoringCase("active");
    }

    @Test
    void req_25_b_a_non_admin_is_refused_the_file() throws Exception {
        SignedInUser user = staff(company("No file"));
        assertThat(download(user, "/api/team/csv", Map.of()).status()).isEqualTo(403);
    }
}
