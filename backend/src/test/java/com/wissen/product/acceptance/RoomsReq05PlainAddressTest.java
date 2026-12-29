package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * An unencrypted address that is none of localhost, 127.0.0.1 and host.docker.internal.
 * It still leads to the stand-in, so a key that was sent would be seen.
 */
class RoomsReq05PlainAddressTest extends RoomsStandIn {

    @DynamicPropertySource
    static void unencryptedAddress(DynamicPropertyRegistry settings) {
        link(settings, "127.0.0.2", KEY);
    }

    @Test
    void req_5_d_no_key_is_sent_to_an_unencrypted_address() throws Exception {
        assertCannotBeLoaded(today(signedIn(Role.RECRUITER)));
        assertThat(RECEIVED).as("calls that reached the address").isEmpty();
    }
}
