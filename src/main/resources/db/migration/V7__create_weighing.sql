CREATE TABLE weighing (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transport_transaction_id UUID NOT NULL REFERENCES transport_transaction (id),
    scale_id VARCHAR(50) NOT NULL REFERENCES scale (id),
    truck_id UUID NOT NULL REFERENCES truck (id),
    grain_type_id UUID NOT NULL REFERENCES grain_type (id),
    branch_id UUID NOT NULL REFERENCES branch (id),
    plate VARCHAR(10) NOT NULL,
    stabilized_gross_weight_tons NUMERIC(14,3) NOT NULL,
    tare_tons NUMERIC(14,3) NOT NULL,
    net_weight_tons NUMERIC(14,3) NOT NULL,
    cost_per_ton NUMERIC(14,2) NOT NULL,
    total_cost NUMERIC(14,2) NOT NULL,
    weighing_timestamp TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uq_weighing_transaction ON weighing (transport_transaction_id);
CREATE INDEX idx_weighing_branch_data ON weighing (branch_id, weighing_timestamp);
CREATE INDEX idx_weighing_truck_data ON weighing (truck_id, weighing_timestamp);
CREATE INDEX idx_weighing_grain_type_data ON weighing (grain_type_id, weighing_timestamp);
CREATE INDEX idx_weighing_data ON weighing (weighing_timestamp);
