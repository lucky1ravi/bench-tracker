package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req06ListTest extends BenchApi {

    @Test
    void req_6_a_fifty_newest_first_and_the_other_ten_on_page_two() throws Exception {
        Bench b = bench("Sixty");
        String java = skill(b.recruiter(), "Java");
        // Added in a mixed order, so that the date decides and not the order of adding.
        for (int i = 0; i < 60; i++) {
            int day = i * 7 % 60;
            added(b.recruiter(), position("P" + day, "Developer", "Pune", "OPEN",
                    LocalDate.of(2024, 1, 1).plusDays(day).toString(), java));
        }
        List<String> first = codes(b.manager());
        List<String> second = codes(b.manager(), "page", "2");
        assertThat(first).hasSize(50).startsWith("P59", "P58").endsWith("P10");
        assertThat(second).hasSize(10).startsWith("P9").endsWith("P0");
        assertThat(total(b.manager())).isEqualTo(60);
        assertThat(JsonPath.<Number>read(list(b.manager()).body(), "$.pages").intValue())
                .isEqualTo(2);
    }

    @Test
    void req_6_d_a_member_is_refused_positions_and_skills() throws Exception {
        Bench b = bench("Member");
        SignedInUser member = user(b.admin().companyId(), Role.valueOf("MEMBER"));
        for (String path : List.of("/api/positions", "/api/positions/csv",
                "/api/positions/locations", "/api/skills")) {
            assertThat(send(get(path).with(as(member))).status()).as(path).isEqualTo(403);
        }
        assertThat(postSkill(member, "Java").status()).isEqualTo(403);
    }

    @Test
    void req_6_d_someone_not_signed_in_is_refused() throws Exception {
        assertThat(send(get("/api/positions")).status()).isEqualTo(401);
    }

    @Test
    void req_6_e_another_companys_positions_and_skills_are_not_shown() throws Exception {
        Bench ours = bench("Ours");
        Bench theirs = bench("Theirs");
        String java = skill(theirs.recruiter(), "Java");
        added(theirs.recruiter(),
                position("Secret", "Developer", "Delhi", "OPEN", "2024-11-01", java));
        assertThat(total(ours.recruiter())).isZero();
        assertThat(skillNames(ours.recruiter())).isEmpty();
        Answer places = send(get("/api/positions/locations").with(as(ours.recruiter())));
        assertThat(places.status()).isEqualTo(200);
        assertThat(places.body()).doesNotContain("Delhi");
        Answer borrowed = postPosition(ours.recruiter(),
                position("Falcon", "Developer", "Pune", "OPEN", "2024-11-01", java));
        assertThat(borrowed.status()).isEqualTo(400);
        assertThat(total(ours.recruiter())).isZero();
    }
}
