package com.wissen.product.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.acceptance.BenchApi;
import com.wissen.product.skill.SkillRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

class PositionTest extends BenchApi {

    @MockitoBean
    private Clock clock;
    @MockitoSpyBean
    private SkillRepository skills;

    // 26 December in UTC, already the 27th in India.
    @BeforeEach
    void setTheClock() {
        Instant now = Instant.parse("2026-12-26T20:00:00Z");
        when(clock.withZone(any())).thenAnswer(
                call -> Clock.fixed(now, call.<ZoneId>getArgument(0)));
        when(clock.instant()).thenReturn(now);
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @Test
    void today_is_the_day_in_india_and_tomorrow_is_refused() throws Exception {
        Bench b = bench("India");
        Answer today = send(get("/api/positions/today").with(as(b.manager())));
        assertThat(JsonPath.<String>read(today.body(), "$.date")).isEqualTo("2026-12-27");
        String java = skill(b.recruiter(), "Java");

        added(b.recruiter(), position("Falcon", "Dev", "Pune", "OPEN", "2026-12-27", java));
        Answer tomorrow = postPosition(b.recruiter(),
                position("Falcon", "Dev", "Pune", "OPEN", "2026-12-28", java));

        assertThat(tomorrow.status()).isEqualTo(400);
        assertThat(tomorrow.body()).contains("Date opened can't be in the future.");
    }

    @Test
    void every_problem_comes_back_at_once() throws Exception {
        Bench b = bench("Problems");
        Answer answer = postPosition(b.recruiter(), position("  ", "t".repeat(101), "Pu\u200Bne",
                "LATER", "2026-02-30", UUID.randomUUID().toString()));

        assertThat(answer.status()).isEqualTo(400);
        assertThat(JsonPath.<List<String>>read(answer.body(), "$.errors")).containsExactly(
                "Code name is missing.",
                "Title can be at most 100 characters (it has 101).",
                "A chosen skill is not in the list. Load the page again.",
                "Location has a character that can't be seen. Type it again.",
                "Choose a status.",
                "Enter the date opened.");
    }

    @Test
    void another_companys_skill_and_position_are_not_seen() throws Exception {
        Bench own = bench("Own");
        Bench other = bench("Other");
        String theirs = skill(other.recruiter(), "Go");
        String position = added(other.recruiter(),
                position("Kite", "Dev", "Pune", "OPEN", "2026-01-01", theirs));

        Answer borrowed = postPosition(own.recruiter(),
                position("Kite", "Dev", "Pune", "OPEN", "2026-01-01", theirs));

        assertThat(borrowed.status()).isEqualTo(400);
        assertThat(send(get("/api/positions/" + position).with(as(own.admin()))).status())
                .isEqualTo(404);
    }

    @Test
    void more_than_100_skill_ids_are_refused_without_a_lookup() throws Exception {
        Bench b = bench("Too many");
        String[] ids = Stream.generate(() -> UUID.randomUUID().toString()).limit(101)
                .toArray(String[]::new);

        Answer answer = postPosition(b.recruiter(),
                position("Falcon", "Dev", "Pune", "OPEN", "2026-01-01", ids));

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.body()).contains("at most 10 skills (it has 101)");
        verify(skills, never()).withIds(any());
    }

    @Test
    void the_same_form_again_adds_nothing_and_other_values_are_refused() throws Exception {
        Bench b = bench("Twice");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        Map<String, Object> form =
                position("Falcon", "Dev", "Pune", "ON_HOLD", "2026-09-01", java, aws);
        String id = added(b.recruiter(), form);

        assertThat(added(b.recruiter(), form)).isEqualTo(id);
        form.put("title", "Lead");
        Answer changed = postPosition(b.recruiter(), form);

        assertThat(changed.status()).isEqualTo(409);
        assertThat(changed.body()).contains("POSITION_ADDED");
        assertThat(logOf(b.admin(), "Position")).extracting(Entry::text)
                .hasSize(6)
                .allMatch(line -> line.contains("|Position|Falcon, Dev|"))
                .anyMatch(line -> line.endsWith("|Skills||AWS; Java"))
                .anyMatch(line -> line.endsWith("|Status||on hold"))
                .anyMatch(line -> line.endsWith("|Date opened||1 Sep 2026"));
    }

