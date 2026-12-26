package com.aquasense.domain.enums;

/** Must match the CHECK constraint in db/migration/V1__core_schema.sql (verified by EnumSchemaConsistencyTest). */
public enum ReportCategory {
    FLOOD,
    WATERLOGGING,
    WATER_SHORTAGE,
    WATER_POINT_PROBLEM,
    DRAINAGE_PROBLEM,
    UNSAFE_WATER,
    OTHER
}
