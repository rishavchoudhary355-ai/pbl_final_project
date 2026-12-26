package com.aquasense.domain.enums;

/** Must match the CHECK constraint in db/migration/V1__core_schema.sql (verified by EnumSchemaConsistencyTest). */
public enum ReportStatus {
    SUBMITTED,
    UNDER_REVIEW,
    VERIFIED,
    IN_PROGRESS,
    RESOLVED,
    REJECTED
}
