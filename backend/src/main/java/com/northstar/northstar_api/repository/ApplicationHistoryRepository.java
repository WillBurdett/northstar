package com.northstar.northstar_api.repository;

import com.northstar.northstar_api.model.ApplicationHistory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class ApplicationHistoryRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ApplicationHistoryRepository(
            NamedParameterJdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ApplicationHistory> findByApplicationReference(
            String reference
    ) {
        String sql = """
            SELECT
                h.id,
                h.event_type,
                h.previous_status,
                h.new_status,
                previous_cw.full_name AS previous_caseworker,
                new_cw.full_name AS new_caseworker,
                h.changed_by,
                h.changed_at,
                h.notes
            FROM application_history h
            JOIN applications a
                ON h.application_id = a.id
            LEFT JOIN caseworkers previous_cw
                ON h.previous_caseworker_id = previous_cw.id
            LEFT JOIN caseworkers new_cw
                ON h.new_caseworker_id = new_cw.id
            WHERE a.reference = :reference
            ORDER BY h.changed_at DESC, h.id DESC
            """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference);

        return jdbcTemplate.query(
                sql,
                parameters,
                (rs, rowNum) -> mapHistory(rs)
        );
    }


    public void insertStatusChange(
            String reference,
            String previousStatus,
            String newStatus,
            String changedBy,
            String notes
    ) {
        String sql = """
        INSERT INTO application_history (
            application_id,
            event_type,
            previous_status,
            new_status,
            changed_by,
            notes
        )
        SELECT
            id,
            'STATUS_CHANGED',
            :previousStatus,
            :newStatus,
            :changedBy,
            :notes
        FROM applications
        WHERE reference = :reference
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference)
                .addValue("previousStatus", previousStatus)
                .addValue("newStatus", newStatus)
                .addValue("changedBy", changedBy)
                .addValue("notes", notes);

        jdbcTemplate.update(sql, parameters);
    }

    public void insertAssignmentChange(
            String reference,
            String eventType,
            String previousStatus,
            String newStatus,
            Long previousCaseworkerId,
            Long newCaseworkerId,
            String changedBy,
            String notes
    ) {
        String sql = """
        INSERT INTO application_history (
            application_id,
            event_type,
            previous_status,
            new_status,
            previous_caseworker_id,
            new_caseworker_id,
            changed_by,
            notes
        )
        SELECT
            id,
            :eventType,
            :previousStatus,
            :newStatus,
            :previousCaseworkerId,
            :newCaseworkerId,
            :changedBy,
            :notes
        FROM applications
        WHERE reference = :reference
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference)
                .addValue("eventType", eventType)
                .addValue("previousStatus", previousStatus)
                .addValue("newStatus", newStatus)
                .addValue("previousCaseworkerId", previousCaseworkerId)
                .addValue("newCaseworkerId", newCaseworkerId)
                .addValue("changedBy", changedBy)
                .addValue("notes", notes);

        jdbcTemplate.update(sql, parameters);
    }

    public void insertCreatedEvent(
            Long applicationId,
            String changedBy,
            String notes
    ) {
        String sql = """
        INSERT INTO application_history (
            application_id,
            event_type,
            previous_status,
            new_status,
            previous_caseworker_id,
            new_caseworker_id,
            changed_by,
            notes
        )
        VALUES (?, 'CREATED', NULL, 'SUBMITTED', NULL, NULL, ?, ?)
        """;

        jdbcTemplate.getJdbcTemplate().update(
                sql,
                applicationId,
                changedBy,
                notes
        );
    }

    private ApplicationHistory mapHistory(ResultSet rs)
            throws SQLException {

        return new ApplicationHistory(
                rs.getLong("id"),
                rs.getString("event_type"),
                rs.getString("previous_status"),
                rs.getString("new_status"),
                rs.getString("previous_caseworker"),
                rs.getString("new_caseworker"),
                rs.getString("changed_by"),
                rs.getObject("changed_at", OffsetDateTime.class),
                rs.getString("notes")
        );
    }
}
