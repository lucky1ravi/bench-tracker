package com.wissen.product.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvDownloadTest {

    /** A list that the app doesn't have: later lists get the same protection. */
    @Test
    void makes_formula_cells_of_any_list_harmless() {
        var file = CsvDownload.of("parts.csv", List.of("Part", "Note"), List.of(
                List.of("=2*3", "  +4"),
                List.of("-5", "@here"),
                List.of("\tindented", "\nsecond line"),
                Arrays.asList("a \"b\", c", null)));

        assertThat(new String(file.getBody(), StandardCharsets.UTF_8)).isEqualTo("\uFEFF"
                + "\"Part\",\"Note\"\r\n"
                + "\"'=2*3\",\"'  +4\"\r\n"
                + "\"'-5\",\"'@here\"\r\n"
                + "\"'\tindented\",\"'\nsecond line\"\r\n"
                + "\"a \"\"b\"\", c\",\"\"\r\n");
    }

    @Test
    void a_formula_after_a_semicolon_or_line_break_is_harmless_too() {
        var file = CsvDownload.of("parts.csv", List.of("Skills"), List.of(
                List.of("Java; =2*3"), List.of("Lead;+4"), List.of("one\n@two"),
                List.of("Java; AWS; C-sharp")));

        assertThat(new String(file.getBody(), StandardCharsets.UTF_8)).isEqualTo("\uFEFF"
                + "\"Skills\"\r\n"
                + "\"Java; '=2*3\"\r\n"
                + "\"Lead;'+4\"\r\n"
                + "\"one\n'@two\"\r\n"
                + "\"Java; AWS; C-sharp\"\r\n");
    }
}
