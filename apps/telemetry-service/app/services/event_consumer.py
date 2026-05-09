"""Event consumer stub — receives device lifecycle events from the Event Bus.

Current implementation exposes an HTTP endpoint for manual testing.
For production, replace with Kafka / RabbitMQ consumer.
"""

from __future__ import annotations

import logging

from app.models import DeviceEvent

logger = logging.getLogger(__name__)

# Local projection of known devices (device_id → location_id mapping).
# Populated by consuming DeviceRegistered / DeviceUpdated events.
_device_projection: dict[str, str] = {}


def handle_device_event(event: DeviceEvent) -> None:
    """Process a device lifecycle event and update the local projection."""
    logger.info("[EVENT CONSUMED] %s  deviceId=%s", event.type, event.device_id)

    did = str(event.device_id)

    if event.type == "DeviceRegistered":
        _device_projection[did] = did  # location comes from event payload in real impl
        logger.info("  → added to device projection: %s", did)

    elif event.type == "DeviceUpdated":
        logger.info("  → updated device projection: %s", did)

    elif event.type == "DeviceRemoved":
        _device_projection.pop(did, None)
        logger.info("  → removed from device projection: %s", did)

    else:
        logger.warning("  → unknown event type ignored: %s", event.type)


def get_device_projection() -> dict[str, str]:
    return dict(_device_projection)
