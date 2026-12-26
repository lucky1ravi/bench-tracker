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

class Req27UnchangedLogTest extends Acceptance {

    @Test
    void req_27_b_no_request_edits_or_deletes_an_entry() throws Exception {
        SignedInUser admin = company("Final");
        SignedInUser user = staff(admin);
        assertThat(action(admin, user.id(), "deactivate").ok()).isTrue();
        long id = scope.call(admin.companyId(),
                () -> database.sql("SELECT max(id) FROM history").query(Long.class).single());
        for (var request : List.of(delete("/api/history/" + id), put("/api/history/" + id),
                patch("/api/history/" + id), delete("/api/history"))) {
            assertThat(send(request.with(as(admin)).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).status())
                    .isBetween(400, 499);
        }
        assertThat(scope.call(admin.companyId(),
                () -> database.sql("SELECT count(*) FROM history WHERE id = :id").param("id", id)
                        .query(Long.class).single())).isEqualTo(1);
    }
}
