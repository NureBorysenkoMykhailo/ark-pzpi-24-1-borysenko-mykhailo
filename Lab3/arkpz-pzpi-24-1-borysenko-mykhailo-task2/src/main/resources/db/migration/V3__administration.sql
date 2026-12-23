-- Administrative audit, persisted settings, and public-certificate inventory.
CREATE TABLE audit_log (
    id UUID PRIMARY KEY,
    actor_id UUID REFERENCES app_user(id) ON DELETE SET NULL,
    actor_role VARCHAR(20),
    action VARCHAR(16) NOT NULL,
    resource_path VARCHAR(512) NOT NULL,
    http_status INTEGER NOT NULL,
    request_id VARCHAR(64),
    occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_audit_log_occurred ON audit_log(occurred_at DESC);
CREATE INDEX idx_audit_log_actor ON audit_log(actor_id, occurred_at DESC);

CREATE TABLE system_setting (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(256) NOT NULL,
    updated_by UUID REFERENCES app_user(id) ON DELETE SET NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
INSERT INTO system_setting(setting_key, setting_value, updated_at)
VALUES ('default_loss_tolerance', '0.0100', CURRENT_TIMESTAMP),
       ('storage_violation_duration', 'PT1H', CURRENT_TIMESTAMP);

CREATE TABLE managed_certificate (
    id UUID PRIMARY KEY,
    certificate_type VARCHAR(16) NOT NULL CHECK (certificate_type IN ('SERVER', 'DEVICE')),
    subject VARCHAR(512) NOT NULL,
    serial_number VARCHAR(128) NOT NULL,
    fingerprint_sha256 VARCHAR(64) NOT NULL UNIQUE,
    certificate_pem TEXT NOT NULL,
    valid_from TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    registered_by UUID REFERENCES app_user(id) ON DELETE SET NULL,
    registered_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);
CREATE INDEX idx_managed_certificate_expiry ON managed_certificate(expires_at);

CREATE TABLE data_backup (
    id UUID PRIMARY KEY,
    created_by UUID REFERENCES app_user(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL,
    archive_json TEXT NOT NULL
);
CREATE INDEX idx_data_backup_created ON data_backup(created_at DESC);


