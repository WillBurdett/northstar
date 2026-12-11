package com.northstar.northstar_api.repository;

import com.northstar.northstar_api.model.Application;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import com.northstar.northstar_api.model.ApplicationAssignment;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;


@Repository
public class ApplicationRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ApplicationRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Application> findAll(
            String status,
            Long caseworkerId,
            String search
    ) {
        StringBuilder sql = new StringBuilder("""
            SELECT
                a.id,
                a.reference,
                ap.full_name AS applicant_name,
                p.title_number,
                p.address_line,
                at.name AS application_type,
                a.status,
                a.assigned_caseworker_id,
                cw.full_name AS assigned_caseworker,
                a.submitted_at,
                a.updated_at
            FROM applications a
            JOIN applicants ap
                ON a.applicant_id = ap.id
            JOIN properties p
                ON a.property_id = p.id
            JOIN application_types at
                ON a.application_type_id = at.id
            LEFT JOIN caseworkers cw
                ON a.assigned_caseworker_id = cw.id
            WHERE 1 = 1
            """);

        MapSqlParameterSource parameters = new MapSqlParameterSource();

        if (status != null && !status.isBlank()) {
            sql.append(" AND a.status = :status");
            parameters.addValue("status", status);
        }

        if (caseworkerId != null) {
            sql.append(" AND a.assigned_caseworker_id = :caseworkerId");
            parameters.addValue("caseworkerId", caseworkerId);
        }

        if (search != null && !search.isBlank()) {
            sql.append("""
                 AND (
                    a.reference ILIKE :search
                    OR ap.full_name ILIKE :search
                    OR p.title_number ILIKE :search
                    OR p.address_line ILIKE :search
                 )
                """);
            parameters.addValue("search", "%" + search.trim() + "%");
        }

        sql.append(" ORDER BY a.submitted_at DESC");

        return jdbcTemplate.query(
                sql.toString(),
                parameters,
                (rs, rowNum) -> mapApplication(rs)
        );
    }

    public Optional<Application> findByReference(String reference) {

        String sql = """
        SELECT
            a.id,
            a.reference,
            ap.full_name AS applicant_name,
            p.title_number,
            p.address_line,
            at.name AS application_type,
            a.status,
            a.assigned_caseworker_id,
            cw.full_name AS assigned_caseworker,
            a.submitted_at,
            a.updated_at
        FROM applications a
        JOIN applicants ap
            ON a.applicant_id = ap.id
        JOIN properties p
            ON a.property_id = p.id
        JOIN application_types at
            ON a.application_type_id = at.id
        LEFT JOIN caseworkers cw
            ON a.assigned_caseworker_id = cw.id
        WHERE a.reference = :reference
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference);

        List<Application> results = jdbcTemplate.query(
                sql,
                parameters,
                (rs, rowNum) -> mapApplication(rs)
        );

        return results.stream().findFirst();
    }

    public String findStatusForUpdate(String reference) {
        String sql = """
        SELECT status
        FROM applications
        WHERE reference = :reference
        FOR UPDATE
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference);

        return jdbcTemplate.queryForObject(
                sql,
                parameters,
                String.class
        );
    }

    public int updateStatus(String reference, String newStatus) {
        String sql = """
        UPDATE applications
        SET status = :newStatus,
            updated_at = CURRENT_TIMESTAMP
        WHERE reference = :reference
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference)
                .addValue("newStatus", newStatus);

        return jdbcTemplate.update(sql, parameters);
    }

    public int updateAssignment(
            String reference,
            Long caseworkerId,
            String newStatus
    ) {
        String sql = """
        UPDATE applications
        SET assigned_caseworker_id = :caseworkerId,
            status = :newStatus,
            updated_at = CURRENT_TIMESTAMP
        WHERE reference = :reference
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference)
                .addValue("caseworkerId", caseworkerId)
                .addValue("newStatus", newStatus);

        return jdbcTemplate.update(sql, parameters);
    }

    public ApplicationAssignment findAssignmentForUpdate(String reference) {
        String sql = """
        SELECT id, status, assigned_caseworker_id
        FROM applications
        WHERE reference = :reference
        FOR UPDATE
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("reference", reference);

        return jdbcTemplate.queryForObject(
                sql,
                parameters,
                (rs, rowNum) -> new ApplicationAssignment(
                        rs.getLong("id"),
                        rs.getString("status"),
                        rs.getObject("assigned_caseworker_id", Long.class)
                )
        );
    }

    public boolean isActiveCaseworker(Long caseworkerId) {
        String sql = """
        SELECT EXISTS (
            SELECT 1
            FROM caseworkers
            WHERE id = :caseworkerId
              AND active = TRUE
        )
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("caseworkerId", caseworkerId);

        return Boolean.TRUE.equals(
                jdbcTemplate.queryForObject(sql, parameters, Boolean.class)
        );
    }


    public List<Application> findByCaseworkerId(Long caseworkerId) {
        String sql = """
        SELECT
            a.id,
            a.reference,
            ap.full_name AS applicant_name,
            p.title_number,
            p.address_line,
            at.name AS application_type,
            a.status,
            a.assigned_caseworker_id,
            c.full_name AS assigned_caseworker,
            a.submitted_at,
            a.updated_at
        FROM applications a
        JOIN applicants ap ON a.applicant_id = ap.id
        JOIN properties p ON a.property_id = p.id
        JOIN application_types at ON a.application_type_id = at.id
        JOIN caseworkers c ON a.assigned_caseworker_id = c.id
        WHERE a.assigned_caseworker_id = :caseworkerId
        ORDER BY a.submitted_at DESC
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("caseworkerId", caseworkerId);

        return jdbcTemplate.query(
                sql,
                parameters,
                (rs, rowNum) -> new Application(
                        rs.getLong("id"),
                        rs.getString("reference"),
                        rs.getString("applicant_name"),
                        rs.getString("title_number"),
                        rs.getString("address_line"),
                        rs.getString("application_type"),
                        rs.getString("status"),
                        rs.getObject("assigned_caseworker_id", Long.class),
                        rs.getString("assigned_caseworker"),
                        rs.getObject("submitted_at", OffsetDateTime.class),
                        rs.getObject("updated_at", OffsetDateTime.class)
                )
        );
    }


    public List<Application> findByApplicantId(Long applicantId) {
        String sql = """
        SELECT
            a.id,
            a.reference,
            ap.full_name AS applicant_name,
            p.title_number,
            p.address_line,
            at.name AS application_type,
            a.status,
            a.assigned_caseworker_id,
            c.full_name AS assigned_caseworker,
            a.submitted_at,
            a.updated_at
        FROM applications a
        JOIN applicants ap ON a.applicant_id = ap.id
        JOIN properties p ON a.property_id = p.id
        JOIN application_types at ON a.application_type_id = at.id
        LEFT JOIN caseworkers c ON a.assigned_caseworker_id = c.id
        WHERE a.applicant_id = :applicantId
        ORDER BY a.submitted_at DESC
        """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("applicantId", applicantId);

        return jdbcTemplate.query(
                sql,
                parameters,
                (rs, rowNum) -> new Application(
                        rs.getLong("id"),
                        rs.getString("reference"),
                        rs.getString("applicant_name"),
                        rs.getString("title_number"),
                        rs.getString("address_line"),
                        rs.getString("application_type"),
                        rs.getString("status"),
                        rs.getObject("assigned_caseworker_id", Long.class),
                        rs.getString("assigned_caseworker"),
                        rs.getObject("submitted_at", OffsetDateTime.class),
                        rs.getObject("updated_at", OffsetDateTime.class)
                )
        );
    }

    public Long createApplication(
            String reference,
            Long applicantId,
            Long propertyId,
            Long applicationTypeId
    ) {
        String sql = """
        INSERT INTO applications (
            reference,
            applicant_id,
            property_id,
            application_type_id,
            status
        )
        VALUES (?, ?, ?, ?, 'SUBMITTED')
        RETURNING id
        """;

        return jdbcTemplate.getJdbcTemplate().queryForObject(
                sql,
                Long.class,
                reference,
                applicantId,
                propertyId,
                applicationTypeId
        );
    }

    public int findNextReferenceNumber() {
        String sql = """
        SELECT nextval('application_reference_seq')
        """;

        Integer result = jdbcTemplate.getJdbcTemplate().queryForObject(
                sql,
                Integer.class
        );

        return result;
    }

    public boolean applicantExists(Long applicantId) {
        String sql = """
        SELECT EXISTS (
            SELECT 1 FROM applicants WHERE id = ?
        )
        """;

        return Boolean.TRUE.equals(
                jdbcTemplate.getJdbcTemplate().queryForObject(
                        sql, Boolean.class, applicantId
                )
        );
    }

    public boolean propertyExists(Long propertyId) {
        String sql = """
        SELECT EXISTS (
            SELECT 1 FROM properties WHERE id = ?
        )
        """;

        return Boolean.TRUE.equals(
                jdbcTemplate.getJdbcTemplate().queryForObject(
                        sql, Boolean.class, propertyId
                )
        );
    }

    public boolean applicationTypeExists(Long applicationTypeId) {
        String sql = """
        SELECT EXISTS (
            SELECT 1 FROM application_types WHERE id = ?
        )
        """;

        return Boolean.TRUE.equals(
                jdbcTemplate.getJdbcTemplate().queryForObject(
                        sql, Boolean.class, applicationTypeId
                )
        );
    }

    private Application mapApplication(ResultSet rs) throws SQLException {
        return new Application(
                rs.getLong("id"),
                rs.getString("reference"),
                rs.getString("applicant_name"),
                rs.getString("title_number"),
                rs.getString("address_line"),
                rs.getString("application_type"),
                rs.getString("status"),
                rs.getObject("assigned_caseworker_id", Long.class),
                rs.getString("assigned_caseworker"),
                rs.getObject("submitted_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }
}
