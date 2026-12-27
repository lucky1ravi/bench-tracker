package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req02DateOpenedTest extends BenchApi {

    private static String indiaToday() {
        return LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();
    }

    private String serverToday(SignedInUser who) throws Exception {
        Answer answer = send(get("/api/positions/today").with(as(who)));
        assertThat(answer.status()).as("today: " + answer.body()).isEqualTo(200);
        return JsonPath.read(answer.body(), "$.date");
    }

    @Test
    void req_2_a_today_is_the_date_in_india() throws Exception {
        Bench b = bench("Today");
        // Taken before and after, so that midnight in India can't break it.
        String before = indiaToday();
        String said = serverToday(b.recruiter());
        assertThat(said).isIn(before, indiaToday());
    }

    @Test
    void req_2_b_tomorrow_in_india_is_refused_when_adding_and_editing() throws Exception {
        Bench b = bench("Future");
        String java = skill(b.recruiter(), "Java");
        String id = added(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "OPEN", "2024-11-01", java));
        String day;
        Answer add;
        Answer edit;
        // Asked again if India's day changed in between.
        do {
            day = indiaToday();
            String tomorrow = LocalDate.parse(day).plusDays(1).toString();
            add = postPosition(b.recruiter(),
                    position("Teak", "QA engineer", "Pune", "OPEN", tomorrow, java));
            Map<String, Object> body = form(b.recruiter(), id);
            body.put("dateOpened", tomorrow);
            edit = putPosition(b.recruiter(), id, body);
        } while (!day.equals(indiaToday()));
        assertThat(add.status()).isEqualTo(400);
        assertThat(add.body()).containsIgnoringCase("future");
        assertThat(edit.status()).isEqualTo(400);
        assertThat(total(b.recruiter())).isEqualTo(1);
        assertThat(read(b.recruiter(), id)).containsEntry("dateOpened", "2024-11-01");
    }

    @Test
    void req_2_c_a_date_a_year_ago_and_today_are_saved() throws Exception {
        Bench b = bench("Past");
        String java = skill(b.recruiter(), "Java");
        for (String date : List.of(LocalDate.parse(indiaToday()).minusYears(1).toString(),
                indiaToday())) {
            String id = added(b.recruiter(),
                    position("Falcon", "Java developer", "Pune", "OPEN", date, java));
            assertThat(read(b.recruiter(), id)).containsEntry("dateOpened", date);
        }
    }

    @Test
    void req_2_d_an_empty_date_is_refused() throws Exception {
        Bench b = bench("No date");
        String java = skill(b.recruiter(), "Java");
        Answer answer = postPosition(b.recruiter(),
                position("Falcon", "Java developer", "Pune", "OPEN", "", java));
        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.body()).containsIgnoringCase("date");
        assertThat(total(b.recruiter())).isZero();
    }
}
