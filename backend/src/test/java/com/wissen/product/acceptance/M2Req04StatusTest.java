package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.auth.SignedInUser;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req04StatusTest extends BenchApi {

    private String opened(Bench b, String status) throws Exception {
        String java = skill(b.recruiter(), "Java");
        return added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", status, "2024-11-01", java));
    }

    private void setStatus(SignedInUser who, String id, String status) throws Exception {
        Map<String, Object> body = form(who, id);
        body.put("status", status);
        Answer answer = putPosition(who, id, body);
        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
    }

    @Test
    void req_4_a_a_cancelled_position_stays_in_the_list() throws Exception {
        Bench b = bench("Cancel");
        String id = opened(b, "OPEN");
        setStatus(b.recruiter(), id, "CANCELLED");
        assertThat(read(b.recruiter(), id)).containsEntry("status", "CANCELLED");
        assertThat(codes(b.recruiter())).containsExactly("Falcon");
    }

    @Test
    void req_4_b_reopening_keeps_the_date_opened() throws Exception {
        Bench b = bench("Reopen");
        String id = opened(b, "CANCELLED");
        setStatus(b.recruiter(), id, "OPEN");
        assertThat(read(b.recruiter(), id)).containsEntry("status", "OPEN")
                .containsEntry("dateOpened", "2024-11-01");
    }

    @Test
    void req_4_d_a_delivery_manager_cannot_change_the_status() throws Exception {
        Bench b = bench("Manager status");
        String id = opened(b, "OPEN");
        Map<String, Object> body = form(b.manager(), id);
        body.put("status", "CANCELLED");
        assertThat(putPosition(b.manager(), id, body).status()).isEqualTo(403);
        assertThat(read(b.manager(), id)).containsEntry("status", "OPEN");
    }
}
