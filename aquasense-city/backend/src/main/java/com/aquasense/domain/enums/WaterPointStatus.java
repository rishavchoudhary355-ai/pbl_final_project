package com.aquasense.domain.enums;

/** Must match the CHECK constraint in db/migration/V1__core_schema.sql (verified by EnumSchemaConsistencyTest). */
public enum WaterPointStatus {
    AVAILABLE,
    LOW_AVAILABILITY,
    UNAVAILABLE,
    UNKNOWN
}
