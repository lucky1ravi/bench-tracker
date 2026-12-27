package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req06SameDateTest extends BenchApi {

    @Test
    void req_6_a_positions_of_one_date_show_the_one_added_last_first() throws Exception {
        Bench b = bench("Same date");
        String java = skill(b.recruiter(), "Java");
        for (String code : List.of("First", "Second", "Third")) {
            added(b.recruiter(),
                    position(code, "Developer", "Pune", "OPEN", "2024-03-03", java));
        }
        added(b.recruiter(), position("Older", "Developer", "Pune", "OPEN", "2024-03-02", java));
        assertThat(codes(b.recruiter())).containsExactly("Third", "Second", "First", "Older");
    }
}
