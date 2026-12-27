package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req03EditTest extends BenchApi {

    private String falcon(Bench b) throws Exception {
        String java = skill(b.recruiter(), "Java");
        return added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java));
    }

    @Test
    void req_3_a_a_new_title_and_date_are_shown_after_saving() throws Exception {
        Bench b = bench("Edit");
        String id = falcon(b);
        Map<String, Object> body = form(b.recruiter(), id);
        body.put("title", "Lead developer");
        body.put("dateOpened", "2024-10-15");
        assertThat(putPosition(b.recruiter(), id, body).status()).isEqualTo(200);
        assertThat(read(b.recruiter(), id)).containsEntry("title", "Lead developer")
                .containsEntry("dateOpened", "2024-10-15").containsEntry("codeName", "Falcon");
    }

    @Test
    void req_3_b_an_edit_without_skills_or_location_changes_nothing() throws Exception {
        Bench b = bench("Edit empty");
        String id = falcon(b);
        Map<String, Object> noSkills = form(b.recruiter(), id);
        noSkills.put("skillIds", List.of());
        Answer first = putPosition(b.recruiter(), id, noSkills);
        assertThat(first.status()).isEqualTo(400);
        assertThat(first.body()).containsIgnoringCase("skill");
        Map<String, Object> noPlace = form(b.recruiter(), id);
        noPlace.put("location", "  ");
        Answer second = putPosition(b.recruiter(), id, noPlace);
        assertThat(second.status()).isEqualTo(400);
        assertThat(second.body()).containsIgnoringCase("location");
        assertThat(read(b.recruiter(), id)).containsEntry("location", "Pune");
        assertThat(skillsOf(read(b.recruiter(), id))).containsExactly("Java");
    }

    @Test
    void req_3_c_a_delivery_manager_cannot_edit() throws Exception {
        Bench b = bench("Manager edit");
        String id = falcon(b);
        Map<String, Object> body = form(b.manager(), id);
        body.put("title", "Changed by a manager");
        assertThat(putPosition(b.manager(), id, body).status()).isEqualTo(403);
        assertThat(read(b.manager(), id)).containsEntry("title", "Java developer");
    }
}
