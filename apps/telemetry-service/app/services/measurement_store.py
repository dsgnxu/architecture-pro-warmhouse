"""Telemetry DB repository — reads/writes telemetry_data table."""

from __future__ import annotations

from datetime import datetime, timezone
from uuid import UUID, uuid4

import asyncpg

from app.models import CurrentTemperature
from app.services.event_consumer import get_device_projection


class MeasurementStore:
    """Persists and reads temperature measurements from Telemetry DB."""

    def __init__(self, dsn: str) -> None:
        self._dsn = dsn
        self._pool: asyncpg.Pool | None = None

    async def start(self) -> None:
        self._pool = await asyncpg.create_pool(self._dsn, min_size=2, max_size=5)

    async def stop(self) -> None:
        if self._pool:
            await self._pool.close()

    async def save_measurement(self, reading: CurrentTemperature) -> None:
        assert self._pool

        device_id = reading.device_id
        device_projection = get_device_projection()
        device_info = device_projection.get(str(device_id)) if device_id else None

        # Use device projection if available, otherwise fallback
        metric_name = "temperature"
        metric_type = "temperature"

        async with self._pool.acquire() as conn:
            await conn.execute(
                """
                INSERT INTO telemetry_data
                    (id, device_id, location_id, legacy_sensor_id,
                     name, type, legacy_location,
                     value, unit, status, measured_at, created_at)
                VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12)
                """,
                uuid4(),
                device_id,
                reading.location_id,
                None,
                metric_name,
                metric_type,
                None,
                reading.value,
                reading.unit.value,
                reading.status.value,
                reading.measured_at,
                datetime.now(timezone.utc),
            )

    async def get_latest(self, location_id: UUID) -> CurrentTemperature | None:
        assert self._pool
        async with self._pool.acquire() as conn:
            row = await conn.fetchrow(
                """
                SELECT id, device_id, location_id, legacy_sensor_id,
                       name, type, legacy_location,
                       value, unit, status, measured_at, created_at
                FROM telemetry_data
                WHERE location_id = $1
                ORDER BY measured_at DESC
                LIMIT 1
                """,
                location_id,
            )
        if row is None:
            return None

        return CurrentTemperature(
            locationId=row["location_id"],
            deviceId=row["device_id"],
            value=float(row["value"]),
            unit=row["unit"],
            status=row["status"],
            source="telemetry_db",
            measuredAt=row["measured_at"],
        )
