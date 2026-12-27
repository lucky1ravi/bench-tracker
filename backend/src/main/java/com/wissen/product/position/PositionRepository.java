package com.wissen.product.position;

import com.wissen.product.skill.SkillRepository.Skill;
import com.wissen.product.web.CleanText;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The positions of the company in scope. Use only inside a CompanyScope. */
@Repository
@RequiredArgsConstructor
class PositionRepository {

    private static final String COLUMNS =
            "id, code_name, title, location, status, opened_on, version";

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
        Map<UUID, List<Skill>> skills = skillsOf(List.of(id));
        return database.sql("SELECT " + COLUMNS + " FROM positions WHERE id = :id")
                .param("id", id)
                .query((row, index) -> position(row, skills.get(id)))
                .optional();
    }

    long count() {
        return database.sql("SELECT count(*) FROM positions").query(Long.class).single();
    }

    /** By date opened, newest first, and on one day the one added last first. */
    List<Position> newest(int limit, long offset) {
        List<UUID> ids = database.sql("""
                        SELECT id FROM positions
                        ORDER BY opened_on DESC, number DESC LIMIT :limit OFFSET :offset
                        """)
                .param("limit", limit)
                .param("offset", offset)
                .query(UUID.class)
                .list();
        if (ids.isEmpty()) {
            return List.of();
        }
        // The skills of the whole page at once, not one question for each position.
        Map<UUID, List<Skill>> skills = skillsOf(ids);
        return database.sql("SELECT " + COLUMNS + " FROM positions WHERE id IN (:ids) "
                        + "ORDER BY opened_on DESC, number DESC")
                .param("ids", ids)
                .query((row, index) -> position(row, skills.get(row.getObject(1, UUID.class))))
                .list();
    }

    /** The skills of each of these positions, by name. */
    private Map<UUID, List<Skill>> skillsOf(List<UUID> positions) {
        return database.sql("""
                        SELECT p.position_id, s.id, s.name
                        FROM position_skills p JOIN skills s ON s.id = p.skill_id
                        WHERE p.position_id IN (:positions)
                        ORDER BY s.name_key COLLATE "C"
                        """)
                .param("positions", positions)
                .query((row, index) -> Map.entry(row.getObject(1, UUID.class),
                        new Skill(row.getObject(2, UUID.class), row.getString(3))))
                .list()
                .stream()
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }

    private static Position position(ResultSet row, List<Skill> skills) throws SQLException {
        return new Position(row.getObject(1, UUID.class), row.getString(2), row.getString(3),
                skills == null ? List.of() : skills, row.getString(4),
                PositionStatus.valueOf(row.getString(5)), row.getObject(6, LocalDate.class),
                row.getInt(7));
    }
}
