"""Pydantic models matching the To-Be OpenAPI spec."""

from __future__ import annotations

from datetime import datetime, timezone
from enum import Enum
from uuid import UUID

from pydantic import BaseModel, Field, field_validator


class TemperatureSource(str, Enum):
    cache = "cache"
    telemetry_db = "telemetry_db"
    external_api = "external_api"


class TemperatureStatus(str, Enum):
    normal = "normal"
    warning = "warning"
    critical = "critical"
    unavailable = "unavailable"


class TemperatureUnit(str, Enum):
    celsius = "celsius"
    fahrenheit = "fahrenheit"


class CurrentTemperature(BaseModel):
    """To-Be current temperature reading response model."""

    location_id: UUID = Field(alias="locationId")
    device_id: UUID | None = Field(default=None, alias="deviceId")
    value: float
    unit: TemperatureUnit
    status: TemperatureStatus
    source: TemperatureSource
    measured_at: datetime = Field(alias="measuredAt")
    description: str | None = None

    model_config = {"populate_by_name": True}

    @field_validator("measured_at", mode="before")
    @classmethod
    def ensure_utc(cls, v: object) -> datetime:
        if isinstance(v, str):
            v = datetime.fromisoformat(v.replace("Z", "+00:00"))
        if isinstance(v, datetime):
            if v.tzinfo is None:
                return v.replace(tzinfo=timezone.utc)
            return v.astimezone(timezone.utc)
        return datetime.now(timezone.utc)


class SourceQueryParam(str, Enum):
    auto = "auto"
    cache = "cache"
    external_api = "external_api"


class DeviceEvent(BaseModel):
    """Device lifecycle event received from the Event Bus."""

    type: str
    device_id: UUID = Field(alias="deviceId")
    timestamp: datetime | None = None

    model_config = {"populate_by_name": True}


class TelemetryDataRecord(BaseModel):
    """Persistent telemetry record matching the ER diagram."""

    id: UUID
    device_id: UUID | None = Field(default=None, alias="deviceId")
    location_id: UUID = Field(alias="locationId")
    legacy_sensor_id: int | None = None
    name: str
    type: str
    legacy_location: str | None = None
    value: float
    unit: str
    status: str
    measured_at: datetime = Field(alias="measuredAt")
    created_at: datetime = Field(alias="createdAt")

    model_config = {"populate_by_name": True}


class ErrorResponse(BaseModel):
    code: str
    message: str
    request_id: str | None = Field(default=None, alias="requestId")

    model_config = {"populate_by_name": True}
