CREATE TABLE webhook_deliveries (
    delivery_id UUID PRIMARY KEY,
    received_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
