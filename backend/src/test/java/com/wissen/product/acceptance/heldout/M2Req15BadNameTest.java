package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req15BadNameTest extends BenchApi {

    @Test
    void req_15_d_an_empty_or_too_long_new_name_changes_nothing() throws Exception {
        Bench b = bench("Rename bad");
        String java = skill(b.recruiter(), "Java");
        for (String name : List.of("  ", "x".repeat(51))) {
            assertThat(rename(b.admin(), java, "Java", name).status()).isEqualTo(400);
        }
        assertThat(skillNames(b.admin())).containsExactly("Java");
    }
}
