"""Redis-backed cache with sliding TTL — lazy connection + reconnect."""

import json
import logging

from redis.asyncio import Redis

from app.models import CurrentTemperature

logger = logging.getLogger(__name__)

CACHE_PREFIX = "telemetry:"


class CacheService:
    """Sliding-TTL cache for normalized temperature readings.

    Redis connection is created on first use (lazy init) and re-established
    automatically on disconnect via redis-py's connection pool.
    """

    def __init__(self, redis_url: str, ttl_seconds: int = 300) -> None:
        self._redis_url = redis_url
        self._ttl = ttl_seconds
        self._redis: Redis | None = None

    async def _get_redis(self) -> Redis:
        if self._redis is None:
            self._redis = Redis.from_url(self._redis_url, decode_responses=False)
            logger.info("Redis connection established: %s", self._redis_url)
        return self._redis

    async def get(self, location_id: str) -> CurrentTemperature | None:
        redis = await self._get_redis()
        key = CACHE_PREFIX + location_id
        try:
            raw = await redis.get(key)
        except Exception:
            logger.warning("Redis GET failed, reconnecting...", exc_info=True)
            self._redis = None
            return None

        if raw is None:
            return None

        # Sliding TTL: reset expiry on every hit
        try:
            await redis.expire(key, self._ttl)
        except Exception:
            logger.warning("Redis EXPIRE failed, ignoring", exc_info=True)

        data = json.loads(raw)
        return CurrentTemperature.model_validate(data)

    async def set(self, location_id: str, reading: CurrentTemperature) -> None:
        redis = await self._get_redis()
        key = CACHE_PREFIX + location_id
        raw = json.dumps(reading.model_dump(mode="json", by_alias=True)).encode()
        try:
            await redis.setex(key, self._ttl, raw)
        except Exception:
            logger.warning("Redis SETEX failed, reconnecting...", exc_info=True)
            self._redis = None

    async def close(self) -> None:
        if self._redis:
            await self._redis.aclose()
            self._redis = None
