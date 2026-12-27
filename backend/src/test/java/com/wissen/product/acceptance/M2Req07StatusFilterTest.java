package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req07StatusFilterTest extends BenchApi {

    private Bench oneOfEach(String name) throws Exception {
        Bench b = bench(name);
        String java = skill(b.recruiter(), "Java");
        for (String status : List.of("OPEN", "CANCELLED", "ON_HOLD", "FILLED")) {
            added(b.recruiter(),
                    position(status, "Developer", "Pune", status, "2024-03-03", java));
        }
        return b;
    }

    @Test
    void req_7_a_picking_open_lists_only_open_positions() throws Exception {
        Bench b = oneOfEach("By status");
        assertThat(codes(b.manager(), "status", "OPEN")).containsExactly("OPEN");
        assertThat(total(b.manager(), "status", "OPEN")).isEqualTo(1);
    }

    @Test
    void req_7_d_an_empty_status_lists_every_status() throws Exception {
        Bench b = oneOfEach("All statuses");
        assertThat(total(b.manager(), "status", "", "skill", "", "location", "")).isEqualTo(4);
    }
}
