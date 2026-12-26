package com.aquasense.domain.enums;

/** Must match the CHECK constraint in db/migration/V1__core_schema.sql (verified by EnumSchemaConsistencyTest). */
public enum AlertCategory {
    FLOOD_WARNING,
    HEAVY_RAINFALL,
    WATER_SHORTAGE,
    SUPPLY_INTERRUPTION,
    UNSAFE_WATER_POINT,
    WATERLOGGING,
    INFRASTRUCTURE_ISSUE
}
