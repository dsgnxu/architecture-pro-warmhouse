-- Device Management Service — To-Be schema
-- Run against a dedicated device_db database.

CREATE TABLE IF NOT EXISTS device_types (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(20) NOT NULL CHECK (category IN ('sensor', 'actuator', 'controller')),
    default_unit VARCHAR(20),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS devices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    type_id UUID NOT NULL REFERENCES device_types(id),
    location_id UUID NOT NULL,
    legacy_sensor_id INTEGER UNIQUE,
    serial_number VARCHAR(100) UNIQUE,
    name VARCHAR(200) NOT NULL,
    placement VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'online'
        CHECK (status IN ('online', 'offline', 'maintenance', 'removed')),
    firmware_version VARCHAR(50),
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_devices_type_id ON devices(type_id);
CREATE INDEX IF NOT EXISTS idx_devices_location_id ON devices(location_id);
CREATE INDEX IF NOT EXISTS idx_devices_status ON devices(status);

-- Seed reference device types
INSERT INTO device_types (code, name, category, default_unit) VALUES
    ('temperature_sensor', 'Температурный датчик', 'sensor', 'celsius'),
    ('humidity_sensor', 'Датчик влажности', 'sensor', 'percent'),
    ('pressure_sensor', 'Датчик давления', 'sensor', 'bar'),
    ('thermostat', 'Термостат', 'controller', 'celsius'),
    ('boiler_controller', 'Контроллер котла', 'controller', NULL),
    ('valve_actuator', 'Привод клапана', 'actuator', NULL),
    ('hub', 'Центральный хаб', 'controller', NULL)
ON CONFLICT (code) DO NOTHING;

-- Seed demo devices (mirroring the old Java stubs but with proper UUIDs)
INSERT INTO devices (id, type_id, location_id, legacy_sensor_id, serial_number, name, placement, status, firmware_version)
SELECT
    'a1b2c3d4-0001-4000-8000-000000000001',
    dt.id,
    '10000000-0000-4000-8000-000000000001',
    1,
    'CTRL-001',
    'Boiler Controller',
    'Котельная',
    'online',
    '2.1.0'
FROM device_types dt WHERE dt.code = 'boiler_controller'
ON CONFLICT DO NOTHING;

INSERT INTO devices (id, type_id, location_id, legacy_sensor_id, serial_number, name, placement, status, firmware_version)
SELECT
    'a1b2c3d4-0001-4000-8000-000000000002',
    dt.id,
    '10000000-0000-4000-8000-000000000002',
    2,
    'TH-2026-002',
    'Living Room Thermostat',
    'Гостиная',
    'online',
    '1.4.2'
FROM device_types dt WHERE dt.code = 'thermostat'
ON CONFLICT DO NOTHING;

INSERT INTO devices (id, type_id, location_id, legacy_sensor_id, serial_number, name, placement, status, firmware_version)
SELECT
    'a1b2c3d4-0001-4000-8000-000000000003',
    dt.id,
    '10000000-0000-4000-8000-000000000003',
    3,
    'HUB-003',
    'Bedroom Sensor Hub',
    'Спальня',
    'maintenance',
    '3.0.1'
FROM device_types dt WHERE dt.code = 'hub'
ON CONFLICT DO NOTHING;
