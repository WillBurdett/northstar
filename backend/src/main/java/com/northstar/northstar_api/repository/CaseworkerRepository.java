package com.northstar.northstar_api.repository;

import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.model.Caseworker;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class CaseworkerRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public CaseworkerRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Caseworker> findAll() {
        String sql = """
            SELECT id, full_name, email, active
            FROM caseworkers
            ORDER BY full_name
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Caseworker(
                        rs.getLong("id"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getBoolean("active")
                )
        );
    }

    public boolean existsById(Long caseworkerId) {
        String sql = """
        SELECT EXISTS (
            SELECT 1
            FROM caseworkers
            WHERE id = ?
        )
        """;

        return Boolean.TRUE.equals(
                jdbcTemplate.getJdbcTemplate().queryForObject(
                        sql,
                        Boolean.class,
                        caseworkerId
                )
        );
    }
}