CREATE TABLE phone_reports (
    id BIGSERIAL PRIMARY KEY,
    phone_id BIGINT NOT NULL REFERENCES phones (id),
    direction VARCHAR(20) NOT NULL,
    tag VARCHAR(40) NOT NULL,
    memo VARCHAR(500),
    called_at TIMESTAMPTZ,
    reporter_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_phone_reports_phone_called_at ON phone_reports (phone_id, called_at DESC);
CREATE INDEX idx_phone_reports_reporter_created ON phone_reports (reporter_hash, created_at DESC);
CREATE INDEX idx_phone_reports_phone_created ON phone_reports (phone_id, created_at DESC);
