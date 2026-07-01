CREATE TABLE branch_grain_stock (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    branch_id UUID NOT NULL REFERENCES branch (id),
    grain_type_id UUID NOT NULL REFERENCES grain_type (id),
    available_quantity_tons NUMERIC(14,3) NOT NULL DEFAULT 0,
    reference_capacity_tons NUMERIC(14,3) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uq_stock_branch_grain_type ON branch_grain_stock (branch_id, grain_type_id);
