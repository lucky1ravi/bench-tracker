package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req09LocationFilterTest extends BenchApi {

    private List<String> locations(SignedInUser who) throws Exception {
        Answer answer = send(get("/api/positions/locations").with(as(who)));
        assertThat(answer.status()).as("locations: " + answer.body()).isEqualTo(200);
        return JsonPath.read(answer.body(), "$");
    }

    @Test
    void req_9_a_one_location_in_three_spellings_is_offered_once() throws Exception {
        Bench b = bench("Places");
        String java = skill(b.recruiter(), "Java");
        // The first added has the older date, so the list's order can't pick the spelling.
        added(b.recruiter(), position("A", "Dev", "Pune", "OPEN", "2024-01-01", java));
        added(b.recruiter(), position("B", "Dev", "pune", "OPEN", "2024-02-01", java));
        added(b.recruiter(), position("C", "Dev", " PUNE ", "OPEN", "2024-03-01", java));
        added(b.recruiter(), position("D", "Dev", "Chennai", "OPEN", "2024-04-01", java));
        assertThat(locations(b.manager())).containsExactlyInAnyOrder("Pune", "Chennai");
        assertThat(codes(b.manager(), "location", "Pune")).containsExactly("C", "B", "A");
    }

    @Test
    void req_9_b_without_positions_no_location_is_offered() throws Exception {
        Bench b = bench("No places");
        assertThat(locations(b.recruiter())).isEmpty();
    }
}
