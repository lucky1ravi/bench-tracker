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

class Req10ManagerReadsTest extends Acceptance {
    @Test
    void req_10_a_a_delivery_manager_is_refused_a_filtered_log_and_the_user_file() throws Exception {
        SignedInUser admin = company("Manager reads");
        MockHttpSession manager = member(admin, "DELIVERY_MANAGER").session();
        for (String path : List.of("/api/history?page=1", "/api/history/csv?who=system",
                "/api/team/csv")) {
            assertThat(send(get(path).session(manager)).status()).as(path).isEqualTo(403);
        }
    }
}
