package com.aquasense.persistence;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Needs MySQL running. Flyway builds the schema in the "aquasense_test" database, then Hibernate
 * (ddl-auto: validate) checks every entity against it. If the Spring context below starts at all,
 * the validation already passed; the tests add explicit evidence.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class SchemaValidationIT {

    private static final List<String> EXPECTED_TABLES = List.of(
            "cities", "data_sources", "localities", "geo_boundaries", "users", "user_profiles",
            "saved_locations", "water_records", "weather_records", "water_points", "image_uploads",
            "ml_models", "ml_predictions", "flood_risk_assessments", "citizen_reports",
            "report_status_history", "alerts", "alert_status_history");

    @Autowired
    EntityManager em;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void hibernateKnowsAll18Entities() {
        assertEquals(18, em.getMetamodel().getEntities().size());
    }

    @Test
    void all18TablesExistInTheTestDatabase() {
        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()", String.class)
                .stream().map(t -> t.toLowerCase(Locale.ROOT)).toList();
        assertTrue(tables.containsAll(EXPECTED_TABLES), "missing tables, found: " + tables);
    }

    @Test
    void flywayAppliedMigrationsV1AndV2Successfully() {
        Integer ok = jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version IN ('1', '2') AND success = 1", Integer.class);
        assertEquals(3, ok);
    }
}
