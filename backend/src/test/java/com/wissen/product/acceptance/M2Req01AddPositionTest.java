package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req01AddPositionTest extends BenchApi {

    @Test
    void req_1_a_a_recruiter_and_an_admin_add_a_position_with_its_values() throws Exception {
        Bench b = bench("Add");
        String java = skill(b.recruiter(), "Java");
        for (SignedInUser who : List.of(b.recruiter(), b.admin())) {
            String id = added(who, position("Falcon", "Java developer", "Pune", "OPEN",
                    "2024-11-01", java));
            Map<String, Object> saved = read(who, id);
            assertThat(saved).containsEntry("codeName", "Falcon")
                    .containsEntry("title", "Java developer").containsEntry("location", "Pune")
                    .containsEntry("status", "OPEN").containsEntry("dateOpened", "2024-11-01");
            assertThat(skillsOf(saved)).containsExactly("Java");
        }
    }

    @Test
    void req_1_b_empty_or_blank_fields_are_named_and_nothing_is_saved() throws Exception {
        Bench b = bench("Blank");
        String java = skill(b.recruiter(), "Java");
        Map<String, String> fields = Map.of("codeName", "code name", "title", "title",
                "location", "location", "skillIds", "skill");
        for (var field : fields.entrySet()) {
            Map<String, Object> body = position("Falcon", "Java developer", "Pune", "OPEN",
                    "2024-11-01", java);
            body.put(field.getKey(), field.getKey().equals("skillIds") ? List.of() : "   ");
            Answer answer = postPosition(b.recruiter(), body);
            assertThat(answer.status()).as(field.getKey()).isEqualTo(400);
            List<String> errors = JsonPath.read(answer.body(), "$.errors");
            assertThat(String.join(" ", errors)).containsIgnoringCase(field.getValue());
        }
        assertThat(total(b.recruiter())).isZero();
    }

    @Test
    void req_1_c_values_over_a_limit_are_refused_with_the_limit() throws Exception {
        Bench b = bench("Limits");
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            ids.add(skill(b.recruiter(), "Skill " + i));
        }
        Map<String, Integer> limits = Map.of("codeName", 60, "title", 100, "location", 100,
                "skillIds", 10);
        for (var limit : limits.entrySet()) {
            Map<String, Object> body = position("Falcon", "Java developer", "Pune", "OPEN",
                    "2024-11-01", ids.getFirst());
            body.put(limit.getKey(), limit.getKey().equals("skillIds") ? ids
                    : "x".repeat(limit.getValue() + 1));
            Answer answer = postPosition(b.recruiter(), body);
            assertThat(answer.status()).as(limit.getKey()).isEqualTo(400);
            List<String> errors = JsonPath.read(answer.body(), "$.errors");
            assertThat(String.join(" ", errors)).contains(String.valueOf(limit.getValue()));
        }
        assertThat(total(b.recruiter())).isZero();
    }

    @Test
    void req_1_d_two_positions_with_the_same_code_name_and_title_are_both_kept() throws Exception {
        Bench b = bench("Seats");
        String java = skill(b.recruiter(), "Java");
        String one = added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java));
        String two = added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java));
        assertThat(two).isNotEqualTo(one);
        assertThat(total(b.recruiter())).isEqualTo(2);
    }

    @Test
    void req_1_e_a_delivery_manager_cannot_add_a_position() throws Exception {
        Bench b = bench("Manager add");
        String java = skill(b.manager(), "Java");
        Answer answer = postPosition(b.manager(),
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java));
        assertThat(answer.status()).isEqualTo(403);
        assertThat(total(b.manager())).isZero();
    }

    @Test
    void req_1_f_the_same_form_sent_twice_adds_one_position() throws Exception {
        Bench b = bench("Twice");
        String java = skill(b.recruiter(), "Java");
        Map<String, Object> body =
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java);
        added(b.recruiter(), body);
        assertThat(postPosition(b.recruiter(), body).ok()).isTrue();
        assertThat(total(b.recruiter())).isEqualTo(1);
        assertThat(logOf(b.admin(), "Position")).hasSize(6);
    }
}
