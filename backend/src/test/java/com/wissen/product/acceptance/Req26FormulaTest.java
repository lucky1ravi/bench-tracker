package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req26FormulaTest extends Acceptance {

    private static final String DANGEROUS = "=+-@\t\r\n";

    private static void harmless(List<List<String>> rows) {
        for (List<String> row : rows) {
            for (String cell : row) {
                String start = cell.replaceFirst("^ +", "");
                if (!start.isEmpty()) {
                    assertThat(DANGEROUS.indexOf(start.charAt(0))).as("cell " + cell).isEqualTo(-1);
                }
            }
        }
    }

    @Test
    void req_26_a_names_that_look_like_formulas_are_harmless_in_the_user_file() throws Exception {
        SignedInUser admin = company("Formula");
        List<String> names = List.of("=1+1", "+cmd", "-2+3", "@SUM(A1)");
        for (String name : names) {
            assertThat(add(admin, name, newEmail(), "ADMIN", TEMPORARY).status()).isEqualTo(201);
        }
        List<List<String>> rows = csv(admin, "/api/team/csv", Map.of());
        harmless(rows);
        for (String name : names) {
            assertThat(rows).anySatisfy(row -> assertThat(row.get(0)).endsWith(name));
        }
    }

    @Test
    void req_26_b_commas_quotes_and_accents_stay_in_one_readable_cell() throws Exception {
        SignedInUser admin = company("Accents");
        String name = "Chloé \"CJ\", Müller";
        assertThat(add(admin, name, newEmail(), "ADMIN", TEMPORARY).status()).isEqualTo(201);
        Answer file = download(admin, "/api/team/csv", Map.of());
        assertThat(file.status()).isEqualTo(200);
        // The mark by which a spreadsheet knows that the file is UTF-8.
        assertThat(file.body()).startsWith("\uFEFF");
        assertThat(parse(file.body())).anySatisfy(row -> {
            assertThat(row).hasSize(4);
            assertThat(row.get(0)).isEqualTo(name);
        });
    }
}
