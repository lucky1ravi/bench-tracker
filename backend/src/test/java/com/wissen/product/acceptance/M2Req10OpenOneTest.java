package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req10OpenOneTest extends BenchApi {

    @Test
    void req_10_a_a_delivery_manager_opens_a_position_with_all_six_values() throws Exception {
        Bench b = bench("Open one");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        String id = added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "ON_HOLD", "2024-11-01", java, aws));
        Map<String, Object> seen = read(b.manager(), id);
        assertThat(seen).containsEntry("codeName", "Falcon")
                .containsEntry("title", "Java developer").containsEntry("location", "Pune")
                .containsEntry("status", "ON_HOLD").containsEntry("dateOpened", "2024-11-01");
        assertThat(skillsOf(seen)).containsExactly("AWS", "Java");
    }

    @Test
    void req_10_b_an_unknown_or_foreign_position_is_not_found() throws Exception {
        Bench ours = bench("Looker");
        Bench theirs = bench("Owner");
        String java = skill(theirs.recruiter(), "Java");
        String id = added(theirs.recruiter(),
                position("Secret", "Developer", "Delhi", "OPEN", "2024-11-01", java));
        // It is there for its own company.
        assertThat(read(theirs.recruiter(), id)).containsEntry("codeName", "Secret");
        Answer foreign = send(get("/api/positions/" + id).with(as(ours.recruiter())));
        assertThat(foreign.status()).isEqualTo(404);
        assertThat(foreign.body()).doesNotContain("Secret", "Delhi");
        assertThat(send(get("/api/positions/" + UUID.randomUUID()).with(as(ours.manager())))
                .status()).isEqualTo(404);
    }
}
