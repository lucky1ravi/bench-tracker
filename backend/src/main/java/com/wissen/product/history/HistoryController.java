package com.wissen.product.history;

import com.wissen.product.auth.SignedInUser;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.web.AppException;
import com.wissen.product.web.CsvDownload;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class HistoryController {

    // What the database can compare. A browser can name days far outside of it.
    private static final Instant EARLIEST = Instant.parse("0000-01-01T00:00:00Z");
    private static final Instant LATEST = Instant.parse("+10001-01-01T00:00:00Z");

    private final CompanyScope scope;
    private final History history;

    @GetMapping("/api/history")
    History.Page history(@AuthenticationPrincipal SignedInUser user,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String before,
            @RequestParam(required = false) String who,
            @RequestParam(required = false) String kind) {
        if (page < 1) {
            throw new AppException(HttpStatus.BAD_REQUEST, "There is no such page.");
        }
        History.Filter filter = filter(from, before, who, kind);
        return scope.call(user.companyId(), () -> history.page(page, filter));
    }

    @GetMapping("/api/history/csv")
    ResponseEntity<byte[]> csv(@AuthenticationPrincipal SignedInUser user,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String before,
            @RequestParam(required = false) String who,
            @RequestParam(required = false) String kind) {
        History.Filter filter = filter(from, before, who, kind);
        List<List<String>> rows = scope.call(user.companyId(), () -> history.all(filter)).stream()
                .map(HistoryController::row)
                .toList();
        return CsvDownload.of("change-log.csv", List.of("Time (UTC)", "Changed by",
                "Kind of record", "Record", "Field", "Old value", "New value"), rows);
    }

    private static List<String> row(History.Entry entry) {
        // Arrays.asList, unlike List.of, takes the empty values.
        return Arrays.asList(entry.when().truncatedTo(ChronoUnit.SECONDS).toString(),
                entry.who(), entry.kind(), entry.record(), entry.field(),
                entry.oldValue(), entry.newValue());
    }

    /** An empty value filters nothing, like a missing one. */
    private static History.Filter filter(String from, String before, String who, String kind) {
        Instant start = moment(from);
        Instant end = moment(before);
        if (start != null && end != null && !start.isBefore(end)) {
            throw wrongDates();
        }
        return new History.Filter(start, end, person(who), given(kind));
    }

    private static String given(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static Instant moment(String value) {
        if (given(value) == null) {
            return null;
        }
        try {
            Instant moment = Instant.parse(value);
            if (moment.isBefore(EARLIEST) || moment.isAfter(LATEST)) {
                throw wrongDates();
            }
            return moment;
        } catch (DateTimeParseException unreadable) {
            throw wrongDates();
        }
    }

    private static String person(String who) {
        if (given(who) == null || who.equals("system")) {
            return given(who);
        }
        try {
            return UUID.fromString(who).toString();
        } catch (IllegalArgumentException unreadable) {
            throw new AppException(HttpStatus.BAD_REQUEST, "There is no such person.");
        }
    }

    private static AppException wrongDates() {
        return new AppException(HttpStatus.BAD_REQUEST, "DATES_WRONG",
                "The dates are wrong: the from date is after the to date.");
    }
}
