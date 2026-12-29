package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Neither an address nor a key is set, as on a computer that never heard of Room Booking. */
class RoomsReq13NotSetUpTest extends RoomsStandIn {

    @DynamicPropertySource
    static void nothingSet(DynamicPropertyRegistry settings) {
        fewConnections(settings);
    }

    @Test
    void req_13_c_with_no_address_and_key_the_list_cannot_be_loaded() throws Exception {
        assertCannotBeLoaded(today(signedIn(Role.ADMIN)));
        assertThat(RECEIVED).isEmpty();
    }
}
