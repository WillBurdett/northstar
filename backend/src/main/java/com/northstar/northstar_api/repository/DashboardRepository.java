package com.northstar.northstar_api.repository;

import com.northstar.northstar_api.model.CaseworkerWorkload;
import com.northstar.northstar_api.model.StatusCount;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DashboardRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public DashboardRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long countTotalApplications() {
        String sql = """
            SELECT COUNT(*)
            FROM applications
            """;

        Long result = jdbcTemplate.getJdbcTemplate().queryForObject(
                sql,
                Long.class
        );

        return result == null ? 0 : result;
    }

    public long countUnassignedApplications() {
        String sql = """
            SELECT COUNT(*)
            FROM applications
            WHERE assigned_caseworker_id IS NULL
            """;

        Long result = jdbcTemplate.getJdbcTemplate().queryForObject(
                sql,
                Long.class
        );

        return result == null ? 0 : result;
    }

    public List<StatusCount> countApplicationsByStatus() {
        String sql = """
            SELECT status, COUNT(*) AS application_count
            FROM applications
            GROUP BY status
            ORDER BY status
            """;

        return jdbcTemplate.getJdbcTemplate().query(
                sql,
                (rs, rowNum) -> new StatusCount(
                        rs.getString("status"),
                        rs.getLong("application_count")
                )
        );
    }

    public List<CaseworkerWorkload> countApplicationsByCaseworker() {
        String sql = """
            SELECT
                c.id AS caseworker_id,
                c.full_name AS caseworker_name,
                COUNT(a.id) AS application_count
            FROM caseworkers c
            LEFT JOIN applications a
                ON c.id = a.assigned_caseworker_id
            GROUP BY c.id, c.full_name
            ORDER BY c.full_name
            """;

        return jdbcTemplate.getJdbcTemplate().query(
                sql,
                (rs, rowNum) -> new CaseworkerWorkload(
                        rs.getLong("caseworker_id"),
                        rs.getString("caseworker_name"),
                        rs.getLong("application_count")
                )
        );
    }
}