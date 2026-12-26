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

class Req19NoDeleteTest extends Acceptance {

    @Test
    void req_19_b_a_request_to_delete_a_user_is_refused() throws Exception {
        SignedInUser admin = company("Keep");
        SignedInUser user = staff(admin);
        assertThat(send(delete("/api/team/" + user.id()).with(as(admin)).with(csrf())).status())
                .isBetween(400, 499);
        assertThat(listed(admin, user.id())).containsEntry("active", true);
    }
}
