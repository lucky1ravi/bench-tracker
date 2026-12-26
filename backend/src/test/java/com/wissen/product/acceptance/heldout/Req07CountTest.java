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

class Req07CountTest extends Acceptance {

    @Test
    void req_7_a_wrong_passwords_and_codes_count_together() throws Exception {
        SignedInUser admin = company("Together");
        Person person = signUp(admin);
        for (int i = 0; i < 3; i++) {
            password(new MockHttpSession(), person.email(), "a wrong password");
        }
        MockHttpSession session = accepted(person.email(), OWN_PASSWORD, "CODE");
        String right = totp(person.secret());
        String wrong = "%06d".formatted((Integer.parseInt(right) + 500_000) % 1_000_000);
        assertThat(code(session, wrong).status()).isEqualTo(401);
        assertThat(code(session, wrong).status()).isEqualTo(401);
        assertThat(password(new MockHttpSession(), person.email(), OWN_PASSWORD).status())
                .isEqualTo(401);
    }

}
