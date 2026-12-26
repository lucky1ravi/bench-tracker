package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;
import com.wissen.product.acceptance.Acceptance;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req24FilteredCsvTest extends Acceptance {
    @Test
    void req_24_a_the_file_holds_only_what_the_filter_matches() throws Exception {
        SignedInUser admin = company("Filtered file");
        SignedInUser other = user(admin.companyId(), com.wissen.product.account.Role.ADMIN);
        UUID target = staff(admin).id();
        assertThat(change(admin, target, Map.of("name", "By first")).ok()).isTrue();
        assertThat(change(other, target, Map.of("name", "By second")).ok()).isTrue();
        List<Entry> entries = log(admin, Map.of("who", other.id().toString()));
        assertThat(entries).extracting(Entry::newValue).containsExactly("By second");
    }
}
