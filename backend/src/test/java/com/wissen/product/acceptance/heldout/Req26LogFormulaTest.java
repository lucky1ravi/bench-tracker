package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;
import com.wissen.product.acceptance.Acceptance;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req26LogFormulaTest extends Acceptance {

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
    void req_26_a_formulas_are_harmless_in_the_change_log_file_too() throws Exception {
        SignedInUser admin = company("Log formula");
        SignedInUser user = staff(admin);
        assertThat(change(admin, admin.id(), Map.of("name", "@admin")).ok()).isTrue();
        assertThat(change(admin, user.id(), Map.of("name", "=HYPERLINK(1)")).ok()).isTrue();
        assertThat(change(admin, user.id(), Map.of("name", "-10+2")).ok()).isTrue();
        List<List<String>> rows = csv(admin, "/api/history/csv", Map.of());
        assertThat(rows).hasSize(4);
        harmless(rows);
    }
}
