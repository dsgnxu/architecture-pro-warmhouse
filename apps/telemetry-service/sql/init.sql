-- Telemetry DB — To-Be schema
-- Run against a dedicated telemetry_db database.

CREATE TABLE IF NOT EXISTS telemetry_data (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    device_id UUID,
    location_id UUID NOT NULL,
    legacy_sensor_id INTEGER,
    name VARCHAR(100) NOT NULL DEFAULT 'temperature',
    type VARCHAR(50) NOT NULL DEFAULT 'temperature',
    legacy_location VARCHAR(100),
    value DOUBLE PRECISION,
    unit VARCHAR(20) NOT NULL DEFAULT 'celsius',
    status VARCHAR(20) NOT NULL DEFAULT 'normal',
    measured_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_telemetry_location_measured
    ON telemetry_data (location_id, measured_at DESC);

CREATE INDEX IF NOT EXISTS idx_telemetry_device_measured
    ON telemetry_data (device_id, measured_at DESC);

CREATE INDEX IF NOT EXISTS idx_telemetry_measured_at
    ON telemetry_data (measured_at DESC);
