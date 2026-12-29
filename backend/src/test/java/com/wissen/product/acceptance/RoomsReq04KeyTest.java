package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The key before it is set: in production the secret then holds "not-set". */
class RoomsReq04KeyTest extends RoomsStandIn {

    @DynamicPropertySource
    static void keyNotSetYet(DynamicPropertyRegistry settings) {
        link(settings, "localhost", "not-set");
    }

    @Test
    void req_4_b_with_no_usable_key_the_app_starts_people_sign_in_and_no_call_is_made()
            throws Exception {
        SignedInUser admin = company("No key yet");
        MockHttpSession recruiter = signUp(user(admin.companyId(), Role.RECRUITER)).session();
        assertThat(me(recruiter)).isEqualTo(200);

        assertCannotBeLoaded(today(recruiter));
        assertThat(RECEIVED).as("calls to Room Booking").isEmpty();
    }
}
