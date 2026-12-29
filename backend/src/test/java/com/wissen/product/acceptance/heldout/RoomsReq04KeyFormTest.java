package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.acceptance.RoomsStandIn;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Long enough, but with a space in it: that counts as no key. */
class RoomsReq04KeyFormTest extends RoomsStandIn {

    @DynamicPropertySource
    static void keyWithASpace(DynamicPropertyRegistry settings) {
        link(settings, "localhost", "made-up key-for-tests-only-000001");
    }

    @Test
    void req_4_b_a_key_with_a_space_is_not_sent() throws Exception {
        assertCannotBeLoaded(today(signedIn(Role.RECRUITER)));
        assertThat(RECEIVED).isEmpty();
    }
}
