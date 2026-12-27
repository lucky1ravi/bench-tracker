package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import org.junit.jupiter.api.Test;

class M2Req13SpacesTest extends BenchApi {

    @Test
    void req_13_b_tabs_and_non_breaking_spaces_around_a_name_do_not_make_a_new_skill()
            throws Exception {
        Bench b = bench("Odd spaces");
        skill(b.recruiter(), "Spring Boot");
        assertThat(postSkill(b.recruiter(), "\u00a0SPRING BOOT\t").status()).isEqualTo(409);
        assertThat(skillNames(b.recruiter())).containsExactly("Spring Boot");
    }
}
