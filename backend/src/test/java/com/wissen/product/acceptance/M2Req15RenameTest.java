package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req15RenameTest extends BenchApi {

    @Test
    void req_15_a_a_renamed_skill_shows_on_the_list_and_on_three_positions() throws Exception {
        Bench b = bench("Rename");
        String js = skill(b.recruiter(), "Javascript");
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ids.add(added(b.recruiter(),
                    position("P" + i, "Dev", "Pune", "OPEN", "2024-03-03", js)));
        }
        // Only the capitals change, in the skill's own name.
        assertThat(rename(b.admin(), js, "Javascript", "JavaScript").status()).isEqualTo(200);
        assertThat(skillNames(b.manager())).containsExactly("JavaScript");
        for (String id : ids) {
            assertThat(skillsOf(read(b.manager(), id))).containsExactly("JavaScript");
        }
    }

    @Test
    void req_15_b_a_rename_to_another_skills_name_is_refused() throws Exception {
        Bench b = bench("Rename clash");
        skill(b.recruiter(), "Java");
        String kotlin = skill(b.recruiter(), "Kotlin");
        Answer answer = rename(b.admin(), kotlin, "Kotlin", " JAVA ");
        assertThat(answer.status()).isEqualTo(409);
        assertThat(answer.body()).contains("SKILL_EXISTS");
        assertThat(skillNames(b.admin())).containsExactly("Java", "Kotlin");
    }

    @Test
    void req_15_c_only_the_admin_renames() throws Exception {
        Bench b = bench("Rename rights");
        String java = skill(b.recruiter(), "Java");
        assertThat(rename(b.recruiter(), java, "Java", "Rust").status()).isEqualTo(403);
        assertThat(rename(b.manager(), java, "Java", "Rust").status()).isEqualTo(403);
        assertThat(skillNames(b.admin())).containsExactly("Java");
    }

    @Test
    void req_15_e_a_rename_of_a_name_that_has_changed_is_refused() throws Exception {
        Bench b = bench("Rename twice");
        SignedInUser second = user(b.admin().companyId(), Role.ADMIN);
        String java = skill(b.recruiter(), "Java");
        assertThat(rename(b.admin(), java, "Java", "Java SE").status()).isEqualTo(200);
        Answer answer = rename(second, java, "Java", "Java EE");
        assertThat(answer.status()).isEqualTo(409);
        assertThat(answer.body()).contains("SKILL_CHANGED");
        assertThat(skillNames(second)).containsExactly("Java SE");
    }
}
