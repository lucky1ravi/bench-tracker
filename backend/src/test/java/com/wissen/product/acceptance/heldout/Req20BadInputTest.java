package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;
import com.wissen.product.acceptance.Acceptance;
import com.wissen.product.acceptance.SetupRun;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req20BadInputTest extends Acceptance {
    @Test
    void req_20_c_unreadable_passwords_stop_setup_without_showing_them() throws Exception {
        SetupRun run = SetupRun.fresh(databasePort());
        // A quotation mark is missing before the password.
        SetupRun.Result result = run.start("{\"a@example.com\":known-secret-password-77\"}");
        assertThat(result.ended()).as("setup ends by itself").isTrue();
        assertThat(result.exit()).isNotZero();
        assertThat(result.output()).contains("SETUP_PASSWORDS")
                .doesNotContain("known-secret-password-77");
        assertThat(run.users()).isEmpty();
    }
}
