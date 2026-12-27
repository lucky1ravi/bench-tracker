package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req04FilledTest extends BenchApi {

    @Test
    void req_4_c_an_admin_puts_a_filled_position_on_hold() throws Exception {
        Bench b = bench("Filled");
        String java = skill(b.admin(), "Java");
        String id = added(b.admin(),
                position("Teak", "QA engineer", "Pune", "FILLED", "2024-05-05", java));
        Map<String, Object> body = form(b.admin(), id);
        body.put("status", "ON_HOLD");
        assertThat(putPosition(b.admin(), id, body).status()).isEqualTo(200);
        assertThat(read(b.admin(), id)).containsEntry("status", "ON_HOLD")
                .containsEntry("dateOpened", "2024-05-05");
    }
}
