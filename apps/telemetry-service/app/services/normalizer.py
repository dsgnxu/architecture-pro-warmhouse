"""Measurement normalizer — validates and maps raw API payloads to domain models."""

import logging
from datetime import datetime, timezone
from uuid import UUID

from app.models import (
    CurrentTemperature,
    TemperatureSource,
    TemperatureStatus,
    TemperatureUnit,
)

logger = logging.getLogger(__name__)

# Sentinel UUID for location IDs that are not valid UUIDs (legacy compat).
_FALLBACK_UUID = UUID("00000000-0000-0000-0000-000000000000")


class MeasurementNormalizer:
    """Normalizes raw temperature API responses into domain CurrentTemperature objects."""

    def normalize(
        self,
        payload: dict,
        location_id: str,
        sensor_id: str | None = None,
    ) -> CurrentTemperature:
        value = float(payload.get("value", 0.0))

        raw_unit = str(payload.get("unit", "C")).strip().lower()
        unit = TemperatureUnit.celsius if raw_unit in ("c", "celsius") else TemperatureUnit.fahrenheit

        status = self._translate_status(payload.get("status"))

        measured_at = self._parse_timestamp(payload.get("timestamp"))

        description = str(payload.get("description") or "").strip() or None

        device_id: UUID | None = None
        raw_sid = payload.get("sensor_id") or sensor_id
        if raw_sid:
            try:
                device_id = UUID(raw_sid)
            except ValueError:
                pass

        loc_id = self._safe_uuid(payload.get("location", location_id), "location")

        return CurrentTemperature(
            locationId=loc_id,
            deviceId=device_id,
            value=value,
            unit=unit,
            status=status,
            source=TemperatureSource.external_api,
            measuredAt=measured_at,
            description=description,
        )

    @staticmethod
    def _translate_status(raw_status: str | None) -> TemperatureStatus:
        if raw_status is None:
            return TemperatureStatus.unavailable
        s = raw_status.strip().lower()
        mapping = {
            "active": TemperatureStatus.normal,
            "normal": TemperatureStatus.normal,
            "warning": TemperatureStatus.warning,
            "critical": TemperatureStatus.critical,
            "unavailable": TemperatureStatus.unavailable,
            "inactive": TemperatureStatus.unavailable,
            "offline": TemperatureStatus.unavailable,
        }
        return mapping.get(s, TemperatureStatus.normal)

    @staticmethod
    def _safe_uuid(raw: str, label: str) -> UUID:
        try:
            return UUID(raw)
        except (ValueError, AttributeError):
            logger.warning("Cannot parse %s as UUID: '%s' — using fallback", label, raw)
            return _FALLBACK_UUID

    @staticmethod
    def _parse_timestamp(raw: object) -> datetime:
        if isinstance(raw, str):
            try:
                return datetime.fromisoformat(raw.replace("Z", "+00:00"))
            except ValueError:
                pass
        return datetime.now(timezone.utc)
