package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import org.junit.jupiter.api.Test;

class M2Req09ThreeFiltersTest extends BenchApi {

    @Test
    void req_9_c_status_skill_and_location_apply_together() throws Exception {
        Bench b = bench("Three filters");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        added(b.recruiter(), position("Yes", "Dev", " pUNE", "OPEN", "2024-03-03", java));
        added(b.recruiter(), position("Place", "Dev", "Chennai", "OPEN", "2024-03-03", java));
        added(b.recruiter(), position("State", "Dev", "Pune", "FILLED", "2024-03-03", java));
        added(b.recruiter(), position("Skill", "Dev", "Pune", "OPEN", "2024-03-03", aws));
        assertThat(codes(b.manager(), "status", "OPEN", "skill", java, "location", "Pune"))
                .containsExactly("Yes");
    }
}
