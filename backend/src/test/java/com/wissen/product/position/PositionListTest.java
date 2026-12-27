package com.wissen.product.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.account.Role;
import com.wissen.product.acceptance.BenchApi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PositionListTest extends BenchApi {

    @Test
    void newest_date_first_then_added_last_inside_the_own_company() throws Exception {
        Bench b = bench("Order");
        Bench other = bench("Order other");
        String java = skill(b.recruiter(), "Java");
        added(b.recruiter(), position("First", "Dev", "Pune", "OPEN", "2025-05-01", java));
        added(b.recruiter(), position("Old", "Dev", "Pune", "OPEN", "2024-01-01", java));
        added(b.recruiter(), position("Last", "Dev", "Pune", "OPEN", "2025-05-01", java));

        assertThat(codes(b.manager())).containsExactly("Last", "First", "Old");
        assertThat(total(other.recruiter())).isZero();
    }

    @Test
    void a_page_below_one_and_a_member_are_refused() throws Exception {
        Bench b = bench("No page");
        for (String page : List.of("0", "-1")) {
            assertThat(send(get("/api/positions").param("page", page).with(as(b.admin())))
                    .status()).isEqualTo(400);
        }
        assertThat(send(get("/api/positions")
                .with(as(user(b.admin().companyId(), Role.MEMBER)))).status()).isEqualTo(403);
    }

    @Test
    void both_filters_count_together_and_an_unreadable_one_is_refused() throws Exception {
        Bench b = bench("Filters");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        added(b.recruiter(), position("Match", "Dev", "Pune", "OPEN", "2025-05-01", java));
        added(b.recruiter(), position("Filled", "Dev", "Pune", "FILLED", "2025-05-01", java));
        added(b.recruiter(), position("Other", "Dev", "Pune", "OPEN", "2025-05-01", aws));

        assertThat(codes(b.manager(), "status", "OPEN", "skill", java)).containsExactly("Match");
        assertThat(total(b.manager(), "status", "OPEN", "skill", java)).isEqualTo(1);
        for (List<String> bad : List.of(List.of("status", "open"), List.of("skill", "1-2-3-4-5"))) {
            assertThat(send(get("/api/positions").param(bad.get(0), bad.get(1))
                    .with(as(b.manager()))).status()).isEqualTo(400);
        }
    }

    @Test
    void the_location_filter_ignores_capitals_and_spaces_also_beyond_plain_letters() throws Exception {
        Bench b = bench("Umlaut");
        String java = skill(b.recruiter(), "Java");
        added(b.recruiter(), position("Z", "Dev", "Z\u00fcrich", "OPEN", "2025-05-01", java));
        added(b.recruiter(), position("P", "Dev", "Pune", "OPEN", "2025-05-01", java));

        assertThat(codes(b.manager(), "location", "\u00a0Z\u00dcRICH ")).containsExactly("Z");
        assertThat(total(b.manager(), "location", "  ")).isEqualTo(2);
        assertThat(total(b.manager(), "location", "Pune", "status", "FILLED")).isZero();
        assertThat(send(get("/api/positions").param("location", "Pu\u200Bne")
                .with(as(b.manager()))).status()).isEqualTo(400);
    }

    @Test
    void with_2000_positions_a_page_holds_50_and_comes_in_under_half_a_second() throws Exception {
        Bench b = bench("Many");
        many(b);

        List<Long> millis = new ArrayList<>();
        Answer answer = null;
        for (int i = 0; i < 100; i++) {
            long start = System.nanoTime();
            answer = list(b.recruiter(), "page", "40");
            millis.add((System.nanoTime() - start) / 1_000_000);
        }
        Collections.sort(millis);
        // The target holds for a filtered list too.
        String skill = JsonPath.read(answer.body(), "$.entries[0].skills[0].id");
        List<Long> filtered = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            long start = System.nanoTime();
            list(b.recruiter(), "status", "OPEN", "skill", skill);
            filtered.add((System.nanoTime() - start) / 1_000_000);
        }
        Collections.sort(filtered);
        assertThat(filtered.get(94)).isLessThan(500);

        assertThat(millis.get(94)).isLessThan(500);
        assertThat(JsonPath.<Integer>read(answer.body(), "$.total")).isEqualTo(2000);
        assertThat(JsonPath.<Integer>read(answer.body(), "$.pages")).isEqualTo(40);
        assertThat(JsonPath.<List<?>>read(answer.body(), "$.entries[*]")).hasSize(50);
        assertThat(JsonPath.<List<?>>read(answer.body(), "$.entries[0].skills")).hasSize(10);
    }

    @Test
    void a_download_of_2000_positions_holds_them_all_and_comes_in_under_three_seconds()
            throws Exception {
        Bench b = bench("Many to download");
        many(b);

        long start = System.nanoTime();
        List<List<String>> rows = csv(b.manager(), "/api/positions/csv", Map.of());
        long millis = (System.nanoTime() - start) / 1_000_000;

        assertThat(millis).isLessThan(3000);
        assertThat(rows).hasSize(2001);
        assertThat(rows.get(1).get(2).split("; ")).hasSize(10);
    }

    private void many(Bench b) throws Exception {
        String company = b.admin().companyId().toString();
        asOwner("""
                INSERT INTO skills (id, company_id, name, name_key)
                SELECT gen_random_uuid(), '%s', 'Skill ' || n, 'skill ' || n
                FROM generate_series(1, 10) n
                """.formatted(company));
        asOwner("""
                INSERT INTO positions (id, company_id, code_name, title, location, location_key,
                                       status, opened_on)
                SELECT gen_random_uuid(), '%s', 'Code ' || n, 'Developer', 'Pune', 'pune', 'OPEN',
                       date '2019-01-01' + n
                FROM generate_series(1, 2000) n
                """.formatted(company));
        asOwner("""
                INSERT INTO position_skills (company_id, position_id, skill_id)
                SELECT p.company_id, p.id, s.id FROM positions p JOIN skills s USING (company_id)
                WHERE p.company_id = '%s'
                """.formatted(company));
    }
}
