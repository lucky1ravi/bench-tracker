package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req18SkillLogTest extends BenchApi {

    @Test
    void req_18_a_an_added_skill_is_logged_with_who_name_and_time() throws Exception {
        Bench b = bench("Skill log");
        skill(b.manager(), "Terraform");
        List<Entry> entries = logOf(b.admin(), "Skill");
        assertThat(entries).hasSize(1);
        assertThat(entries.getFirst().who()).contains("DELIVERY_MANAGER");
        assertThat(entries.getFirst().newValue()).isEqualTo("Terraform");
        assertThat(entries.getFirst().time()).matches("\\d{4}-\\d{2}-\\d{2}.*(Z|UTC)");
    }

    @Test
    void req_18_b_a_rename_of_a_used_skill_makes_one_entry() throws Exception {
        Bench b = bench("Rename log");
        String js = skill(b.recruiter(), "Javascript");
        for (int i = 0; i < 3; i++) {
            added(b.recruiter(), position("P" + i, "Dev", "Pune", "OPEN", "2024-03-03", js));
        }
        int before = log(b.admin()).size();
        assertThat(rename(b.admin(), js, "Javascript", "JavaScript").status()).isEqualTo(200);
        List<Entry> all = log(b.admin());
        assertThat(all).hasSize(before + 1);
        assertThat(all.getFirst().kind()).isEqualTo("Skill");
        assertThat(all.getFirst().oldValue()).isEqualTo("Javascript");
        assertThat(all.getFirst().newValue()).isEqualTo("JavaScript");
    }
}
