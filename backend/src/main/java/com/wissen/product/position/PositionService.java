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
import java.util.UUID;
import java.util.stream.Collectors;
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

    List<String> locations(UUID company) {
        return scope.call(company, positions::locations);
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(INDIA));
    }

    public Position byId(UUID company, UUID id) {
        return scope.call(company, () -> positions.byId(id))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Position not found."));
    }

    /** Sending the same position again gives the stored one and changes nothing. */
    Position add(UUID company, UUID actor, PositionRules.Sent sent) {
        List<UUID> ids = PositionRules.idsToLookUp(sent);
        // A list too long to read is refused before the database is asked anything.
        if (sent.skillIds() != null && sent.skillIds().size() > PositionRules.MOST_IDS_READ) {
            PositionRules.checked(sent, List.of(), today());
        }
        return scope.call(company, () -> {
            Position position = PositionRules.checked(sent, skills.withIds(ids), today());
            if (positions.add(company, position)) {
                positions.addSkills(company, position.id(), position.skills());
                log(company, actor, position);
                return position;
            }
            return positions.byId(position.id())
                    .filter(position::sameValues)
                    .orElseThrow(() -> new AppException(HttpStatus.CONFLICT, "POSITION_ADDED",
                            "This position is already saved with other values."));
        });
    }

    private void log(UUID company, UUID actor, Position position) {
        History.Who who = accounts.byId(actor).orElseThrow().asWho();
        History.Subject subject = new History.Subject("Position", position.id(),
                position.codeName() + ", " + position.title());
        history.add(company, who, subject, "Code name", null, position.codeName());
        history.add(company, who, subject, "Title", null, position.title());
        history.add(company, who, subject, "Skills", null,
                position.skills().stream().map(Skill::name).collect(Collectors.joining("; ")));
        history.add(company, who, subject, "Location", null, position.location());
        history.add(company, who, subject, "Status", null, position.status().getLabel());
        history.add(company, who, subject, "Date opened", null,
                position.dateOpened().format(LOGGED_DATE));
    }
}
