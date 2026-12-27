package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import org.junit.jupiter.api.Test;

class M2Req18RefusedSkillTest extends BenchApi {

    @Test
    void req_18_c_refused_adds_and_renames_leave_no_entry() throws Exception {
        Bench b = bench("Refused skill log");
        String java = skill(b.recruiter(), "Java");
        String rust = skill(b.recruiter(), "Rust");
        assertThat(postSkill(b.manager(), "JAVA").status()).isEqualTo(409);
        assertThat(postSkill(b.manager(), " ").status()).isEqualTo(400);
        assertThat(rename(b.admin(), rust, "Rust", "java").status()).isEqualTo(409);
        assertThat(rename(b.admin(), java, "Old name", "Go").status()).isEqualTo(409);
        assertThat(rename(b.manager(), java, "Java", "Go").status()).isEqualTo(403);
        assertThat(logOf(b.admin(), "Skill")).hasSize(2);
    }
}
