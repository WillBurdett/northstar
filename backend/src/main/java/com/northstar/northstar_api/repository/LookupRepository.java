package com.northstar.northstar_api.repository;

import com.northstar.northstar_api.model.Applicant;
import com.northstar.northstar_api.model.ApplicationType;
import com.northstar.northstar_api.model.Property;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class LookupRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public LookupRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Applicant> findAllApplicants() {
        String sql = """
                SELECT id, full_name, email
                FROM applicants
                ORDER BY full_name
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Applicant(
                        rs.getLong("id"),
                        rs.getString("full_name"),
                        rs.getString("email")
                )
        );
    }

    public List<Property> findAllProperties() {
        String sql = """
                SELECT id, title_number, address_line, postcode
                FROM properties
                ORDER BY title_number
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Property(
                        rs.getLong("id"),
                        rs.getString("title_number"),
                        rs.getString("address_line"),
                        rs.getString("postcode")
                )
        );
    }

    public List<ApplicationType> findAllApplicationTypes() {
        String sql = """
                SELECT id, name
                FROM application_types
                ORDER BY name
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ApplicationType(
                        rs.getLong("id"),
                        rs.getString("name")
                )
        );
    }
}