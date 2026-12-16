package com.accessflow.migrations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = {
        "spring.profiles.active=local",
        "spring.datasource.url=jdbc:postgresql://localhost:5432/accessflow",
        "spring.datasource.driver-class-name=org.postgresql.Driver",
        "spring.datasource.username=accessflow",
        "spring.datasource.password=accessflow-local",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "spring.flyway.baseline-on-migrate=false",
        "accessflow.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "accessflow.security.jwt.issuer=accessflow-postgres-test",
        "accessflow.security.jwt.expiration-seconds=900",
        "accessflow.local-users.requester-password=postgres-test-requester",
        "accessflow.local-users.approver-password=postgres-test-approver",
        "accessflow.local-users.fulfiller-password=postgres-test-fulfiller",
        "accessflow.local-users.admin-password=postgres-test-admin"
})
@EnabledIfSystemProperty(named = "accessflow.postgres-tests", matches = "true")
class PostgresMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayCreatesPostgresSchemaAndHibernateValidatesIt() {
        Integer tables = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = current_schema()
                  AND table_name IN ('access_requests', 'access_request_audit')
                """, Integer.class);

        assertEquals(2, tables);

        String latestVersion = jdbcTemplate.queryForObject("""
                SELECT version
                FROM flyway_schema_history
                WHERE success = true
                ORDER BY installed_rank DESC
                LIMIT 1
                """, String.class);

        assertTrue("2".equals(latestVersion), "Expected Flyway schema version 2");
    }
}
