CREATE TABLE phones (
    id BIGSERIAL PRIMARY KEY,
    phone_number VARCHAR(32) NOT NULL UNIQUE,
    e164 VARCHAR(20) NOT NULL UNIQUE,
    line_type VARCHAR(20) NOT NULL,
    verdict_status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    spam_score INTEGER NOT NULL DEFAULT 0,
    business_likelihood INTEGER NOT NULL DEFAULT 0,
    recommended_action VARCHAR(40) NOT NULL DEFAULT 'VERIFY_BEFORE_CALLBACK',
    spam_report_count INTEGER NOT NULL DEFAULT 0,
    business_report_count INTEGER NOT NULL DEFAULT 0,
    total_report_count INTEGER NOT NULL DEFAULT 0,
    briefing_json TEXT,
    briefing_version INTEGER NOT NULL DEFAULT 0,
    last_briefed_report_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_phones_verdict_status ON phones (verdict_status);
CREATE INDEX idx_phones_updated_at ON phones (updated_at DESC);
