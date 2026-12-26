-- =====================================================================
-- V3 - Bengaluru SAMPLE reference data. V1 and V2 are untouched.
-- Seeded 2026-12-25 for this student project. Coordinates are approximate centre points and
-- population figures are invented sample values (SYNTHETIC_DEMO), NOT official GBA/BWSSB data.
-- city_corporation (GBA city corporation) is NULL where it was not checked.
-- =====================================================================

ALTER TABLE localities ADD COLUMN city_corporation VARCHAR(10) NULL;

INSERT IGNORE INTO cities (code, name, state, country, center_latitude, center_longitude, default_zoom)
VALUES ('bengaluru', 'Bengaluru', 'Karnataka', 'India', 12.971600, 77.594600, 11);

INSERT IGNORE INTO data_sources (code, name, description, data_origin, retrieved_at)
VALUES ('seed-blr-sample-v1', 'AquaSense Bengaluru sample locality set',
        'Invented/approximate values for development and demonstration. Not official statistics.',
        'SYNTHETIC_DEMO', '2026-12-25 00:00:00.000');

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'whitefield', 'Whitefield', 12.9698, 77.75, 210000, 'SYNTHETIC_DEMO', s.id, 'East'
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'electronic_city', 'Electronic City', 12.8452, 77.6602, 185000, 'SYNTHETIC_DEMO', s.id, NULL
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'koramangala', 'Koramangala', 12.9352, 77.6245, 140000, 'SYNTHETIC_DEMO', s.id, NULL
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'indiranagar', 'Indiranagar', 12.9784, 77.6408, 120000, 'SYNTHETIC_DEMO', s.id, NULL
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'marathahalli', 'Marathahalli', 12.9591, 77.6974, 175000, 'SYNTHETIC_DEMO', s.id, NULL
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'hebbal', 'Hebbal', 13.0358, 77.597, 110000, 'SYNTHETIC_DEMO', s.id, 'North'
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'yelahanka', 'Yelahanka', 13.1007, 77.5963, 130000, 'SYNTHETIC_DEMO', s.id, 'North'
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'jayanagar', 'Jayanagar', 12.925, 77.5938, 115000, 'SYNTHETIC_DEMO', s.id, NULL
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'rajajinagar', 'Rajajinagar', 12.991, 77.552, 125000, 'SYNTHETIC_DEMO', s.id, NULL
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'bellandur', 'Bellandur', 12.9304, 77.6784, 95000, 'SYNTHETIC_DEMO', s.id, 'East'
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'sarjapur', 'Sarjapur Road', 12.91, 77.687, 105000, 'SYNTHETIC_DEMO', s.id, NULL
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';

INSERT IGNORE INTO localities (city_id, code, name, latitude, longitude, population_estimate, data_origin, source_id, city_corporation)
SELECT c.id, 'mahadevapura', 'Mahadevapura', 12.99, 77.696, 160000, 'SYNTHETIC_DEMO', s.id, 'East'
FROM cities c, data_sources s WHERE c.code = 'bengaluru' AND s.code = 'seed-blr-sample-v1';
