package com.wissen.product.web;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** The one place that writes CSV files. A spreadsheet must never run a cell as a formula. */
public final class CsvDownload {

    private static final Pattern FORMULA = Pattern.compile("^ *[=+\\-@\\t\\r\\n]");
    // Some spreadsheets split at semicolons, tabs or line breaks, so a new cell can start inside one.
    private static final Pattern INSIDE = Pattern.compile("([;\\t\\r\\n] *)(?=[=+\\-@])");

    private CsvDownload() {
    }

    /** The whole file, built before anything is sent. A null cell is left empty. */
    public static ResponseEntity<byte[]> of(String filename, List<String> header,
            List<List<String>> rows) {
        StringBuilder text = new StringBuilder("\uFEFF");
        line(text, header);
        rows.forEach(row -> line(text, row));
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(text.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void line(StringBuilder text, List<String> cells) {
        text.append(cells.stream().map(CsvDownload::cell).collect(Collectors.joining(",")))
                .append("\r\n");
    }

    private static String cell(String value) {
        String safe = value == null ? "" : value;
        safe = INSIDE.matcher(safe).replaceAll("$1'");
        if (FORMULA.matcher(safe).find()) {
            safe = "'" + safe;
        }
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
