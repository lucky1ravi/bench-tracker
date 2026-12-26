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

class Req22PagesTest extends Acceptance {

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

    /** The entries of one page: the longest list in the answer, whatever it is called. */
    private static List<?> longestList(Object node) {
        List<?> best = node instanceof List<?> list ? list : List.of();
        Collection<?> children = node instanceof Map<?, ?> map ? map.values() : best;
        for (Object child : children) {
            List<?> found = longestList(child);
            if (found.size() > best.size()) {
                best = found;
            }
        }
        return best;
    }

    @Test
    void req_22_a_120_entries_come_newest_first_in_pages_of_50() throws Exception {
        SignedInUser admin = withEntries("Pages", 120);
        List<Integer> sizes = new ArrayList<>();
        List<String> pages = new ArrayList<>();
        for (String page : List.of("1", "2", "3")) {
            Answer answer = download(admin, "/api/history", Map.of("page", page));
            assertThat(answer.status()).isEqualTo(200);
            pages.add(answer.body());
            sizes.add(longestList(JsonPath.read(answer.body(), "$")).size());
        }
        assertThat(sizes).containsExactly(50, 50, 20);
        assertThat(pages.get(0)).contains("Name 120", "Name 071").doesNotContain("Name 069");
        assertThat(pages.get(2)).contains("Name 001").doesNotContain("Name 022");
    }
}
