CREATE TABLE scale (
    id VARCHAR(50) PRIMARY KEY,
    branch_id UUID NOT NULL REFERENCES branch (id),
    description VARCHAR(255) NOT NULL,
    tare_tons NUMERIC(14,3) NOT NULL DEFAULT 0,
    api_key_hash VARCHAR(128) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_scale_branch ON scale (branch_id);
