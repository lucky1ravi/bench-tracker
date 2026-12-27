package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;

class M2Req12SkillsTest extends BenchApi {

    @Test
    void req_12_a_skills_are_ordered_by_name_ignoring_capitals() throws Exception {
        Bench b = bench("Order");
        skill(b.recruiter(), "java");
        skill(b.recruiter(), "React");
        skill(b.recruiter(), "AWS");
        assertThat(skillNames(b.manager())).containsExactly("AWS", "java", "React");
    }

    @Test
    void req_12_d_someone_not_signed_in_gets_no_skills() throws Exception {
        assertThat(send(get("/api/skills")).status()).isEqualTo(401);
    }
}
