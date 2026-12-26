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

class Req24LogCsvTest extends Acceptance {

    /** An admin's company with this many log entries, the last one "Name <count>". */
    private SignedInUser withEntries(String company, int count) throws Exception {
        SignedInUser admin = company(company);
        SignedInUser user = staff(admin);
        for (int i = 1; i <= count; i++) {
            assertThat(change(admin, user.id(), Map.of("name", "Name %03d".formatted(i))).ok())
                    .isTrue();
        }
        return admin;
    }

    @Test
    void req_24_a_the_file_holds_all_120_newest_first_in_utc() throws Exception {
        SignedInUser admin = withEntries("File", 120);
        List<Entry> entries = log(admin);
        assertThat(entries).hasSize(120);
        for (int i = 0; i < 120; i++) {
            assertThat(entries.get(i).newValue()).isEqualTo("Name %03d".formatted(120 - i));
            assertThat(entries.get(i).time()).matches(".*(Z|UTC)");
        }
    }

    @Test
    void req_24_b_no_match_gives_only_the_header_row() throws Exception {
        SignedInUser admin = withEntries("Header", 2);
        List<List<String>> rows = csv(admin, "/api/history/csv",
                Map.of("from", "2001-01-01T00:00:00Z", "before", "2001-01-02T00:00:00Z"));
        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst()).hasSize(7);
    }
}
