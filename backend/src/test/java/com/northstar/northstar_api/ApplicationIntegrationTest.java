
package com.northstar.northstar_api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class ApplicationIntegrationTest {

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17")
                    .withDatabaseName("northstar_test")
                    .withUsername("northstar")
                    .withPassword("northstar_test_password");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("""
                TRUNCATE TABLE
                    application_history,
                    applications,
                    applicants,
                    properties,
                    application_types,
                    caseworkers
                RESTART IDENTITY CASCADE
                """);
    }

    @Test
    void getApplicationReturnsApplicationFromDatabase() throws Exception {
        createReferenceData();
        createApplication("NS-9001", "SUBMITTED");

        mockMvc.perform(get("/api/applications/NS-9001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value("NS-9001"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void createApplicationPersistsApplicationAndHistory() throws Exception {
        createReferenceData();

        Long applicantId = findId(
                "SELECT id FROM applicants WHERE email = ?",
                "test@example.com"
        );

        Long propertyId = findId(
                "SELECT id FROM properties WHERE title_number = ?",
                "TEST123456"
        );

        Long typeId = findId(
                "SELECT id FROM application_types WHERE name = ?",
                "Mortgage registration"
        );

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "applicantId": %d,
                                    "propertyId": %d,
                                    "applicationTypeId": %d,
                                    "changedBy": "Integration Tester",
                                    "notes": "Created by integration test"
                                }
                                """.formatted(applicantId, propertyId, typeId)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"));

        Integer applicationCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM applications WHERE applicant_id = ?",
                Integer.class,
                applicantId
        );

        assertEquals(1, applicationCount);

        String reference = jdbcTemplate.queryForObject(
                "SELECT reference FROM applications WHERE applicant_id = ?",
                String.class,
                applicantId
        );

        String applicationStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM applications WHERE reference = ?",
                String.class,
                reference
        );

        assertEquals("SUBMITTED", applicationStatus);

        Integer historyCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM application_history h
                JOIN applications a ON a.id = h.application_id
                WHERE a.reference = ?
                  AND h.event_type = 'CREATED'
                """,
                Integer.class,
                reference
        );

        assertEquals(1, historyCount);
    }

    @Test
    void updateStatusPersistsChangeAndAuditHistory() throws Exception {
        createReferenceData();
        createApplication("NS-9002", "SUBMITTED");

        mockMvc.perform(patch("/api/applications/NS-9002/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "newStatus": "ASSIGNED",
                                    "changedBy": "Integration Tester",
                                    "notes": "Assigned for processing"
                                }
                                """))
                .andExpect(status().isNoContent());

        String actualStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM applications WHERE reference = ?",
                String.class,
                "NS-9002"
        );

        assertEquals("ASSIGNED", actualStatus);

        Integer historyCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM application_history h
                JOIN applications a ON a.id = h.application_id
                WHERE a.reference = ?
                  AND h.event_type = 'STATUS_CHANGED'
                  AND h.previous_status = 'SUBMITTED'
                  AND h.new_status = 'ASSIGNED'
                """,
                Integer.class,
                "NS-9002"
        );

        assertEquals(1, historyCount);
    }

    @Test
    void invalidStatusTransitionDoesNotChangeDatabase() throws Exception {
        createReferenceData();
        createApplication("NS-9003", "SUBMITTED");

        mockMvc.perform(patch("/api/applications/NS-9003/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "newStatus": "COMPLETED",
                                    "changedBy": "Integration Tester",
                                    "notes": "Invalid transition attempt"
                                }
                                """))
                .andExpect(status().isBadRequest());

        String actualStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM applications WHERE reference = ?",
                String.class,
                "NS-9003"
        );

        assertEquals("SUBMITTED", actualStatus);

        Integer historyCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM application_history h
                JOIN applications a ON a.id = h.application_id
                WHERE a.reference = ?
                  AND h.event_type = 'STATUS_CHANGED'
                """,
                Integer.class,
                "NS-9003"
        );

        assertEquals(0, historyCount);
    }

    @Test
    void firstAssignmentUpdatesStatusAndCreatesHistory() throws Exception {
        createReferenceData();
        createCaseworkers();
        createApplication("NS-9004", "SUBMITTED");

        mockMvc.perform(patch("/api/applications/NS-9004/assignment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "caseworkerId": 1,
                                    "changedBy": "Integration Manager",
                                    "notes": "Initial assignment"
                                }
                                """))
                .andExpect(status().isNoContent());

        assertEquals(
                "ASSIGNED",
                jdbcTemplate.queryForObject(
                        "SELECT status FROM applications WHERE reference = ?",
                        String.class,
                        "NS-9004"
                )
        );

        assertEquals(
                1L,
                jdbcTemplate.queryForObject(
                        "SELECT assigned_caseworker_id FROM applications WHERE reference = ?",
                        Long.class,
                        "NS-9004"
                )
        );

        Integer historyCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM application_history h
                JOIN applications a ON a.id = h.application_id
                WHERE a.reference = ?
                  AND h.event_type = 'ASSIGNED'
                  AND h.new_caseworker_id = 1
                """,
                Integer.class,
                "NS-9004"
        );

        assertEquals(1, historyCount);
    }

    @Test
    void reassignmentPreservesStatusAndCreatesHistory() throws Exception {
        createReferenceData();
        createCaseworkers();
        createApplication("NS-9005", "SUBMITTED");

        // First assign to caseworker 1
        mockMvc.perform(patch("/api/applications/NS-9005/assignment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "caseworkerId": 1,
                                    "changedBy": "Integration Manager"
                                }
                                """))
                .andExpect(status().isNoContent());

        // Move the application to caseworker 2
        mockMvc.perform(patch("/api/applications/NS-9005/assignment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "caseworkerId": 2,
                                    "changedBy": "Integration Manager",
                                    "notes": "Workload balancing"
                                }
                                """))
                .andExpect(status().isNoContent());

        assertEquals(
                "ASSIGNED",
                jdbcTemplate.queryForObject(
                        "SELECT status FROM applications WHERE reference = ?",
                        String.class,
                        "NS-9005"
                )
        );

        assertEquals(
                2L,
                jdbcTemplate.queryForObject(
                        "SELECT assigned_caseworker_id FROM applications WHERE reference = ?",
                        Long.class,
                        "NS-9005"
                )
        );

        Integer reassignmentCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM application_history h
                JOIN applications a ON a.id = h.application_id
                WHERE a.reference = ?
                  AND h.event_type = 'REASSIGNED'
                  AND h.previous_caseworker_id = 1
                  AND h.new_caseworker_id = 2
                """,
                Integer.class,
                "NS-9005"
        );

        assertEquals(1, reassignmentCount);
    }

    @Test
    void assignmentToInactiveCaseworkerIsRejected() throws Exception {
        createReferenceData();
        createCaseworkers();
        createApplication("NS-9006", "SUBMITTED");

        jdbcTemplate.update(
                "UPDATE caseworkers SET active = FALSE WHERE id = 2"
        );

        mockMvc.perform(patch("/api/applications/NS-9006/assignment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "caseworkerId": 2,
                                    "changedBy": "Integration Manager"
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(
                "SUBMITTED",
                jdbcTemplate.queryForObject(
                        "SELECT status FROM applications WHERE reference = ?",
                        String.class,
                        "NS-9006"
                )
        );

        assertEquals(
                null,
                jdbcTemplate.queryForObject(
                        "SELECT assigned_caseworker_id FROM applications WHERE reference = ?",
                        Long.class,
                        "NS-9006"
                )
        );
    }

    private void createReferenceData() {
        jdbcTemplate.update("""
                INSERT INTO applicants (full_name, email)
                VALUES (?, ?)
                """, "Test Applicant", "test@example.com");

        jdbcTemplate.update("""
                INSERT INTO properties (title_number, address_line, postcode)
                VALUES (?, ?, ?)
                """, "TEST123456", "1 Test Street", "TE1 1ST");

        jdbcTemplate.update("""
                INSERT INTO application_types (name)
                VALUES (?)
                """, "Mortgage registration");
    }

    private void createCaseworkers() {
        jdbcTemplate.update("""
                INSERT INTO caseworkers (full_name, email, active)
                VALUES (?, ?, ?), (?, ?, ?)
                """,
                "Sarah Jones", "sarah@test.com", true,
                "David Wilson", "david@test.com", true
        );
    }

    private void createApplication(String reference, String status) {
        Long applicantId = findId(
                "SELECT id FROM applicants WHERE email = ?",
                "test@example.com"
        );

        Long propertyId = findId(
                "SELECT id FROM properties WHERE title_number = ?",
                "TEST123456"
        );

        Long typeId = findId(
                "SELECT id FROM application_types WHERE name = ?",
                "Mortgage registration"
        );

        jdbcTemplate.update("""
                INSERT INTO applications (
                    reference,
                    applicant_id,
                    property_id,
                    application_type_id,
                    status
                )
                VALUES (?, ?, ?, ?, ?)
                """,
                reference,
                applicantId,
                propertyId,
                typeId,
                status
        );
    }

    private Long findId(String sql, Object parameter) {
        return jdbcTemplate.queryForObject(sql, Long.class, parameter);
    }
}
