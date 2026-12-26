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

class Req23FilterTest extends Acceptance {

    /** Makes one change and moves its log entry to a fixed moment. */
    private void changeAt(SignedInUser admin, UUID user, String name, String moment)
            throws Exception {
        assertThat(change(admin, user, Map.of("name", name)).ok()).isTrue();
        // Only this connection skips the rule that entries stay as they are.
        asOwner("SET session_replication_role = replica; UPDATE history SET happened_at = '"
                + moment + "' WHERE id = (SELECT max(id) FROM history WHERE company_id = '"
                + admin.companyId() + "')");
    }

    private static List<String> names(List<Entry> entries) {
        return entries.stream().map(Entry::newValue).toList();
    }

    @Test
    void req_23_a_all_filters_apply_together() throws Exception {
        SignedInUser admin = company("Filter");
        SignedInUser other = user(admin.companyId(), com.wissen.product.account.Role.ADMIN);
        UUID target = staff(admin).id();
        changeAt(admin, target, "Day one", "2020-03-01T12:00:00Z");
        changeAt(admin, target, "Day two", "2020-03-02T00:00:00Z");
        changeAt(other, target, "Other admin", "2020-03-02T12:00:00Z");
        changeAt(admin, target, "Day three", "2020-03-03T00:00:00Z");
        Map<String, String> filter = new HashMap<>(Map.of("who", admin.id().toString(),
                "from", "2020-03-02T00:00:00Z", "before", "2020-03-03T00:00:00Z"));
        assertThat(names(log(admin, filter))).containsExactly("Day two");
        // The screen may name the kind as it is stored or as it is shown.
        filter.put("kind", "USER");
        List<Entry> found = log(admin, filter);
        if (found.isEmpty()) {
            filter.put("kind", "User");
            found = log(admin, filter);
        }
        assertThat(names(found)).containsExactly("Day two");
        filter.put("kind", "NOSUCHKIND");
        assertThat(log(admin, filter)).isEmpty();
    }

    @Test
    void req_23_c_a_from_date_after_the_to_date_is_refused() throws Exception {
        SignedInUser admin = company("Dates");
        Answer answer = download(admin, "/api/history",
                Map.of("from", "2020-03-05T00:00:00Z", "before", "2020-03-02T00:00:00Z"));
        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.body()).contains("DATES_WRONG");
    }
}
