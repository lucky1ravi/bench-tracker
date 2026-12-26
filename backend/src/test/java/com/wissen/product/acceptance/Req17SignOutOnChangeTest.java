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

class Req17SignOutOnChangeTest extends Acceptance {

    @Test
    void req_17_a_a_role_change_ends_the_session() throws Exception {
        SignedInUser admin = company("Role");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        assertThat(change(admin, user.id(), Map.of("role", "DELIVERY_MANAGER")).ok()).isTrue();
        assertThat(me(person.session())).isEqualTo(401);
    }

}
