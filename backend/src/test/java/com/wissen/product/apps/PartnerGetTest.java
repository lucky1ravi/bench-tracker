package com.wissen.product.apps;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PartnerGetTest {

    @ParameterizedTest
    @ValueSource(strings = {"https://rooms.example.com", "https://rooms.example.com/",
            "http://localhost:8081", "http://127.0.0.1:8081", "http://host.docker.internal:8081"})
    void a_key_may_go_to_an_encrypted_address_or_to_this_computer(String base) throws Exception {
        assertThat(PartnerGet.address(base, "/api/apps/x").getPath()).isEqualTo("/api/apps/x");
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://rooms.example.com", "http://localhost.example.com",
            "http://localhost@rooms.example.com", "ftp://localhost", "rooms.example.com", "not an address"})
    void a_key_goes_nowhere_else(String base) {
        assertThatThrownBy(() -> PartnerGet.address(base, "/api/apps/x"))
                .isInstanceOf(PartnerGet.Failed.class)
                .hasMessage("unusable address");
    }

    @Test
    void a_key_with_a_space_a_line_break_or_too_few_characters_is_not_used() {
        for (String key : new String[] {"a".repeat(31), "a".repeat(31) + " b", "a".repeat(32) + "\n",
                "é".repeat(32)}) {
            assertThatThrownBy(() -> PartnerGet.usable(key))
                    .isInstanceOf(PartnerGet.Failed.class)
                    .hasMessage("unusable key");
        }
    }
}
