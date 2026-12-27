package com.wissen.product.skill;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The skills of the company in scope. Use only inside a CompanyScope. */
@Repository
@RequiredArgsConstructor
public class SkillRepository {

    public record Skill(UUID id, String name) {
    }

    private final JdbcClient database;

    /** By the name in small letters, the same on every server. */
    List<Skill> all() {
        return database.sql("SELECT id, name FROM skills ORDER BY name_key COLLATE \"C\"")
                .query((row, index) -> new Skill(row.getObject(1, UUID.class), row.getString(2)))
                .list();
    }

    /** Those of these skills that the company has, by name, in one query. */
    public List<Skill> withIds(List<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return database.sql("""
                        SELECT id, name FROM skills WHERE id IN (:ids)
                        ORDER BY name_key COLLATE "C"
                        """)
                .param("ids", ids)
                .query((row, index) -> new Skill(row.getObject(1, UUID.class), row.getString(2)))
                .list();
    }

    /** The name of the skill with this key, as it is written. */
    Optional<String> nameWithKey(String key) {
        return database.sql("SELECT name FROM skills WHERE name_key = :key")
                .param("key", key)
                .query(String.class)
                .optional();
    }

    long count() {
        return database.sql("SELECT count(*) FROM skills").query(Long.class).single();
    }

    /** Makes additions to one company's skills take turns, until the transaction ends. */
    void takeTurns(UUID company) {
        database.sql("SELECT pg_advisory_xact_lock(hashtextextended(:list, 0))")
                .param("list", "skills " + company)
                .query((row, index) -> company)
                .single();
    }

    void add(UUID id, UUID company, String name, String key) {
        database.sql("""
                        INSERT INTO skills (id, company_id, name, name_key)
                        VALUES (:id, :company, :name, :key)
                        """)
                .param("id", id)
                .param("company", company)
                .param("name", name)
                .param("key", key)
                .update();
    }
}
