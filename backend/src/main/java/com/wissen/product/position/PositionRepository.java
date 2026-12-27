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

    /** One text for the list and the count, so that both pick the same positions. */
    private static final String MATCHING = """
             WHERE (CAST(:status AS text) IS NULL OR status = :status)
               AND (CAST(:skill AS uuid) IS NULL
                    OR id IN (SELECT position_id FROM position_skills WHERE skill_id = :skill))
               AND (CAST(:location AS text) IS NULL OR location_key = :location)
            """;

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

    /** As byId, and nobody else can change the position until the transaction ends. */
    Optional<Position> lockedById(UUID id) {
        // Locked first, so that the values read next are those of the latest save.
        database.sql("SELECT id FROM positions WHERE id = :id FOR UPDATE")
                .param("id", id)
                .query(UUID.class)
                .optional();
        return byId(id);
    }

    void update(Position position) {
        database.sql("""
                        UPDATE positions SET code_name = :codeName, title = :title,
                               location = :location, location_key = :key, status = :status,
                               opened_on = :opened, version = :version
                        WHERE id = :id
                        """)
                .param("id", position.id())
                .param("codeName", position.codeName())
                .param("title", position.title())
                .param("location", position.location())
                .param("key", CleanText.key(position.location()))
                .param("status", position.status().name())
                .param("opened", position.dateOpened())
                .param("version", position.version())
                .update();
    }

    void removeSkills(UUID position) {
        database.sql("DELETE FROM position_skills WHERE position_id = :position")
                .param("position", position)
                .update();
    }

    long count(PositionFilter filter) {
        return matching("SELECT count(*) FROM positions" + MATCHING, filter)
                .query(Long.class)
                .single();
    }

    /** By date opened, newest first, and on one day the one added last first. */
    List<Position> newest(PositionFilter filter, int limit, long offset) {
        List<UUID> ids = matching("SELECT id FROM positions" + MATCHING
                        + "ORDER BY opened_on DESC, number DESC LIMIT :limit OFFSET :offset", filter)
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

    /** Each location in use once, spelled as on the position that was added first. */
    List<String> locations() {
        return database.sql("""
                        SELECT DISTINCT ON (location_key COLLATE "C") location
                        FROM positions
                        ORDER BY location_key COLLATE "C", number
                        """)
                .query(String.class)
                .list();
    }

    private JdbcClient.StatementSpec matching(String sql, PositionFilter filter) {
        return database.sql(sql)
                .param("status", filter.status() == null ? null : filter.status().name())
                .param("skill", filter.skill())
                .param("location", filter.locationKey());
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
