package com.aquasense.domain;

import com.aquasense.domain.enums.AlertCategory;
import com.aquasense.domain.enums.AlertKind;
import com.aquasense.domain.enums.AlertStatus;
import com.aquasense.domain.enums.BoundaryType;
import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.MlModelType;
import com.aquasense.domain.enums.ReportCategory;
import com.aquasense.domain.enums.ReportSource;
import com.aquasense.domain.enums.ReportStatus;
import com.aquasense.domain.enums.Role;
import com.aquasense.domain.enums.Severity;
import com.aquasense.domain.enums.WaterPointStatus;
import com.aquasense.domain.enums.WaterPointType;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Offline guard: Java enum values must equal the CHECK (... IN (...)) lists in the SQL, in both directions. */
class EnumSchemaConsistencyTest {

    private static final Map<String, Class<? extends Enum<?>>> CHECK_TO_ENUM = Map.ofEntries(
            entry("ck_data_sources_origin", DataOrigin.class), entry("ck_localities_origin", DataOrigin.class),
            entry("ck_geo_origin", DataOrigin.class), entry("ck_water_origin", DataOrigin.class),
            entry("ck_weather_origin", DataOrigin.class), entry("ck_wp_origin", DataOrigin.class),
            entry("ck_risk_origin", DataOrigin.class), entry("ck_ml_models_origin", DataOrigin.class),
            entry("ck_geo_type", BoundaryType.class), entry("ck_users_role", Role.class),
            entry("ck_profiles_severity", Severity.class), entry("ck_reports_severity", Severity.class),
            entry("ck_alerts_severity", Severity.class), entry("ck_risk_level", Severity.class),
            entry("ck_wp_type", WaterPointType.class), entry("ck_wp_status", WaterPointStatus.class),
            entry("ck_ml_models_type", MlModelType.class), entry("ck_pred_type", MlModelType.class),
            entry("ck_reports_category", ReportCategory.class), entry("ck_reports_status", ReportStatus.class),
            entry("ck_reports_source", ReportSource.class), entry("ck_alerts_category", AlertCategory.class),
            entry("ck_alerts_kind", AlertKind.class), entry("ck_alerts_status", AlertStatus.class));

    @Test
    void everyEnumCheckConstraintMatchesItsJavaEnum() {
        Map<String, Set<String>> checks = SqlSchemaReader.enumChecks();
        assertEquals(CHECK_TO_ENUM.keySet(), checks.keySet(),
                "a CHECK ... IN (...) constraint in the SQL has no Java enum mapping (or the reverse)");
        CHECK_TO_ENUM.forEach((constraint, enumType) -> {
            Set<String> javaValues = Arrays.stream(enumType.getEnumConstants())
                    .map(Enum::name).collect(Collectors.toSet());
            assertEquals(checks.get(constraint), javaValues, constraint + " vs " + enumType.getSimpleName());
        });
        assertTrue(checks.size() >= 24);
    }
}
