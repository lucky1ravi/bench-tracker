package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req08SkillFilterTest extends BenchApi {

    @Test
    void req_8_a_picking_a_skill_lists_the_positions_that_have_it() throws Exception {
        Bench b = bench("By skill");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        added(b.recruiter(), position("Both", "Dev", "Pune", "OPEN", "2024-03-03", java, aws));
        added(b.recruiter(), position("Only", "Dev", "Pune", "OPEN", "2024-03-02", java));
        Answer answer = list(b.manager(), "skill", aws);
        assertThat(JsonPath.<List<String>>read(answer.body(), "$.entries[*].codeName"))
                .containsExactly("Both");
        // The entry still shows all its skills, not only the one picked.
        assertThat(JsonPath.<List<String>>read(answer.body(), "$.entries[0].skills[*].name"))
                .containsExactly("AWS", "Java");
    }

    @Test
    void req_8_b_a_skill_no_position_has_matches_nothing() throws Exception {
        Bench b = bench("Unused skill");
        String java = skill(b.recruiter(), "Java");
        String rust = skill(b.recruiter(), "Rust");
        added(b.recruiter(), position("Only", "Dev", "Pune", "OPEN", "2024-03-02", java));
        assertThat(total(b.recruiter(), "skill", rust)).isZero();
    }
}
