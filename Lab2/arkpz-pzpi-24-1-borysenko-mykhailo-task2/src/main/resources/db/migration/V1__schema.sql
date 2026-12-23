-- GeoPass schema, version 1. Timestamps are stored in UTC (TIMESTAMPTZ),
-- masses in grams as exact decimals (NUMERIC), identifiers are UUIDs.

-- System users and their roles.
CREATE TABLE app_user (
    id            UUID PRIMARY KEY,
    email         VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(200) NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN','CURATOR','VIEWER')),
    created_at    TIMESTAMPTZ  NOT NULL
);

-- Places where samples were collected.
CREATE TABLE origin_place (
    id        UUID PRIMARY KEY,
    name      VARCHAR(200) NOT NULL,
    latitude  DOUBLE PRECISION CHECK (latitude BETWEEN -90 AND 90),
    longitude DOUBLE PRECISION CHECK (longitude BETWEEN -180 AND 180)
);

-- Sample types with the allowed storage conditions.
CREATE TABLE sample_type (
    id              UUID PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    min_temperature NUMERIC(5,2),
    max_temperature NUMERIC(5,2),
    min_humidity    NUMERIC(5,2),
    max_humidity    NUMERIC(5,2),
    CHECK (min_temperature <= max_temperature),
    CHECK (min_humidity <= max_humidity)
);

-- Batches of material that are later divided into samples.
CREATE TABLE batch (
    id              UUID PRIMARY KEY,
    code            VARCHAR(40)   NOT NULL UNIQUE,
    origin_place_id UUID          NOT NULL REFERENCES origin_place (id),
    initial_mass_g  NUMERIC(10,2) NOT NULL CHECK (initial_mass_g > 0),
    loss_tolerance  NUMERIC(5,4)  NOT NULL CHECK (loss_tolerance BETWEEN 0 AND 1),
    collected_on    DATE          NOT NULL
);

-- Sample passports. "version" supports optimistic locking.
CREATE TABLE sample (
    id             UUID PRIMARY KEY,
    code           VARCHAR(40)  NOT NULL UNIQUE,
    name           VARCHAR(200) NOT NULL,
    batch_id       UUID         NOT NULL REFERENCES batch (id),
    sample_type_id UUID         NOT NULL REFERENCES sample_type (id),
    state          VARCHAR(20)  NOT NULL
        CHECK (state IN ('REGISTERED','MARKED','MEASURED','STORED','WRITTEN_OFF')),
    tag_code       VARCHAR(64)  UNIQUE,
    description    TEXT,
    version        BIGINT       NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ  NOT NULL
);

-- Journal of operations performed on samples.
CREATE TABLE sample_operation (
    id           UUID PRIMARY KEY,
    sample_id    UUID        NOT NULL REFERENCES sample (id),
    user_id      UUID        REFERENCES app_user (id),
    type         VARCHAR(20) NOT NULL
        CHECK (type IN ('REGISTER','MARK','MEASURE','STORE','WRITE_OFF','UPDATE')),
    note         VARCHAR(500),
    performed_at TIMESTAMPTZ NOT NULL
);

-- IoT devices; only the SHA-256 hash of the device key is stored.
CREATE TABLE device (
    id       UUID PRIMARY KEY,
    serial   VARCHAR(64)  NOT NULL UNIQUE,
    name     VARCHAR(100) NOT NULL,
    key_hash VARCHAR(64)  NOT NULL,
    active   BOOLEAN      NOT NULL DEFAULT TRUE
);

-- Measurements sent by devices. The unique pair (device_id, packet_id)
-- makes retransmission of a packet idempotent.
CREATE TABLE measurement (
    id            UUID PRIMARY KEY,
    packet_id     UUID          NOT NULL,
    device_id     UUID          NOT NULL REFERENCES device (id),
    sample_id     UUID          NOT NULL REFERENCES sample (id),
    mass_g        NUMERIC(10,2) NOT NULL CHECK (mass_g >= 0),
    temperature_c NUMERIC(5,2),
    humidity_pct  NUMERIC(5,2)  CHECK (humidity_pct BETWEEN 0 AND 100),
    measured_at   TIMESTAMPTZ   NOT NULL,
    received_at   TIMESTAMPTZ   NOT NULL,
    UNIQUE (device_id, packet_id)
);

-- Indexes for the foreign keys that are used in frequent queries.
CREATE INDEX idx_sample_batch ON sample (batch_id);
CREATE INDEX idx_batch_place ON batch (origin_place_id);
CREATE INDEX idx_operation_sample ON sample_operation (sample_id, performed_at);
CREATE INDEX idx_measurement_sample ON measurement (sample_id, measured_at DESC);
