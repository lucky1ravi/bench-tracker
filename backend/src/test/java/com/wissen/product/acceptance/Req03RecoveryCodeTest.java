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

class Req03RecoveryCodeTest extends Acceptance {

    @Test
    void req_3_b_an_unused_recovery_code_signs_in_past_the_code_step() throws Exception {
        SignedInUser admin = company("Codes");
        Person person = signUp(admin);
        assertThat(person.recoveryCodes()).hasSize(10).doesNotHaveDuplicates();
        MockHttpSession session = accepted(person.email(), OWN_PASSWORD, "CODE");
        assertThat(recovery(session, person.recoveryCodes().getFirst()).status()).isEqualTo(200);
    }

    @Test
    void req_3_c_a_used_recovery_code_is_refused() throws Exception {
        SignedInUser admin = company("Used code");
        Person person = signUp(admin);
        String one = person.recoveryCodes().getFirst();
        assertThat(recovery(accepted(person.email(), OWN_PASSWORD, "CODE"), one).status())
                .isEqualTo(200);
        assertThat(recovery(accepted(person.email(), OWN_PASSWORD, "CODE"), one).status())
                .isNotEqualTo(200);
    }
}
