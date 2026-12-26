package com.aquasense.domain.enums;

/** Must match the CHECK constraint in db/migration/V1__core_schema.sql (verified by EnumSchemaConsistencyTest). */
public enum DataOrigin {
    VERIFIED_REAL,
    EXTERNAL_LIVE,
    HISTORICAL,
    SYNTHETIC_DEMO,
    ML_PREDICTION,
    CITIZEN_SUBMITTED
}
