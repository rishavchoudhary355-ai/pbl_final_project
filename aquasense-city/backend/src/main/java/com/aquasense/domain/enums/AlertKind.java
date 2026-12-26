package com.aquasense.domain.enums;

/** Must match the CHECK constraint in db/migration/V1__core_schema.sql (verified by EnumSchemaConsistencyTest). */
public enum AlertKind {
    OFFICIAL,
    SYSTEM_GENERATED,
    CITIZEN_REPORT,
    DEMO
}
