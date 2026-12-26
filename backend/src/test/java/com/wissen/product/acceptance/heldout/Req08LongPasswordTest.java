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

class Req08LongPasswordTest extends Acceptance {
    private static String of(int length, char last) {
        return "a".repeat(length - 1) + last;
    }

    @Test
    void req_8_b_128_characters_are_accepted_and_every_one_counts() throws Exception {
        SignedInUser admin = company("Long");
        MockHttpSession session = accepted(email(admin), PASSWORD, "NEW_PASSWORD");
        assertThat(newPassword(session, of(128, 'b')).status()).isEqualTo(200);
        assertThat(password(new MockHttpSession(), email(admin), of(128, 'c')).status())
                .isEqualTo(401);
        assertThat(password(new MockHttpSession(), email(admin), of(128, 'b')).status())
                .isEqualTo(200);
    }
}
