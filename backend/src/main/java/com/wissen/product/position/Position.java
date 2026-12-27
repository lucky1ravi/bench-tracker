package com.wissen.product.position;

import com.wissen.product.skill.SkillRepository.Skill;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** One seat to be filled, with its skills by name. */
public record Position(UUID id, String codeName, String title, List<Skill> skills, String location,
        PositionStatus status, LocalDate dateOpened, int version) {

    Position withSkills(List<Skill> others) {
        return new Position(id, codeName, title, others, location, status, dateOpened, version);
    }

    Position withVersion(int other) {
        return new Position(id, codeName, title, skills, location, status, dateOpened, other);
    }

    /** Whether both say the same, however often either was saved. */
    boolean sameValues(Position other) {
        return equals(new Position(other.id, other.codeName, other.title, other.skills,
                other.location, other.status, other.dateOpened, version));
    }
}
