package com.wissen.product.apps;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class AppLinksTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "not-set", "made-up key with spaces and enough length",
            "made-up-key-with-a-line-break-000001\n"})
    void a_partner_without_a_usable_key_is_left_out_also_when_it_has_no_address(String key) {
        for (String address : new String[] {"https://rooms.example.com", null}) {
            AppLinks links = new AppLinks(null,
                    Map.of("roombooking", new AppLinks.Partner(address, key)));

            assertThat(links.partners()).isEmpty();
        }
    }
}
