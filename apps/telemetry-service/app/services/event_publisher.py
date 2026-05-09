"""Event publisher stub — logs events, ready to be swapped for Kafka / RabbitMQ."""

from __future__ import annotations

import json
import logging
from datetime import datetime, timezone
from uuid import UUID, uuid4

from app.models import CurrentTemperature

logger = logging.getLogger(__name__)


class TemperatureEventPublisher:
    """Publishes temperature-related domain events.

    Current implementation logs to STDOUT.
    Replace publish() with Kafka/RabbitMQ producer for production.
    """

    async def publish_temperature_measured(self, reading: CurrentTemperature) -> None:
        event = {
            "id": str(uuid4()),
            "type": "TemperatureMeasured",
            "deviceId": str(reading.device_id) if reading.device_id else None,
            "locationId": str(reading.location_id),
            "value": reading.value,
            "unit": reading.unit.value,
            "status": reading.status.value,
            "timestamp": datetime.now(timezone.utc).isoformat(),
        }
        logger.info("[EVENT] TemperatureMeasured %s", json.dumps(event, default=str))

    async def publish_sensor_unavailable(self, location_id: str, reason: str) -> None:
        event = {
            "id": str(uuid4()),
            "type": "SensorUnavailable",
            "locationId": location_id,
            "reason": reason,
            "timestamp": datetime.now(timezone.utc).isoformat(),
        }
        logger.warning("[EVENT] SensorUnavailable %s", json.dumps(event, default=str))

    async def close(self) -> None:
        pass
