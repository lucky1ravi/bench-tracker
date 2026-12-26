package com.wissen.product.history;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The change log: who changed what, from which value to which, and when. Entries are only
 * ever added: the database refuses anything else. Record every change of data here, inside
 * the same CompanyScope as the change. Never pass a password, a hash, a key or a code.
 */
@Repository
@RequiredArgsConstructor
public class History {

    /** Who made a change, with the name as it is at that time. */
    public record Who(UUID id, String name) {
        /** For what the app does by itself. */
        public static final Who SYSTEM = new Who(null, "System");
    }

    /** The record that was changed, such as a user, with its name after the change. */
    public record Subject(String kind, UUID id, String name) {
    }

    /** One entry. A value is null when there was none. */
    public record Entry(long id, String who, String kind, String record, String field,
            String oldValue, String newValue, Instant when) {
    }

    public record Page(List<Entry> entries, long total, long pages) {
    }

    /**
     * Which entries to show; null leaves one open. from is included and before is not.
     * who is the person's id, or "system".
     */
    public record Filter(Instant from, Instant before, String who, String kind) {
    }

    private static final int PAGE = 50;

    private final JdbcClient database;

    /** Adds an entry for one field. A field that didn't change gets none. */
    public void add(UUID company, Who who, Subject subject, String field,
            String oldValue, String newValue) {
        if (Objects.equals(oldValue, newValue)) {
            return;
        }
        Objects.requireNonNull(who.name(), "who");
        Objects.requireNonNull(subject.kind(), "kind");
        Objects.requireNonNull(subject.id(), "record");
        Objects.requireNonNull(subject.name(), "record name");
        Objects.requireNonNull(field, "field");
        // "action" and "subject" are the starter's columns, which must not be empty.
        database.sql("""
                        INSERT INTO history (company_id, actor_id, action, subject, who_name,
                               kind, record_id, record_name, field, old_value, new_value)
                        VALUES (:company, :actor, :field, :name, :who,
                               :kind, :record, :name, :field, :old, :new)
                        """)
                .param("company", company)
                .param("actor", who.id())
                .param("who", who.name())
                .param("kind", subject.kind())
                .param("record", subject.id())
                .param("name", subject.name())
                .param("field", field)
                .param("old", oldValue)
                .param("new", newValue)
                .update();
    }

    /** The matching entries, newest first. The first page is 1. */
    public Page page(int number, Filter filter) {
        Map<String, Object> values = values(filter);
        // The same conditions as in entries(): change both together.
        long total = database.sql("""
                        SELECT count(*) FROM history h
                        WHERE (CAST(:from AS timestamptz) IS NULL OR h.happened_at >= :from)
                          AND (CAST(:before AS timestamptz) IS NULL OR h.happened_at < :before)
                          AND (NOT :system OR h.actor_id IS NULL)
                          AND (CAST(:who AS uuid) IS NULL OR h.actor_id = :who)
                          AND (CAST(:kind AS text) IS NULL OR h.kind = :kind)
                        """)
                .params(values).query(Long.class).single();
        return new Page(entries(values, PAGE, (number - 1L) * PAGE), total, (total + PAGE - 1) / PAGE);
    }

    /** Every matching entry, newest first. */
    public List<Entry> all(Filter filter) {
        return entries(values(filter), null, 0);
    }

    /** A size of null gives every entry. */
    private List<Entry> entries(Map<String, Object> values, Integer size, long skip) {
        // The starter's lines have only an action and a subject, and no name of who.
        return database.sql("""
                        SELECT h.id, coalesce(h.who_name, u.name), h.kind,
                               coalesce(h.record_name, h.subject), coalesce(h.field, h.action),
                               h.old_value, h.new_value, h.happened_at
                        FROM history h LEFT JOIN users u ON u.id = h.actor_id
                        WHERE (CAST(:from AS timestamptz) IS NULL OR h.happened_at >= :from)
                          AND (CAST(:before AS timestamptz) IS NULL OR h.happened_at < :before)
                          AND (NOT :system OR h.actor_id IS NULL)
                          AND (CAST(:who AS uuid) IS NULL OR h.actor_id = :who)
                          AND (CAST(:kind AS text) IS NULL OR h.kind = :kind)
                        ORDER BY h.happened_at DESC, h.id DESC
                        LIMIT CAST(:size AS bigint) OFFSET :skip
                        """)
                .params(values)
                .param("size", size)
                .param("skip", skip)
                .query((row, index) -> new Entry(row.getLong(1), row.getString(2), row.getString(3),
                        row.getString(4), row.getString(5), row.getString(6), row.getString(7),
                        row.getTimestamp(8).toInstant()))
                .list();
    }

    // A null value leaves its condition open.
    private static Map<String, Object> values(Filter filter) {
        boolean system = "system".equals(filter.who());
        Map<String, Object> values = new HashMap<>();
        values.put("from", filter.from() == null ? null : Timestamp.from(filter.from()));
        values.put("before", filter.before() == null ? null : Timestamp.from(filter.before()));
        values.put("system", system);
        values.put("who", system || filter.who() == null ? null : UUID.fromString(filter.who()));
        values.put("kind", filter.kind());
        return values;
    }
}
