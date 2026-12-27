package com.wissen.product.position;

import com.wissen.product.account.AccountRepository;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.history.History;
import com.wissen.product.skill.SkillRepository;
import com.wissen.product.skill.SkillRepository.Skill;
import com.wissen.product.web.AppException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** The positions that a company has to fill. */
@Service
@RequiredArgsConstructor
public class PositionService {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter LOGGED_DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US);

    private final CompanyScope scope;
    private final PositionRepository positions;
    private final SkillRepository skills;
    private final AccountRepository accounts;
    private final History history;
    private final Clock clock;

    private static final int PAGE = 50;

    /** One page of the list, with how many positions and pages there are in all. */
    record Page(List<Position> entries, long total, long pages) {
    }

    /** The first page is 1. */
    Page page(UUID company, PositionFilter filter, int number) {
        if (number < 1) {
            throw new AppException(HttpStatus.BAD_REQUEST, "There is no such page.");
        }
        return scope.call(company, () -> {
            long total = positions.count(filter);
            return new Page(positions.newest(filter, PAGE, (number - 1L) * PAGE), total,
                    (total + PAGE - 1) / PAGE);
        });
    }

    /** Every match, in the order of the list. */
    List<Position> all(UUID company, PositionFilter filter) {
        return scope.call(company, () -> positions.newest(filter, Integer.MAX_VALUE, 0));
    }

    List<String> locations(UUID company) {
        return scope.call(company, positions::locations);
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(INDIA));
    }

    public Position byId(UUID company, UUID id) {
        return scope.call(company, () -> positions.byId(id))
                .orElseThrow(PositionService::notFound);
    }

    private static AppException notFound() {
        return new AppException(HttpStatus.NOT_FOUND, "Position not found.");
    }

    /** Sending the same position again gives the stored one and changes nothing. */
    Position add(UUID company, UUID actor, PositionRules.Sent sent) {
        List<UUID> ids = PositionRules.idsToLookUp(sent);
        refuseTooManyIds(sent);
        return scope.call(company, () -> {
            Position position = PositionRules.checked(sent, skills.withIds(ids), today());
            if (positions.add(company, position)) {
                positions.addSkills(company, position.id(), position.skills());
                log(company, actor, null, position);
                return position;
            }
            return positions.byId(position.id())
                    .filter(position::sameValues)
                    .orElseThrow(() -> new AppException(HttpStatus.CONFLICT, "POSITION_ADDED",
                            "This position is already saved with other values."));
        });
    }

    /** The version sent is the one the form was opened with. An older one saves nothing. */
    Position edit(UUID company, UUID actor, UUID id, PositionRules.Sent sent) {
        List<UUID> ids = PositionRules.idsToLookUp(sent);
        // With the id from the address, or the form is also said to be out of date.
        refuseTooManyIds(sent.withId(id));
        return scope.call(company, () -> {
            Position stored = positions.lockedById(id).orElseThrow(PositionService::notFound);
            if (!Objects.equals(sent.version(), stored.version())) {
                throw new AppException(HttpStatus.CONFLICT, "POSITION_CHANGED",
                        "Someone else changed this position.");
            }
            // One read of the names for old and new, so that a rename made just now is no change.
            List<UUID> oldIds = stored.skills().stream().map(Skill::id).toList();
            List<Skill> named = skills.withIds(
                    Stream.concat(oldIds.stream(), ids.stream()).distinct().toList());
            Position before = stored.withSkills(having(named, oldIds));
            Position after = PositionRules.checked(sent.withId(id), having(named, ids), today())
                    .withVersion(stored.version() + 1);
            if (before.sameValues(after)) {
                return before;
            }
            positions.update(after);
            positions.removeSkills(id);
            positions.addSkills(company, id, after.skills());
            log(company, actor, before, after);
            return after;
        });
    }

    // A list too long to read is refused before the database is asked anything.
    private void refuseTooManyIds(PositionRules.Sent sent) {
        if (sent.skillIds() != null && sent.skillIds().size() > PositionRules.MOST_IDS_READ) {
            PositionRules.checked(sent, List.of(), today());
        }
    }

    private static List<Skill> having(List<Skill> named, List<UUID> ids) {
        return named.stream().filter(skill -> ids.contains(skill.id())).toList();
    }

    // A name with a semicolon is quoted, so that it never reads like two skills.
    private static String logged(String name) {
        return name.contains(";") || name.contains("\"")
                ? '"' + name.replace("\"", "\"\"") + '"'
                : name;
    }

    /** One entry for each field that differs. before is null for a new position. */
    private void log(UUID company, UUID actor, Position before, Position after) {
        History.Who who = accounts.byId(actor).orElseThrow().asWho();
        History.Subject subject = new History.Subject("Position", after.id(),
                after.codeName() + ", " + after.title());
        BiConsumer<String, Function<Position, String>> entry = (field, value) -> history.add(
                company, who, subject, field,
                before == null ? null : value.apply(before), value.apply(after));
        entry.accept("Code name", Position::codeName);
        entry.accept("Title", Position::title);
        entry.accept("Skills", position -> position.skills().stream()
                .map(skill -> logged(skill.name()))
                .collect(Collectors.joining("; ")));
        entry.accept("Location", Position::location);
        entry.accept("Status", position -> position.status().getLabel());
        entry.accept("Date opened", position -> position.dateOpened().format(LOGGED_DATE));
    }
}
