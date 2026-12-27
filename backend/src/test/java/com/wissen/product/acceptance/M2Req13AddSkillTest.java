package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.auth.SignedInUser;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class M2Req13AddSkillTest extends BenchApi {

    @Test
    void req_13_a_a_delivery_manager_adds_a_skill_that_a_position_can_have() throws Exception {
        Bench b = bench("Manager skill");
        String java = skill(b.manager(), "  Java  ");
        assertThat(skillNames(b.manager())).containsExactly("Java");
        String id = added(b.recruiter(),
                position("Falcon", "Dev", "Pune", "OPEN", "2024-03-03", java));
        assertThat(skillsOf(read(b.manager(), id))).containsExactly("Java");
    }

    @Test
    void req_13_b_the_same_name_in_other_capitals_is_refused() throws Exception {
        Bench b = bench("Duplicate");
        skill(b.recruiter(), "Java");
        Answer answer = postSkill(b.manager(), " java ");
        assertThat(answer.status()).isEqualTo(409);
        assertThat(answer.body()).contains("SKILL_EXISTS");
        assertThat(skillNames(b.manager())).containsExactly("Java");
    }

    @Test
    void req_13_c_an_empty_or_too_long_name_is_refused() throws Exception {
        Bench b = bench("Bad names");
        for (String name : List.of("", "   ", "x".repeat(51))) {
            assertThat(postSkill(b.recruiter(), name).status()).as("'" + name + "'")
                    .isEqualTo(400);
        }
        assertThat(skillNames(b.recruiter())).isEmpty();
        skill(b.recruiter(), "y".repeat(50));
    }

    @Test
    void req_13_d_two_adds_at_the_same_moment_make_one_skill() throws Exception {
        Bench b = bench("Race");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CyclicBarrier start = new CyclicBarrier(2);
            List<Future<Answer>> running = new ArrayList<>();
            for (SignedInUser one : List.of(b.recruiter(), b.manager())) {
                running.add(pool.submit(() -> {
                    start.await();
                    return postSkill(one, "Kotlin");
                }));
            }
            List<Integer> statuses = new ArrayList<>();
            for (Future<Answer> answer : running) {
                statuses.add(answer.get().status());
            }
            assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(skillNames(b.recruiter())).containsExactly("Kotlin");
    }
}
