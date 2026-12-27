package com.wissen.product.skill;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.account.Role;
import com.wissen.product.acceptance.BenchApi;
import com.wissen.product.auth.SignedInUser;
import org.junit.jupiter.api.Test;

class SkillTest extends BenchApi {

    @Test
    void a_name_with_an_invisible_character_is_refused() throws Exception {
        Bench b = bench("Invisible");
        Answer answer = postSkill(b.recruiter(), "Ja\u200Bva");
        assertThat(answer.status()).isEqualTo(400);
        assertThat(JsonPath.<String>read(answer.body(), "$.errors[0]"))
                .isEqualTo(JsonPath.<String>read(answer.body(), "$.detail"));
        assertThat(skillNames(b.recruiter())).isEmpty();
    }

    @Test
    void a_name_is_cleaned_before_it_is_compared_and_stored() throws Exception {
        Bench b = bench("Cleaned");
        skill(b.recruiter(), "\u00A0\tCafe\u0301 \u202F");
        assertThat(skillNames(b.recruiter())).containsExactly("Caf\u00E9");
        Answer again = postSkill(b.manager(), "CAF\u00C9");
        assertThat(again.status()).isEqualTo(409);
        assertThat(again.body()).contains("SKILL_EXISTS", "This skill already exists: Caf\u00E9.");
    }

    @Test
    void the_thousand_and_first_skill_is_refused_without_a_log_entry() throws Exception {
        Bench b = bench("Full");
        scope.run(b.admin().companyId(), () -> database.sql("""
                        INSERT INTO skills (id, company_id, name, name_key)
                        SELECT gen_random_uuid(), :company, 'skill ' || n, 'skill ' || n
                        FROM generate_series(1, 1000) n
                        """)
                .param("company", b.admin().companyId())
                .update());
        Answer answer = postSkill(b.recruiter(), "One more");
        assertThat(answer.status()).isEqualTo(409);
        assertThat(skillNames(b.recruiter())).hasSize(1000).doesNotContain("One more");
        assertThat(logOf(b.admin(), "Skill")).isEmpty();
    }

    @Test
    void one_person_can_add_only_100_a_day_and_an_admin_can_add_more() throws Exception {
        Bench b = bench("Daily");
        for (int n = 1; n <= 100; n++) {
            skill(b.recruiter(), "Skill " + n);
        }

        Answer answer = postSkill(b.recruiter(), "One more");

        assertThat(answer.status()).isEqualTo(409);
        assertThat(answer.body()).contains("SKILL_DAY_LIMIT", "Ask an admin to add this one.");
        assertThat(postSkill(b.manager(), "Another person's").status()).isEqualTo(201);
        assertThat(postSkill(b.admin(), "One more").status()).isEqualTo(201);
    }

    @Test
    void a_skill_that_cannot_be_logged_is_not_added() throws Exception {
        Bench b = bench("Unlogged");
        asOwner("ALTER TABLE history ADD CONSTRAINT no_log "
                + "CHECK (record_name <> 'Unloggable') NOT VALID");
        try {
            Answer answer = postSkill(b.recruiter(), "Unloggable");
            assertThat(answer.status()).isEqualTo(500);
            assertThat(answer.body()).contains("The server could not do that.")
                    .doesNotContain("Unloggable", "no_log");
        } finally {
            asOwner("ALTER TABLE history DROP CONSTRAINT no_log");
        }
        assertThat(skillNames(b.recruiter())).isEmpty();
    }

    @Test
    void a_rename_is_cleaned_kept_to_the_company_and_logged_only_when_it_changes() throws Exception {
        Bench b = bench("Rename rules");
        String java = skill(b.recruiter(), "Java");

        assertThat(rename(b.admin(), java, "Java", "Ja\u200Bva").status()).isEqualTo(400);
        assertThat(rename(b.admin(), java, "Java", "  ").status()).isEqualTo(400);
        assertThat(rename(bench("Elsewhere").admin(), java, "Java", "Rust").status())
                .isEqualTo(404);
        assertThat(rename(b.admin(), java, "Java", " Java ").status()).isEqualTo(200);

        assertThat(skillNames(b.admin())).containsExactly("Java");
        assertThat(logOf(b.admin(), "Skill")).hasSize(1);
    }

    @Test
    void a_member_and_unnamed_calls_are_refused() throws Exception {
        Bench b = bench("Refused");
        SignedInUser member = user(b.admin().companyId(), Role.MEMBER);
        assertThat(send(get("/api/skills").with(as(member))).status()).isEqualTo(403);
        assertThat(postSkill(member, "Java").status()).isEqualTo(403);
        assertThat(send(get("/api/skills/other").with(as(b.admin()))).status()).isEqualTo(403);
        assertThat(send(get("/api/positions/other/more").with(as(b.admin()))).status())
                .isEqualTo(403);
        assertThat(remove(b.admin(), "/api/skills/" + skill(b.admin(), "Java")).status())
                .isEqualTo(403);
    }
}
