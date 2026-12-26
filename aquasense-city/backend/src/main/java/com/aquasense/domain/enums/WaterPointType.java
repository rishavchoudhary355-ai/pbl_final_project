package com.aquasense.domain.enums;

/** Must match the CHECK constraint in db/migration/V1__core_schema.sql (verified by EnumSchemaConsistencyTest). */
public enum WaterPointType {
    DRINKING_KIOSK,
    PUBLIC_TAP,
    WATER_ATM,
    TANKER_POINT,
    PUBLIC_FACILITY
}
