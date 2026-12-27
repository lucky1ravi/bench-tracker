package com.wissen.product.skill;

import com.wissen.product.account.AccountRepository;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.history.History;
import com.wissen.product.skill.SkillRepository.Skill;
import com.wissen.product.web.AppException;
import com.wissen.product.web.CleanText;
import com.wissen.product.web.InputException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** The one list of skills that a company shares. */
@Service
@RequiredArgsConstructor
public class SkillService {

    private static final int NAME_LENGTH = 50;
    private static final int MOST_SKILLS = 1000;

    private final CompanyScope scope;
    private final SkillRepository skills;
    private final AccountRepository accounts;
    private final History history;

    public List<Skill> all(UUID company) {
        return scope.call(company, skills::all);
    }

    public Skill add(UUID company, UUID actor, String typed) {
        Skill skill = new Skill(UUID.randomUUID(), checked(typed));
        String key = CleanText.key(skill.name());
        scope.run(company, () -> {
            skills.takeTurns(company);
            skills.nameWithKey(key).ifPresent(there -> {
                throw new AppException(HttpStatus.CONFLICT, "SKILL_EXISTS",
                        "This skill already exists: " + there + ".");
            });
            if (skills.count() >= MOST_SKILLS) {
                throw new AppException(HttpStatus.CONFLICT, "SKILL_LIMIT",
                        "The list is full: there can be at most 1,000 skills.");
            }
            skills.add(skill.id(), company, skill.name(), key);
            history.add(company, accounts.byId(actor).orElseThrow().asWho(),
                    new History.Subject("Skill", skill.id(), skill.name()), "Name",
                    null, skill.name());
        });
        return skill;
    }

    private static String checked(String typed) {
        String name = CleanText.of(typed).orElseThrow(() -> refused(
                "The skill name has a character that can't be seen. Type it again."));
        if (name.isEmpty()) {
            throw refused("Enter a skill name.");
        }
        int length = name.codePointCount(0, name.length());
        if (length > NAME_LENGTH) {
            throw refused("A skill name can be at most " + NAME_LENGTH + " characters (it has "
                    + length + ").");
        }
        return name;
    }

    private static InputException refused(String problem) {
        return new InputException(List.of(problem));
    }
}
