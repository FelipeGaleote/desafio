CREATE TABLE transport_transaction (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    truck_id UUID NOT NULL REFERENCES truck (id),
    grain_type_id UUID NOT NULL REFERENCES grain_type (id),
    branch_id UUID NOT NULL REFERENCES branch (id),
    status VARCHAR(30) NOT NULL,
    start_date TIMESTAMPTZ NOT NULL,
    end_date TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_transaction_truck ON transport_transaction (truck_id);
CREATE INDEX idx_transaction_status ON transport_transaction (status);
CREATE INDEX idx_transaction_branch_date ON transport_transaction (branch_id, start_date);

-- Ensures at most one open transaction (OPEN or AWAITING_WEIGHING) per truck.
CREATE UNIQUE INDEX uq_transaction_open_per_truck
    ON transport_transaction (truck_id)
    WHERE status IN ('OPEN', 'AWAITING_WEIGHING');