    @Test
    void a_delivery_manager_cannot_add() throws Exception {
        Bench b = bench("Manager");
        String java = skill(b.manager(), "Java");

        Answer answer = postPosition(b.manager(),
                position("Falcon", "Dev", "Pune", "OPEN", "2026-01-01", java));

        assertThat(answer.status()).isEqualTo(403);
        assertThat(logOf(b.admin(), "Position")).isEmpty();
    }

    @Test
    void a_position_that_cannot_be_logged_is_not_added() throws Exception {
        Bench b = bench("Unlogged position");
        String java = skill(b.recruiter(), "Java");
        Map<String, Object> form = position("Hidden", "Dev", "Pune", "OPEN", "2026-01-01", java);
        asOwner("ALTER TABLE history ADD CONSTRAINT no_position_log "
                + "CHECK (new_value <> 'Hidden') NOT VALID");
        try {
            assertThat(postPosition(b.recruiter(), form).status()).isEqualTo(500);
        } finally {
            asOwner("ALTER TABLE history DROP CONSTRAINT no_position_log");
        }
        assertThat(send(get("/api/positions/" + form.get("id")).with(as(b.admin()))).status())
                .isEqualTo(404);
    }

    @Test
    void an_edit_logs_only_what_changed_and_an_unchanged_one_keeps_the_version() throws Exception {
        Bench b = bench("Edit log");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        String id = added(b.recruiter(),
                position("Falcon", "Dev", "Pune", "OPEN", "2026-01-01", java, aws));
        Map<String, Object> same = form(b.recruiter(), id);
        same.put("skillIds", List.of(java, aws, java));

        assertThat(putPosition(b.recruiter(), id, same).status()).isEqualTo(200);
        assertThat(read(b.recruiter(), id)).containsEntry("version", 1);
        Map<String, Object> fewer = form(b.recruiter(), id);
        fewer.put("skillIds", List.of(java));
        assertThat(putPosition(b.recruiter(), id, fewer).status()).isEqualTo(200);

        assertThat(read(b.recruiter(), id)).containsEntry("version", 2);
        assertThat(skillsOf(read(b.recruiter(), id))).containsExactly("Java");
        assertThat(logOf(b.admin(), "Position")).extracting(Entry::text)
                .hasSize(7)
                .anyMatch(line -> line.endsWith("|Skills|AWS; Java|Java"));
    }

    @Test
    void an_edit_is_held_to_the_limit_of_ids_and_to_the_company() throws Exception {
        Bench own = bench("Edit own");
        Bench other = bench("Edit other");
        String theirs = skill(other.recruiter(), "Go");
        String position = added(other.recruiter(),
                position("Kite", "Dev", "Pune", "OPEN", "2026-01-01", theirs));
        Map<String, Object> body = form(other.recruiter(), position);

        assertThat(putPosition(own.recruiter(), position, body).status()).isEqualTo(404);
        body.put("skillIds", Stream.generate(() -> UUID.randomUUID().toString()).limit(101).toList());
        Answer tooMany = putPosition(other.recruiter(), position, body);

        assertThat(tooMany.status()).isEqualTo(400);
        assertThat(tooMany.body()).contains("at most 10 skills (it has 101)")
                .doesNotContain("Open the form again");
        assertThat(skillsOf(read(other.recruiter(), position))).containsExactly("Go");
    }

    @Test
    void one_skill_named_like_two_still_shows_as_a_change_in_the_log() throws Exception {
        Bench b = bench("Look alike");
        String aws = skill(b.recruiter(), "AWS");
        String java = skill(b.recruiter(), "Java");
        String both = skill(b.recruiter(), "AWS; Java");
        String id = added(b.recruiter(),
                position("Falcon", "Dev", "Pune", "OPEN", "2026-01-01", aws, java));
        Map<String, Object> body = form(b.recruiter(), id);
        body.put("skillIds", List.of(both));

        assertThat(putPosition(b.recruiter(), id, body).status()).isEqualTo(200);

        assertThat(logOf(b.admin(), "Position")).extracting(Entry::text)
                .anyMatch(line -> line.endsWith("|Skills|AWS; Java|\"AWS; Java\""));
    }
}

