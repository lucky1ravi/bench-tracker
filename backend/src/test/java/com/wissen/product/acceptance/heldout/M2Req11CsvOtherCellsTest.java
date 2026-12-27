package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.acceptance.BenchApi;
import java.util.*;
import org.junit.jupiter.api.Test;

class M2Req11CsvOtherCellsTest extends BenchApi {

    @Test
    void req_11_b_formulas_in_code_name_location_and_skill_are_harmless_too() throws Exception {
        Bench b = bench("Formula everywhere");
        String sum = skill(b.recruiter(), "@SUM(A1)");
        added(b.recruiter(), position("+cmd", "Dev", "-2+3", "OPEN", "2024-03-03", sum));
        List<String> row = csv(b.manager(), "/api/positions/csv", Map.of()).get(1);
        assertThat(row.get(0)).isEqualTo("'+cmd");
        assertThat(row.get(2)).isEqualTo("'@SUM(A1)");
        assertThat(row.get(3)).isEqualTo("'-2+3");
    }
}
