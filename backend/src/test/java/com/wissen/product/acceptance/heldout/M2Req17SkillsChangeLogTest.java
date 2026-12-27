package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req17SkillsChangeLogTest extends BenchApi {

    @Test
    void req_17_a_a_change_of_skills_and_location_logs_one_entry_each() throws Exception {
        Bench b = bench("Skills log");
        String java = skill(b.recruiter(), "Java");
        String aws = skill(b.recruiter(), "AWS");
        String id = added(b.recruiter(),
                position("Teak", "QA engineer", "Pune", "OPEN", "2024-11-01", java));
        Map<String, Object> body = form(b.admin(), id);
        body.put("skillIds", List.of(java, aws));
        body.put("location", "Chennai");
        assertThat(putPosition(b.admin(), id, body).status()).isEqualTo(200);
        List<Entry> entries = logOf(b.admin(), "Position");
        assertThat(entries).hasSize(8);
        List<Entry> latest = entries.subList(0, 2);
        assertThat(latest).allMatch(e -> e.who().contains("ADMIN"));
        assertThat(latest).extracting(e -> e.field().toLowerCase(Locale.ROOT))
                .containsExactlyInAnyOrder("skills", "location");
        for (Entry entry : latest) {
            if (entry.field().equalsIgnoreCase("skills")) {
                assertThat(entry.oldValue()).isEqualTo("Java");
                assertThat(entry.newValue()).contains("AWS", "Java");
            } else {
                assertThat(entry.oldValue()).isEqualTo("Pune");
                assertThat(entry.newValue()).isEqualTo("Chennai");
            }
        }
    }
}
