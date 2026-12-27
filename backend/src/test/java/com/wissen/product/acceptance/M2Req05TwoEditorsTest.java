package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req05TwoEditorsTest extends BenchApi {

    private String falcon(Bench b, String... skills) throws Exception {
        return added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", skills));
    }

    @Test
    void req_5_a_the_second_save_is_refused_and_changes_nothing() throws Exception {
        Bench b = bench("Two editors");
        SignedInUser other = user(b.admin().companyId(), Role.valueOf("RECRUITER"));
        String id = falcon(b, skill(b.recruiter(), "Java"));
        Map<String, Object> first = form(b.recruiter(), id);
        Map<String, Object> second = form(other, id);
        first.put("title", "First title");
        second.put("location", "Chennai");
        assertThat(putPosition(b.recruiter(), id, first).status()).isEqualTo(200);
        Answer refused = putPosition(other, id, second);
        assertThat(refused.status()).isEqualTo(409);
        assertThat(refused.body()).contains("POSITION_CHANGED");
        assertThat(read(other, id)).containsEntry("title", "First title")
                .containsEntry("location", "Pune");
    }

    @Test
    void req_5_b_after_loading_the_new_values_the_save_succeeds() throws Exception {
        Bench b = bench("Load again");
        String id = falcon(b, skill(b.recruiter(), "Java"));
        Map<String, Object> stale = form(b.recruiter(), id);
        Map<String, Object> first = form(b.recruiter(), id);
        first.put("title", "First title");
        assertThat(putPosition(b.recruiter(), id, first).status()).isEqualTo(200);
        stale.put("status", "ON_HOLD");
        assertThat(putPosition(b.recruiter(), id, stale).status()).isEqualTo(409);
        Map<String, Object> fresh = form(b.recruiter(), id);
        assertThat(fresh).containsEntry("title", "First title");
        fresh.put("status", "ON_HOLD");
        assertThat(putPosition(b.recruiter(), id, fresh).status()).isEqualTo(200);
        assertThat(read(b.recruiter(), id)).containsEntry("status", "ON_HOLD")
                .containsEntry("title", "First title");
    }

    @Test
    void req_5_c_a_renamed_skill_does_not_count_as_a_change() throws Exception {
        Bench b = bench("Rename while editing");
        String java = skill(b.recruiter(), "Java");
        String id = falcon(b, java);
        Map<String, Object> open = form(b.recruiter(), id);
        assertThat(rename(b.admin(), java, "Java", "Java SE").status()).isEqualTo(200);
        open.put("title", "Saved anyway");
        assertThat(putPosition(b.recruiter(), id, open).status()).isEqualTo(200);
        assertThat(skillsOf(read(b.recruiter(), id))).containsExactly("Java SE");
    }
}
