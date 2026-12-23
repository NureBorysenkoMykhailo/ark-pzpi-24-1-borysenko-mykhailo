-- Phase 1 business records. All instants are UTC; masses and percentages are exact decimals.
CREATE TABLE moisture_record (
    id UUID PRIMARY KEY,
    sample_id UUID NOT NULL REFERENCES sample(id),
    wet_mass_g NUMERIC(10,2) NOT NULL CHECK (wet_mass_g > 0),
    dry_mass_g NUMERIC(10,2) NOT NULL CHECK (dry_mass_g >= 0 AND dry_mass_g <= wet_mass_g),
    moisture_pct NUMERIC(7,4) NOT NULL CHECK (moisture_pct BETWEEN 0 AND 100),
    recorded_by UUID NOT NULL REFERENCES app_user(id),
    recorded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_moisture_sample_recorded ON moisture_record(sample_id, recorded_at DESC);

CREATE TABLE batch_balance_review (
    id UUID PRIMARY KEY,
    batch_id UUID NOT NULL REFERENCES batch(id),
    explanation VARCHAR(2000) NOT NULL,
    recorded_by UUID NOT NULL REFERENCES app_user(id),
    recorded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_balance_review_batch_recorded ON batch_balance_review(batch_id, recorded_at DESC);

CREATE TABLE storage_violation (
    id UUID PRIMARY KEY,
    sample_id UUID NOT NULL REFERENCES sample(id),
    dimension VARCHAR(20) NOT NULL CHECK (dimension IN ('TEMPERATURE', 'HUMIDITY')),
    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ,
    duration_seconds BIGINT NOT NULL CHECK (duration_seconds > 0),
    minimum_value NUMERIC(7,2),
    maximum_value NUMERIC(7,2),
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE(sample_id, dimension, started_at),
    CHECK (ended_at IS NULL OR ended_at >= started_at)
);
CREATE INDEX idx_storage_violation_sample_start ON storage_violation(sample_id, started_at DESC);

