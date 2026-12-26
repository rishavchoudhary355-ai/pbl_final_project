-- =====================================================================
-- V2 - authentication hardening (Phase 4). V1 is untouched.
--  * failed_login_count / locked_until : temporary lock after repeated wrong passwords
--  * password_changed_at               : lets the server end old sessions after a password change
--  * indexes for the admin user list and the "my alerts" query
-- One ADD COLUMN per statement keeps the file easy to read and to check in tests.
-- =====================================================================

ALTER TABLE users ADD COLUMN failed_login_count INT NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN locked_until DATETIME(3) NULL;
ALTER TABLE users ADD COLUMN password_changed_at DATETIME(3) NULL;
ALTER TABLE users ADD CONSTRAINT ck_users_failed_logins CHECK (failed_login_count >= 0);

CREATE INDEX ix_users_role ON users (role, enabled);
CREATE INDEX ix_alerts_locality_severity ON alerts (locality_id, status, severity);
