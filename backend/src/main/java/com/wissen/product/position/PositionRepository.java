package com.wissen.product.position;

import com.wissen.product.skill.SkillRepository.Skill;
import com.wissen.product.web.CleanText;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The positions of the company in scope. Use only inside a CompanyScope. */
@Repository
@RequiredArgsConstructor
class PositionRepository {

    private final JdbcClient database;

    /** False, and nothing added, when a position with this id is already saved. */
    boolean add(UUID company, Position position) {
        return database.sql("""
                        INSERT INTO positions (id, company_id, code_name, title, location,
                               location_key, status, opened_on)
                        VALUES (:id, :company, :codeName, :title, :location, :key, :status, :opened)
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", position.id())
                .param("company", company)
                .param("codeName", position.codeName())
                .param("title", position.title())
                .param("location", position.location())
                .param("key", CleanText.key(position.location()))
                .param("status", position.status().name())
                .param("opened", position.dateOpened())
                .update() == 1;
    }

    /** The skills must be ones that this company can see. */
    void addSkills(UUID company, UUID position, List<Skill> skills) {
        database.sql("""
                        INSERT INTO position_skills (company_id, position_id, skill_id)
                        SELECT :company, :position, id FROM skills WHERE id IN (:skills)
                        """)
                .param("company", company)
                .param("position", position)
                .param("skills", skills.stream().map(Skill::id).toList())
                .update();
    }

    Optional<Position> byId(UUID id) {
        List<Skill> skills = database.sql("""
                        SELECT s.id, s.name
                        FROM position_skills p JOIN skills s ON s.id = p.skill_id
                        WHERE p.position_id = :id
                        ORDER BY s.name_key COLLATE "C"
                        """)
                .param("id", id)
                .query((row, index) -> new Skill(row.getObject(1, UUID.class), row.getString(2)))
                .list();
        return database.sql("""
                        SELECT code_name, title, location, status, opened_on, version
                        FROM positions WHERE id = :id
                        """)
                .param("id", id)
                .query((row, index) -> new Position(id, row.getString(1), row.getString(2), skills,
                        row.getString(3), PositionStatus.valueOf(row.getString(4)),
                        row.getObject(5, LocalDate.class), row.getInt(6)))
                .optional();
    }
}
