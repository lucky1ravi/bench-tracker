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

class Req23SystemTest extends Acceptance {

    @Test
    void req_23_a_the_person_filter_also_finds_the_system() throws Exception {
        SignedInUser admin = company("System who");
        SignedInUser user = staff(admin);
        assertThat(change(admin, user.id(), Map.of("name", "Renamed")).ok()).isTrue();
        for (int i = 0; i < 5; i++) {
            password(new MockHttpSession(), email(user), "a wrong password");
        }
        List<Entry> system = log(admin, Map.of("who", "system"));
        assertThat(system).hasSize(1);
        assertThat(system.getFirst().who()).isEqualTo("System");
        assertThat(log(admin, Map.of("who", admin.id().toString()))).hasSize(1);
    }
}
