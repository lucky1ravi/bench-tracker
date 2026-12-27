package com.wissen.product.position;

import com.wissen.product.skill.SkillRepository.Skill;
import com.wissen.product.web.CleanText;
import com.wissen.product.web.InputException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** What a position must be like before it is saved. Only the server holds these rules. */
final class PositionRules {

    /** A position as it is sent: nothing in it is checked yet. */
    record Sent(UUID id, String codeName, String title, List<String> skillIds, String location,
            String status, String dateOpened, Integer version) {

        /** When editing, the address says which position it is. */
        Sent withId(UUID id) {
            return new Sent(id, codeName, title, skillIds, location, status, dateOpened, version);
        }
    }

    /** More ids than this are not even looked up. */
    static final int MOST_IDS_READ = 100;

    private static final int CODE_NAME_LENGTH = 60;
    private static final int TITLE_LENGTH = 100;
    private static final int LOCATION_LENGTH = 100;
    private static final int MOST_SKILLS = 10;
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern ID =
            Pattern.compile("\\p{XDigit}{8}(-\\p{XDigit}{4}){3}-\\p{XDigit}{12}");

    private PositionRules() {
    }

    /** The ids worth looking up, each once. None when there are too many to read. */
    static List<UUID> idsToLookUp(Sent sent) {
        List<String> ids = skillIds(sent);
        if (ids.size() > MOST_IDS_READ) {
            return List.of();
        }
        return ids.stream()
                .flatMap(id -> id(id).stream())
                .distinct()
                .toList();
    }

    /** The id that this text is, if it is written as one. */
    static Optional<UUID> id(String text) {
        return text != null && ID.matcher(text).matches()
                ? Optional.of(UUID.fromString(text))
                : Optional.empty();
    }

    /**
     * The position to save, or every problem at once in the order of the form.
     * found are the skills of this company among idsToLookUp.
     */
    static Position checked(Sent sent, List<Skill> found, LocalDate today) {
        List<String> problems = new ArrayList<>();
        String codeName = text(sent.codeName(), "Code name", CODE_NAME_LENGTH, problems);
        String title = text(sent.title(), "Title", TITLE_LENGTH, problems);
        checkSkills(sent, found, problems);
        String location = text(sent.location(), "Location", LOCATION_LENGTH, problems);
        PositionStatus status = status(sent.status(), problems);
        LocalDate dateOpened = dateOpened(sent.dateOpened(), today, problems);
        // The form makes the id; without one, a second Save could add a second position.
        if (sent.id() == null) {
            problems.add("Open the form again.");
        }
        if (!problems.isEmpty()) {
            throw new InputException(problems);
        }
        return new Position(sent.id(), codeName, title, found, location, status, dateOpened, 1);
    }

    private static List<String> skillIds(Sent sent) {
        return sent.skillIds() == null ? List.of() : sent.skillIds();
    }

    private static String text(String typed, String label, int most, List<String> problems) {
        String text = CleanText.of(typed).orElse(null);
        if (text == null) {
            problems.add(label + " has a character that can't be seen. Type it again.");
        } else if (text.isEmpty()) {
            problems.add(label + " is missing.");
        } else if (text.codePointCount(0, text.length()) > most) {
            problems.add(label + " can be at most " + most + " characters (it has "
                    + text.codePointCount(0, text.length()) + ").");
        }
        return text;
    }

    private static void checkSkills(Sent sent, List<Skill> found, List<String> problems) {
        List<String> ids = skillIds(sent);
        if (ids.isEmpty()) {
            problems.add("Add at least one skill.");
            return;
        }
        boolean read = ids.size() <= MOST_IDS_READ;
        // One skill is on a position only once, however often it was sent.
        long count = read
                ? ids.stream().map(id -> Objects.toString(id, "").toLowerCase(Locale.ROOT))
                        .distinct().count()
                : ids.size();
        if (count > MOST_SKILLS) {
            problems.add("A position can have at most " + MOST_SKILLS + " skills (it has " + count + ").");
        }
        if (read && found.size() < count) {
            problems.add("A chosen skill is not in the list. Load the page again.");
        }
    }

    private static PositionStatus status(String sent, List<String> problems) {
        PositionStatus status = PositionStatus.named(sent).orElse(null);
        if (status == null) {
            problems.add("Choose a status.");
        }
        return status;
    }

    private static LocalDate dateOpened(String sent, LocalDate today, List<String> problems) {
        LocalDate date = date(sent);
        if (date == null) {
            problems.add("Enter the date opened.");
        } else if (date.isAfter(today)) {
            problems.add("Date opened can't be in the future.");
        }
        return date;
    }

    // Null for anything but a real day written as 2026-12-27.
    private static LocalDate date(String sent) {
        if (sent == null || !DATE.matcher(sent).matches()) {
            return null;
        }
        try {
            return LocalDate.parse(sent);
        } catch (DateTimeParseException noSuchDay) {
            return null;
        }
    }
}
