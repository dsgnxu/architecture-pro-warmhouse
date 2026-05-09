"""Monitoring Service — To-Be implementation.

Provides temperature readings with Redis caching (sliding TTL),
PostgreSQL Telemetry DB persistence, event bus stubs,
and ?source query param support.
"""

from __future__ import annotations

import logging
from uuid import UUID

from fastapi import FastAPI, HTTPException, Query, Request, Response
from fastapi.responses import JSONResponse

from app.config import settings
from app.models import (
    CurrentTemperature,
    DeviceEvent,
    ErrorResponse,
    SourceQueryParam,
)
from app.services import (
    CacheService,
    MeasurementNormalizer,
    MeasurementStore,
    TemperatureApiClient,
    TemperatureEventPublisher,
    handle_device_event,
)

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(name)s: %(message)s")
logger = logging.getLogger(__name__)

# ---------------------------------------------------------------------------
# Application
# ---------------------------------------------------------------------------

app = FastAPI(
    title="Warmhouse Monitoring Service (To-Be)",
    version="2.0.0",
    description="Returns current temperature by location. Backed by Redis + Telemetry DB.",
)

# ---------------------------------------------------------------------------
# Dependencies (initialised at startup)
# ---------------------------------------------------------------------------

temperature_client = TemperatureApiClient(settings.temperature_api_url)
cache_service = CacheService(settings.redis_url, ttl_seconds=settings.cache_ttl_seconds)
measurement_store = MeasurementStore(settings.database_url)
normalizer = MeasurementNormalizer()
event_publisher = TemperatureEventPublisher()


@app.on_event("startup")
async def startup() -> None:
    await measurement_store.start()
    logger.info("Monitoring Service started (port=%d, cache_ttl=%ds)", settings.port, settings.cache_ttl_seconds)


@app.on_event("shutdown")
async def shutdown() -> None:
    await cache_service.close()
    await measurement_store.stop()
    await event_publisher.close()
    await temperature_client.close()
    logger.info("Monitoring Service shut down")


# ---------------------------------------------------------------------------
# Exception handler — returns {code, message, requestId}
# ---------------------------------------------------------------------------

@app.exception_handler(HTTPException)
async def http_exception_handler(request: Request, exc: HTTPException) -> JSONResponse:
    return JSONResponse(
        status_code=exc.status_code,
        content=ErrorResponse(
            code=_error_code(exc.status_code),
            message=str(exc.detail),
            requestId=request.headers.get("X-Request-Id"),
        ).model_dump(by_alias=True),
    )


@app.exception_handler(Exception)
async def unhandled_exception_handler(request: Request, exc: Exception) -> JSONResponse:
    logger.exception("Unhandled exception for %s %s", request.method, request.url.path)
    return JSONResponse(
        status_code=500,
        content=ErrorResponse(
            code="INTERNAL_ERROR",
            message="Internal server error",
            requestId=request.headers.get("X-Request-Id"),
        ).model_dump(by_alias=True),
    )


def _error_code(status: int) -> str:
    mapping = {
        400: "INVALID_REQUEST",
        404: "NOT_FOUND",
        502: "UPSTREAM_ERROR",
        503: "SERVICE_UNAVAILABLE",
    }
    return mapping.get(status, "INTERNAL_ERROR")


# ---------------------------------------------------------------------------
# Routes
# ---------------------------------------------------------------------------


@app.get("/health")
async def health() -> dict:
    return {"status": "ok", "service": "monitoring-service"}


@app.get("/locations/{location_id}/temperature/current", response_model=CurrentTemperature)
async def get_current_temperature(
    location_id: str,
    response: Response,
    source: SourceQueryParam = Query(default=SourceQueryParam.auto, description="Preferred data source"),
) -> CurrentTemperature:
    """Return current temperature for a location.

    Supports both UUID and legacy string location IDs for backward compatibility.
    ?source=auto | cache | external_api controls the data source.
    """
    return await _resolve_temperature(
        cache_key=f"location:{location_id}",
        location_id=location_id,
        response=response,
        source=source,
        fetch_params={"location": location_id},
    )


@app.post("/events/device")
async def consume_device_event(event: DeviceEvent) -> dict:
    """Ingest a device lifecycle event (DeviceRegistered / DeviceUpdated / DeviceRemoved)."""
    handle_device_event(event)
    return {"status": "accepted"}


# ---------------------------------------------------------------------------
# Core resolution logic
# ---------------------------------------------------------------------------


async def _resolve_temperature(
    cache_key: str,
    location_id: str,
    response: Response,
    source: SourceQueryParam,
    fetch_params: dict | None = None,
    fetch_url_suffix: str | None = None,
) -> CurrentTemperature:
    """Resolve temperature through cache → telemetry DB → external API."""

    # --- source=cache: only cache ---
    if source == SourceQueryParam.cache:
        cached = await cache_service.get(cache_key)
        if cached is None:
            raise HTTPException(status_code=404, detail="No cached data available")
        response.headers["X-Cache"] = "HIT"
        return cached

    # --- source=external_api: skip all caches ---
    if source == SourceQueryParam.external_api:
        return await _fetch_from_api(location_id, response, fetch_params, fetch_url_suffix)

    # --- source=auto: cache → telemetry DB → external API ---
    cached = await cache_service.get(cache_key)
    if cached is not None:
        response.headers["X-Cache"] = "HIT"
        return cached

    # Telemetry DB — only when location_id is a valid UUID
    loc_uuid = _try_uuid(location_id)
    if loc_uuid is not None:
        db_reading = await measurement_store.get_latest(loc_uuid)
        if db_reading is not None:
            await cache_service.set(cache_key, db_reading)
            response.headers["X-Cache"] = "DB"
            return db_reading

    return await _fetch_from_api(location_id, response, fetch_params, fetch_url_suffix)


async def _fetch_from_api(
    location_id: str,
    response: Response,
    params: dict | None = None,
    url_suffix: str | None = None,
) -> CurrentTemperature:
    """Fetch temperature from external API, normalize, cache, persist, and publish."""
    cache_key = f"location:{location_id}" if url_suffix is None else f"sensor:{url_suffix}"

    try:
        if url_suffix:
            payload = await temperature_client.fetch_by_sensor(url_suffix)
        else:
            payload = await temperature_client.fetch_by_location(location_id, params)
    except Exception as exc:
        await event_publisher.publish_sensor_unavailable(location_id, f"Temperature API unavailable: {exc}")
        raise HTTPException(status_code=502, detail="Temperature API is unavailable") from exc

    reading = normalizer.normalize(payload, location_id)

    await cache_service.set(cache_key, reading)

    try:
        await measurement_store.save_measurement(reading)
    except Exception:
        logger.warning("Failed to persist measurement for %s", cache_key, exc_info=True)

    try:
        await event_publisher.publish_temperature_measured(reading)
    except Exception:
        logger.warning("Failed to publish TemperatureMeasured event", exc_info=True)

    response.headers["X-Cache"] = "MISS"
    return reading


def _try_uuid(raw: str) -> UUID | None:
    try:
        return UUID(raw)
    except ValueError:
        return None
