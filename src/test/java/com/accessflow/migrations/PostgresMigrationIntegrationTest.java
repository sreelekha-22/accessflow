package com.accessflow.migrations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.flywaydb.core.Flyway;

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
    void existingPreFlywaySchemaIsBaselinedAndReceivesAdditiveMigration() {
        String schema = "accessflow_legacy_migration_test";
        jdbcTemplate.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        jdbcTemplate.execute("CREATE SCHEMA " + schema);

        try {
            jdbcTemplate.execute("""
                    CREATE TABLE %s.access_requests (
                        id UUID PRIMARY KEY,
                        requester_id VARCHAR(200) NOT NULL,
                        target_resource VARCHAR(120) NOT NULL,
                        requested_access_level VARCHAR(80) NOT NULL,
                        business_justification VARCHAR(1000) NOT NULL,
                        status VARCHAR(40) NOT NULL,
                        reviewed_by VARCHAR(200),
                        reviewed_at TIMESTAMP WITH TIME ZONE,
                        rejection_reason VARCHAR(500),
                        created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                        updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
                        version BIGINT NOT NULL
                    )
                    """.formatted(schema));

            Flyway.configure()
                    .dataSource("jdbc:postgresql://localhost:5432/accessflow",
                            "accessflow", "accessflow-local")
                    .schemas(schema)
                    .defaultSchema(schema)
                    .locations("classpath:db/migration")
                    .baselineOnMigrate(true)
                    .baselineVersion("1")
                    .load()
                    .migrate();

            Integer fulfillmentColumn = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM information_schema.columns
                    WHERE table_schema = ? AND table_name = 'access_requests'
                      AND column_name = 'fulfilled_by'
                    """, Integer.class, schema);
            Integer auditTable = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = ? AND table_name = 'access_request_audit'
                    """, Integer.class, schema);

            assertEquals(1, fulfillmentColumn);
            assertEquals(1, auditTable);
        } finally {
            jdbcTemplate.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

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
