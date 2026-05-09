"""Application configuration from environment variables."""

import os
from dataclasses import dataclass, field


@dataclass
class Settings:
    temperature_api_url: str = field(
        default_factory=lambda: os.getenv("TEMPERATURE_API_URL", "http://temperature-api:8081").rstrip("/")
    )
    redis_url: str = field(
        default_factory=lambda: os.getenv("REDIS_URL", "redis://telemetry-redis:6379/0")
    )
    database_url: str = field(
        default_factory=lambda: os.getenv("DATABASE_URL", "postgresql://postgres:postgres@telemetry-db:5432/telemetry_db")
    )
    cache_ttl_seconds: int = field(
        default_factory=lambda: int(os.getenv("TELEMETRY_CACHE_TTL_SECONDS", "300"))
    )
    port: int = field(
        default_factory=lambda: int(os.getenv("PORT", "8082"))
    )
    event_bus_url: str = field(
        default_factory=lambda: os.getenv("EVENT_BUS_URL", "")
    )


settings = Settings()
