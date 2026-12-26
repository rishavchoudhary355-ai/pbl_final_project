package com.aquasense.health;

import com.aquasense.ml.MlClient;
import com.aquasense.ml.dto.MlHealthResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * GET /api/health - checks the real database and the real ML service. Nothing here is hardcoded "UP".
 * Overall status: UP (both fine), DEGRADED (database fine, ML service down), DOWN (database down, HTTP 503).
 */
@RestController
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final JdbcTemplate jdbc;
    private final MlClient mlClient;

    public HealthController(JdbcTemplate jdbc, MlClient mlClient) {
        this.jdbc = jdbc;
        this.mlClient = mlClient;
    }

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "aquasense-city");
        body.put("timestamp", Instant.now().toString());

        boolean dbUp = checkDatabase(body);
        boolean mlUp = checkMlService(body);

        String overall = !dbUp ? "DOWN" : (mlUp ? "UP" : "DEGRADED");
        body.put("status", overall);
        return ResponseEntity.status(dbUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    private boolean checkDatabase(Map<String, Object> body) {
        Map<String, Object> db = new LinkedHashMap<>();
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            Integer migrations = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1", Integer.class);
            db.put("status", "UP");
            db.put("flywayMigrationsApplied", migrations);
            body.put("database", db);
            return true;
        } catch (Exception e) {
            log.error("Database health check failed: {}", e.toString());
            db.put("status", "DOWN");
            body.put("database", db);
            return false;
        }
    }

    private boolean checkMlService(Map<String, Object> body) {
        Map<String, Object> ml = new LinkedHashMap<>();
        try {
            MlHealthResponse h = mlClient.health();
            ml.put("status", "UP");
            ml.put("version", h.version());
            ml.put("demandModelAvailable", h.demandModel() != null && h.demandModel().available());
            ml.put("floodModelAvailable", h.floodModel() != null && h.floodModel().available());
            body.put("mlService", ml);
            return true;
        } catch (RuntimeException e) {
            // unreachable, error response, or unreadable body: all mean "ML service not usable"
            ml.put("status", "DOWN");
            body.put("mlService", ml);
            return false;
        }
    }
}
