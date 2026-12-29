package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** A new key of exactly 32 characters, at 127.0.0.1. */
class RoomsReq04NewKeyTest extends RoomsStandIn {

    private static final String NEW_KEY = "new-made-up-key-0123456789-abcde";

    @DynamicPropertySource
    static void newKey(DynamicPropertyRegistry settings) {
        link(settings, "127.0.0.1", NEW_KEY);
    }

    @Test
    void req_4_a_the_key_that_is_set_is_the_one_sent() throws Exception {
        assertThat(NEW_KEY).hasSize(32);

        Answer answer = today(signedIn(Role.RECRUITER));

        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
        assertThat(RECEIVED).hasSize(1);
        assertThat(RECEIVED.getFirst().authorization()).isEqualTo(List.of("Bearer " + NEW_KEY));
    }
}
