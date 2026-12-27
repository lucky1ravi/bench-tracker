package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import org.junit.jupiter.api.Test;

class M2Req08CombinedTest extends BenchApi {

    @Test
    void req_8_c_status_and_skill_apply_together() throws Exception {
        Bench b = bench("Status and skill");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        added(b.recruiter(), position("Yes", "Dev", "Pune", "OPEN", "2024-03-03", java));
        added(b.recruiter(), position("Closed", "Dev", "Pune", "FILLED", "2024-03-03", java));
        added(b.recruiter(), position("Other", "Dev", "Pune", "OPEN", "2024-03-03", aws));
        assertThat(codes(b.manager(), "status", "OPEN", "skill", java)).containsExactly("Yes");
    }
}
