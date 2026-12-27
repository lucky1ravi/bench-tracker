package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.auth.SignedInUser;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req16NoDeleteTest extends BenchApi {

    @Test
    void req_16_b_delete_calls_are_refused_and_the_records_stay() throws Exception {
        Bench b = bench("No delete");
        String java = skill(b.recruiter(), "Java");
        String id = added(b.recruiter(),
                position("Falcon", "Dev", "Pune", "OPEN", "2024-03-03", java));
        for (SignedInUser who : List.of(b.admin(), b.recruiter())) {
            assertThat(remove(who, "/api/positions/" + id).status()).isIn(403, 404, 405);
            assertThat(remove(who, "/api/skills/" + java).status()).isIn(403, 404, 405);
        }
        assertThat(read(b.admin(), id)).containsEntry("codeName", "Falcon");
        assertThat(skillNames(b.admin())).containsExactly("Java");
    }
}
