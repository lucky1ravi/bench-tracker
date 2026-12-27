package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req17PositionLogTest extends BenchApi {

    private String falcon(Bench b) throws Exception {
        String java = skill(b.recruiter(), "Java");
        return added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java));
    }

    @Test
    void req_17_a_a_status_change_names_who_what_old_new_and_time() throws Exception {
        Bench b = bench("Status log");
        String id = falcon(b);
        Map<String, Object> body = form(b.recruiter(), id);
        body.put("status", "CANCELLED");
        assertThat(putPosition(b.recruiter(), id, body).status()).isEqualTo(200);
        List<Entry> entries = logOf(b.admin(), "Position");
        assertThat(entries).hasSize(7);
        Entry entry = entries.getFirst();
        // The test users are named after their role.
        assertThat(entry.who()).contains("RECRUITER");
        assertThat(entry.record()).contains("Falcon", "Java developer");
        assertThat(entry.field()).isEqualToIgnoringCase("status");
        assertThat(entry.oldValue()).isEqualToIgnoringCase("open");
        assertThat(entry.newValue()).isEqualToIgnoringCase("cancelled");
        assertThat(entry.time()).matches("\\d{4}-\\d{2}-\\d{2}.*(Z|UTC)");
    }

    @Test
    void req_17_b_a_new_position_is_logged_with_its_six_values() throws Exception {
        Bench b = bench("Add log");
        falcon(b);
        List<Entry> entries = logOf(b.admin(), "Position");
        assertThat(entries).hasSize(6);
        assertThat(entries).extracting(e -> e.field().toLowerCase(Locale.ROOT))
                .containsExactlyInAnyOrder("code name", "title", "skills", "location", "status",
                        "date opened");
        assertThat(entries).extracting(Entry::newValue)
                .contains("Falcon", "Java developer", "Java", "Pune")
                .anyMatch(v -> v.equalsIgnoreCase("open"))
                .anyMatch(v -> v.contains("2024"));
        assertThat(entries).allMatch(e -> e.oldValue().isEmpty());
    }

    @Test
    void req_17_c_a_refused_save_or_one_that_changes_nothing_adds_no_entry() throws Exception {
        Bench b = bench("Quiet save");
        String id = falcon(b);
        assertThat(putPosition(b.recruiter(), id, form(b.recruiter(), id)).status())
                .isEqualTo(200);
        Map<String, Object> bad = form(b.recruiter(), id);
        bad.put("title", "");
        assertThat(putPosition(b.recruiter(), id, bad).status()).isEqualTo(400);
        Map<String, Object> stale = form(b.recruiter(), id);
        stale.put("version", 999);
        stale.put("title", "Too late");
        assertThat(putPosition(b.recruiter(), id, stale).status()).isEqualTo(409);
        assertThat(logOf(b.admin(), "Position")).hasSize(6);
    }

    @Test
    void req_17_d_a_save_that_cannot_be_logged_is_not_made() throws Exception {
        Bench b = bench("Broken position log");
        String id = falcon(b);
        Map<String, Object> body = form(b.recruiter(), id);
        body.put("title", "After");
        String name = "refuse_" + b.admin().companyId().toString().replace("-", "");
        asOwner("CREATE FUNCTION " + name + "() RETURNS trigger LANGUAGE plpgsql AS "
                + "$$ BEGIN RAISE EXCEPTION 'no log'; END $$");
        asOwner("CREATE TRIGGER " + name + " BEFORE INSERT ON history FOR EACH ROW WHEN "
                + "(NEW.company_id = '" + b.admin().companyId() + "') EXECUTE FUNCTION " + name
                + "()");
        try {
            boolean told;
            try {
                told = putPosition(b.recruiter(), id, body).status() >= 500;
            } catch (Exception failed) {
                told = true;
            }
            assertThat(told).isTrue();
            assertThat(read(b.recruiter(), id)).containsEntry("title", "Java developer");
        } finally {
            asOwner("DROP TRIGGER " + name + " ON history");
            asOwner("DROP FUNCTION " + name + "()");
        }
    }
}
