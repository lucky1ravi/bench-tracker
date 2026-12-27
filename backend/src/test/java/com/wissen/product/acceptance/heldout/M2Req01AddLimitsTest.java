package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req01AddLimitsTest extends BenchApi {

    @Test
    void req_1_c_values_of_exactly_the_limit_are_saved_and_spaces_around_do_not_count()
            throws Exception {
        Bench b = bench("Exact");
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            ids.add(skill(b.recruiter(), "Skill " + i));
        }
        String code = "c".repeat(60);
        String title = "t".repeat(100);
        String place = "l".repeat(100);
        String id = added(b.recruiter(), position("  " + code + "  ", " " + title + " ",
                " " + place + " ", "ON_HOLD", "2024-11-01", ids.toArray(String[]::new)));
        assertThat(read(b.recruiter(), id)).containsEntry("codeName", code)
                .containsEntry("title", title).containsEntry("location", place);
        assertThat(skillsOf(read(b.recruiter(), id))).hasSize(10);
    }

    @Test
    void req_1_f_a_used_form_with_other_values_is_refused_and_changes_nothing() throws Exception {
        Bench b = bench("Reused");
        String java = skill(b.recruiter(), "Java");
        Map<String, Object> body =
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java);
        String id = added(b.recruiter(), body);
        body.put("title", "Another title");
        Answer answer = postPosition(b.recruiter(), body);
        assertThat(answer.status()).isEqualTo(409);
        assertThat(answer.body()).contains("POSITION_ADDED");
        assertThat(read(b.recruiter(), id)).containsEntry("title", "Java developer");
        assertThat(total(b.recruiter())).isEqualTo(1);
    }
}
