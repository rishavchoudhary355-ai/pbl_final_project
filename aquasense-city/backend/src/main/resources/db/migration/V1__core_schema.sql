-- =====================================================================
-- AquaSense City - V1 core schema (MySQL 8.0+, InnoDB, utf8mb4)
--
-- Design rules
--  1. Every table that stores measurements or facts has `data_origin`, so the app can always say
--     whether a row is VERIFIED_REAL, EXTERNAL_LIVE, HISTORICAL, SYNTHETIC_DEMO,
--     ML_PREDICTION or CITIZEN_SUBMITTED. There is deliberately NO default value:
--     whoever inserts data must say what it is.
--  2. `source_id` points to data_sources (where the data came from, and when it was obtained).
--  3. Enum-like columns are VARCHAR + CHECK constraints (MySQL 8.0.16+ enforces CHECK).
--  4. Times are stored in UTC.
--  5. Sessions/login-lockout extras are added in the Phase 4 migration.
-- =====================================================================

-- ---------- reference data ----------

CREATE TABLE cities (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  code             VARCHAR(40)   NOT NULL,
  name             VARCHAR(100)  NOT NULL,
  state            VARCHAR(100)  NOT NULL,
  country          VARCHAR(100)  NOT NULL DEFAULT 'India',
  center_latitude  DECIMAL(9,6)  NOT NULL,
  center_longitude DECIMAL(9,6)  NOT NULL,
  default_zoom     TINYINT UNSIGNED NOT NULL DEFAULT 11,
  created_at       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_cities_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE data_sources (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  code          VARCHAR(60)   NOT NULL,
  name          VARCHAR(200)  NOT NULL,
  description   VARCHAR(1000) NULL,
  source_url    VARCHAR(500)  NULL,
  license_note  VARCHAR(255)  NULL,
  data_origin   VARCHAR(30)   NOT NULL,
  retrieved_at  DATETIME(3)   NULL COMMENT 'when the data was obtained from the source',
  is_active     BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at    DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_data_sources_code (code),
  CONSTRAINT ck_data_sources_origin CHECK (data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE localities (
  id                  BIGINT        NOT NULL AUTO_INCREMENT,
  city_id             BIGINT        NOT NULL,
  code                VARCHAR(40)   NOT NULL,
  name                VARCHAR(120)  NOT NULL,
  latitude            DECIMAL(9,6)  NOT NULL COMMENT 'representative centre point, not an official boundary',
  longitude           DECIMAL(9,6)  NOT NULL,
  population_estimate INT           NULL,
  data_origin         VARCHAR(30)   NOT NULL,
  source_id           BIGINT        NULL,
  created_at          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_localities_city_code (city_id, code),
  KEY ix_localities_name (name),
  CONSTRAINT fk_localities_city   FOREIGN KEY (city_id)   REFERENCES cities (id),
  CONSTRAINT fk_localities_source FOREIGN KEY (source_id) REFERENCES data_sources (id),
  CONSTRAINT ck_localities_origin CHECK (data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE geo_boundaries (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  city_id       BIGINT        NOT NULL,
  locality_id   BIGINT        NULL,
  boundary_type VARCHAR(20)   NOT NULL,
  name          VARCHAR(150)  NOT NULL,
  geojson       LONGTEXT      NOT NULL COMMENT 'GeoJSON geometry; only load verified datasets',
  is_official   BOOLEAN       NOT NULL DEFAULT FALSE,
  data_origin   VARCHAR(30)   NOT NULL,
  source_id     BIGINT        NULL,
  created_at    DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY ix_geo_boundaries_type (city_id, boundary_type),
  CONSTRAINT fk_geo_city     FOREIGN KEY (city_id)     REFERENCES cities (id),
  CONSTRAINT fk_geo_locality FOREIGN KEY (locality_id) REFERENCES localities (id),
  CONSTRAINT fk_geo_source   FOREIGN KEY (source_id)   REFERENCES data_sources (id),
  CONSTRAINT ck_geo_type   CHECK (boundary_type IN ('LOCALITY','WARD','ZONE')),
  CONSTRAINT ck_geo_origin CHECK (data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------- users ----------

CREATE TABLE users (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  email              VARCHAR(190) NOT NULL,
  password_hash      VARCHAR(100) NOT NULL COMMENT 'BCrypt hash, never the password',
  role               VARCHAR(20)  NOT NULL DEFAULT 'CITIZEN',
  enabled            BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  last_login_at      DATETIME(3)  NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email),
  CONSTRAINT ck_users_role CHECK (role IN ('CITIZEN','ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_profiles (
  user_id               BIGINT       NOT NULL,
  display_name          VARCHAR(80)  NOT NULL,
  bio                   VARCHAR(240) NULL,
  avatar_path           VARCHAR(300) NULL,
  preferred_locality_id BIGINT       NULL,
  alert_email_enabled   BOOLEAN      NOT NULL DEFAULT FALSE,
  alert_min_severity    VARCHAR(20)  NOT NULL DEFAULT 'MODERATE',
  updated_at            DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_profiles_user     FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_profiles_locality FOREIGN KEY (preferred_locality_id) REFERENCES localities (id),
  CONSTRAINT ck_profiles_severity CHECK (alert_min_severity IN ('LOW','MODERATE','HIGH','SEVERE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE saved_locations (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL,
  label       VARCHAR(80)  NOT NULL,
  locality_id BIGINT       NULL,
  latitude    DECIMAL(9,6) NOT NULL,
  longitude   DECIMAL(9,6) NOT NULL,
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_saved_locations_user_label (user_id, label),
  CONSTRAINT fk_saved_user     FOREIGN KEY (user_id)     REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_saved_locality FOREIGN KEY (locality_id) REFERENCES localities (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------- water and weather measurements ----------

CREATE TABLE water_records (
  id                  BIGINT        NOT NULL AUTO_INCREMENT,
  locality_id         BIGINT        NOT NULL,
  record_date         DATE          NOT NULL,
  demand_ml           DECIMAL(10,3) NULL COMMENT 'million litres per day',
  supply_ml           DECIMAL(10,3) NULL COMMENT 'million litres per day',
  population_estimate INT           NULL,
  data_origin         VARCHAR(30)   NOT NULL,
  source_id           BIGINT        NOT NULL,
  created_at          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_water_records (locality_id, record_date, source_id),
  KEY ix_water_records_date (record_date),
  CONSTRAINT fk_water_locality FOREIGN KEY (locality_id) REFERENCES localities (id),
  CONSTRAINT fk_water_source   FOREIGN KEY (source_id)   REFERENCES data_sources (id),
  CONSTRAINT ck_water_origin CHECK (data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED')),
  CONSTRAINT ck_water_values CHECK (
    (demand_ml IS NULL OR demand_ml >= 0) AND (supply_ml IS NULL OR supply_ml >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE weather_records (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  locality_id       BIGINT       NOT NULL,
  record_date       DATE         NOT NULL,
  rainfall_mm       DECIMAL(7,2) NULL,
  max_intensity_mm_hr DECIMAL(7,2) NULL,
  temperature_c     DECIMAL(4,1) NULL,
  data_origin       VARCHAR(30)  NOT NULL,
  source_id         BIGINT       NOT NULL,
  created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_weather_records (locality_id, record_date, source_id),
  KEY ix_weather_records_date (record_date),
  CONSTRAINT fk_weather_locality FOREIGN KEY (locality_id) REFERENCES localities (id),
  CONSTRAINT fk_weather_source   FOREIGN KEY (source_id)   REFERENCES data_sources (id),
  CONSTRAINT ck_weather_origin CHECK (data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED')),
  CONSTRAINT ck_weather_values CHECK (
    (rainfall_mm IS NULL OR rainfall_mm >= 0) AND (temperature_c IS NULL OR temperature_c BETWEEN -10 AND 55))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE water_points (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  locality_id       BIGINT        NOT NULL,
  name              VARCHAR(200)  NOT NULL,
  point_type        VARCHAR(30)   NOT NULL,
  status            VARCHAR(30)   NOT NULL DEFAULT 'UNKNOWN',
  latitude          DECIMAL(9,6)  NOT NULL,
  longitude         DECIMAL(9,6)  NOT NULL,
  address           VARCHAR(300)  NULL,
  capacity_kl       DECIMAL(8,2)  NULL,
  status_updated_at DATETIME(3)   NULL,
  is_verified       BOOLEAN       NOT NULL DEFAULT FALSE,
  data_origin       VARCHAR(30)   NOT NULL,
  source_id         BIGINT        NOT NULL,
  created_at        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY ix_water_points_locality (locality_id),
  KEY ix_water_points_geo (latitude, longitude),
  KEY ix_water_points_name (name),
  CONSTRAINT fk_wp_locality FOREIGN KEY (locality_id) REFERENCES localities (id),
  CONSTRAINT fk_wp_source   FOREIGN KEY (source_id)   REFERENCES data_sources (id),
  CONSTRAINT ck_wp_type CHECK (point_type IN
    ('DRINKING_KIOSK','PUBLIC_TAP','WATER_ATM','TANKER_POINT','PUBLIC_FACILITY')),
  CONSTRAINT ck_wp_status CHECK (status IN ('AVAILABLE','LOW_AVAILABILITY','UNAVAILABLE','UNKNOWN')),
  CONSTRAINT ck_wp_origin CHECK (data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------- uploads and ML records ----------

CREATE TABLE image_uploads (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  public_id           CHAR(36)     NOT NULL,
  uploaded_by_user_id BIGINT       NULL,
  storage_path        VARCHAR(500) NOT NULL COMMENT 'relative to the upload folder; never a user-supplied path',
  original_filename   VARCHAR(255) NULL,
  content_type        VARCHAR(100) NOT NULL,
  size_bytes          BIGINT       NOT NULL,
  sha256              CHAR(64)     NOT NULL,
  created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_image_uploads_public_id (public_id),
  KEY ix_image_uploads_user (uploaded_by_user_id),
  CONSTRAINT fk_upload_user FOREIGN KEY (uploaded_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT ck_upload_size CHECK (size_bytes > 0 AND size_bytes <= 10485760)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ml_models (
  id                   BIGINT       NOT NULL AUTO_INCREMENT,
  model_type           VARCHAR(30)  NOT NULL,
  model_name           VARCHAR(80)  NOT NULL COMMENT 'e.g. RandomForestRegressor',
  version              VARCHAR(40)  NOT NULL,
  trained_at           DATETIME(3)  NOT NULL,
  training_rows        INT          NULL,
  training_data_origin VARCHAR(30)  NOT NULL COMMENT 'what kind of data it was trained on (e.g. SYNTHETIC_DEMO)',
  metrics_json         LONGTEXT     NULL COMMENT 'ONLY metrics that were really computed on a held-out test set',
  features_json        LONGTEXT     NULL,
  is_active            BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at           DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_ml_models_type_version (model_type, version),
  CONSTRAINT ck_ml_models_type CHECK (model_type IN ('WATER_DEMAND','FLOOD_IMAGE')),
  CONSTRAINT ck_ml_models_origin CHECK (training_data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ml_predictions (
  id                   BIGINT        NOT NULL AUTO_INCREMENT,
  prediction_type      VARCHAR(30)   NOT NULL,
  ml_model_id          BIGINT        NOT NULL,
  locality_id          BIGINT        NULL,
  image_upload_id      BIGINT        NULL,
  requested_by_user_id BIGINT        NULL,
  target_date          DATE          NULL,
  input_json           LONGTEXT      NULL,
  predicted_value      DECIMAL(12,4) NULL COMMENT 'for demand: million litres per day',
  predicted_label      VARCHAR(40)   NULL COMMENT 'for flood images',
  confidence           DECIMAL(5,4)  NULL,
  created_at           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY ix_ml_predictions_type_date (prediction_type, target_date),
  CONSTRAINT fk_pred_model    FOREIGN KEY (ml_model_id)          REFERENCES ml_models (id),
  CONSTRAINT fk_pred_locality FOREIGN KEY (locality_id)          REFERENCES localities (id),
  CONSTRAINT fk_pred_upload   FOREIGN KEY (image_upload_id)      REFERENCES image_uploads (id) ON DELETE SET NULL,
  CONSTRAINT fk_pred_user     FOREIGN KEY (requested_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT ck_pred_type CHECK (prediction_type IN ('WATER_DEMAND','FLOOD_IMAGE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE flood_risk_assessments (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  locality_id        BIGINT       NOT NULL,
  assessed_at        DATETIME(3)  NOT NULL,
  risk_level         VARCHAR(20)  NOT NULL,
  risk_score         DECIMAL(5,2) NOT NULL,
  method             VARCHAR(40)  NOT NULL COMMENT 'e.g. RULE_BASED_PRELIMINARY - never label rules as trained AI',
  rainfall_24h_mm    DECIMAL(7,2) NULL,
  factors_json       LONGTEXT     NOT NULL COMMENT 'explanation of what contributed to the level',
  data_origin        VARCHAR(30)  NOT NULL,
  source_id          BIGINT       NULL,
  PRIMARY KEY (id),
  KEY ix_flood_risk_locality (locality_id, assessed_at),
  CONSTRAINT fk_risk_locality FOREIGN KEY (locality_id) REFERENCES localities (id),
  CONSTRAINT fk_risk_source   FOREIGN KEY (source_id)   REFERENCES data_sources (id),
  CONSTRAINT ck_risk_level CHECK (risk_level IN ('LOW','MODERATE','HIGH','SEVERE')),
  CONSTRAINT ck_risk_origin CHECK (data_origin IN
    ('VERIFIED_REAL','EXTERNAL_LIVE','HISTORICAL','SYNTHETIC_DEMO','ML_PREDICTION','CITIZEN_SUBMITTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------- citizen reports ----------

CREATE TABLE citizen_reports (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  public_id       CHAR(36)      NOT NULL COMMENT 'UUID shown to users',
  user_id         BIGINT        NULL COMMENT 'owner; NULL only if the account was deleted',
  category        VARCHAR(30)   NOT NULL,
  description     VARCHAR(2000) NOT NULL,
  severity        VARCHAR(20)   NOT NULL DEFAULT 'MODERATE',
  status          VARCHAR(20)   NOT NULL DEFAULT 'SUBMITTED',
  locality_id     BIGINT        NULL,
  location_text   VARCHAR(255)  NULL,
  latitude        DECIMAL(9,6)  NULL,
  longitude       DECIMAL(9,6)  NULL,
  water_point_id  BIGINT        NULL,
  image_upload_id BIGINT        NULL,
  source          VARCHAR(20)   NOT NULL DEFAULT 'WEB',
  data_origin     VARCHAR(30)   NOT NULL DEFAULT 'CITIZEN_SUBMITTED',
  created_at      DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at      DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  resolved_at     DATETIME(3)   NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_reports_public_id (public_id),
  KEY ix_reports_user (user_id, created_at),
  KEY ix_reports_status (status, category),
  KEY ix_reports_geo (latitude, longitude),
  CONSTRAINT fk_reports_user     FOREIGN KEY (user_id)         REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_reports_locality FOREIGN KEY (locality_id)     REFERENCES localities (id),
  CONSTRAINT fk_reports_wp       FOREIGN KEY (water_point_id)  REFERENCES water_points (id),
  CONSTRAINT fk_reports_upload   FOREIGN KEY (image_upload_id) REFERENCES image_uploads (id) ON DELETE SET NULL,
  CONSTRAINT ck_reports_category CHECK (category IN
    ('FLOOD','WATERLOGGING','WATER_SHORTAGE','WATER_POINT_PROBLEM','DRAINAGE_PROBLEM','UNSAFE_WATER','OTHER')),
  CONSTRAINT ck_reports_severity CHECK (severity IN ('LOW','MODERATE','HIGH','SEVERE')),
  CONSTRAINT ck_reports_status CHECK (status IN
    ('SUBMITTED','UNDER_REVIEW','VERIFIED','IN_PROGRESS','RESOLVED','REJECTED')),
  CONSTRAINT ck_reports_source CHECK (source IN ('WEB','ADMIN')),
  CONSTRAINT ck_reports_coords CHECK (
    (latitude IS NULL AND longitude IS NULL) OR
    (latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE report_status_history (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  report_id          BIGINT       NOT NULL,
  old_status         VARCHAR(20)  NULL,
  new_status         VARCHAR(20)  NOT NULL,
  changed_by_user_id BIGINT       NULL,
  note               VARCHAR(500) NULL,
  changed_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY ix_report_history_report (report_id, changed_at),
  CONSTRAINT fk_rhist_report FOREIGN KEY (report_id)          REFERENCES citizen_reports (id) ON DELETE CASCADE,
  CONSTRAINT fk_rhist_user   FOREIGN KEY (changed_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------- alerts ----------

CREATE TABLE alerts (
  id                 BIGINT        NOT NULL AUTO_INCREMENT,
  public_id          CHAR(36)      NOT NULL,
  category           VARCHAR(30)   NOT NULL,
  alert_kind         VARCHAR(20)   NOT NULL COMMENT 'OFFICIAL / SYSTEM_GENERATED / CITIZEN_REPORT / DEMO - never mix these up in the UI',
  title              VARCHAR(200)  NOT NULL,
  description        VARCHAR(2000) NOT NULL,
  severity           VARCHAR(20)   NOT NULL,
  status             VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
  locality_id        BIGINT        NULL,
  area_name          VARCHAR(150)  NULL,
  latitude           DECIMAL(9,6)  NULL,
  longitude          DECIMAL(9,6)  NULL,
  source_label       VARCHAR(150)  NOT NULL COMMENT 'who/what issued it, shown to users',
  created_by_user_id BIGINT        NULL,
  related_report_id  BIGINT        NULL,
  starts_at          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  expires_at         DATETIME(3)   NULL,
  resolved_at        DATETIME(3)   NULL,
  created_at         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_alerts_public_id (public_id),
  KEY ix_alerts_status (status, severity),
  KEY ix_alerts_locality (locality_id),
  CONSTRAINT fk_alerts_locality FOREIGN KEY (locality_id)        REFERENCES localities (id),
  CONSTRAINT fk_alerts_user     FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_alerts_report   FOREIGN KEY (related_report_id)  REFERENCES citizen_reports (id) ON DELETE SET NULL,
  CONSTRAINT ck_alerts_category CHECK (category IN
    ('FLOOD_WARNING','HEAVY_RAINFALL','WATER_SHORTAGE','SUPPLY_INTERRUPTION',
     'UNSAFE_WATER_POINT','WATERLOGGING','INFRASTRUCTURE_ISSUE')),
  CONSTRAINT ck_alerts_kind CHECK (alert_kind IN ('OFFICIAL','SYSTEM_GENERATED','CITIZEN_REPORT','DEMO')),
  CONSTRAINT ck_alerts_severity CHECK (severity IN ('LOW','MODERATE','HIGH','SEVERE')),
  CONSTRAINT ck_alerts_status CHECK (status IN ('ACTIVE','ACKNOWLEDGED','RESOLVED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE alert_status_history (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  alert_id           BIGINT       NOT NULL,
  old_status         VARCHAR(20)  NULL,
  new_status         VARCHAR(20)  NOT NULL,
  changed_by_user_id BIGINT       NULL,
  note               VARCHAR(500) NULL,
  changed_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY ix_alert_history_alert (alert_id, changed_at),
  CONSTRAINT fk_ahist_alert FOREIGN KEY (alert_id)           REFERENCES alerts (id) ON DELETE CASCADE,
  CONSTRAINT fk_ahist_user  FOREIGN KEY (changed_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
