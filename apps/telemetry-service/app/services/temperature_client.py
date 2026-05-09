"""HTTP client for the external Temperature API — pooled connections."""

from collections.abc import Mapping

import httpx

TIMEOUT_S = 5.0


class TemperatureApiClient:
    """Reusable HTTP client with connection pooling."""

    def __init__(self, base_url: str) -> None:
        self._base_url = base_url.rstrip("/")
        self._client = httpx.AsyncClient(timeout=TIMEOUT_S)

    async def fetch_by_location(self, location_id: str, params: Mapping[str, str] | None = None) -> dict:
        url = f"{self._base_url}/temperature"
        resp = await self._client.get(url, params=params)
        resp.raise_for_status()
        return resp.json()

    async def fetch_by_sensor(self, sensor_id: str) -> dict:
        url = f"{self._base_url}/temperature/{sensor_id}"
        resp = await self._client.get(url)
        resp.raise_for_status()
        return resp.json()

    async def close(self) -> None:
        await self._client.aclose()
