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

class Req12NoMemberTest extends Acceptance {

    @Test
    void req_12_c_the_old_member_role_can_no_longer_be_given() throws Exception {
        SignedInUser admin = company("No member");
        assertThat(add(admin, "Asha", newEmail(), "MEMBER", TEMPORARY).status()).isEqualTo(400);
    }

    @Test
    void req_12_c_a_name_of_101_characters_is_refused() throws Exception {
        SignedInUser admin = company("Long name");
        assertThat(add(admin, "n".repeat(101), newEmail(), "ADMIN", TEMPORARY).status())
                .isEqualTo(400);
        assertThat(add(admin, "n".repeat(100), newEmail(), "ADMIN", TEMPORARY).status())
                .isEqualTo(201);
    }
}
