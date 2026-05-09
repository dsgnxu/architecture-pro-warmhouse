# Smart Home Sensor Management API — Microservice Migration

## Архитектура

```
┌──────────────┐     ┌──────────────────┐     ┌──────────────────┐
│  Monolith    │────▶│  Device Service   │     │  Telemetry Svc   │
│  (Go / Gin)  │     │  (Java / Javalin) │     │  (Python/FastAPI) │
│  :8080       │◀────│  :8083            │     │  :8082            │
│              │     └────────┬─────────┘     └────────┬─────────┘
│  sensors     │              │                        │
│  (PostgreSQL)│     ┌───────┴────────┐      ┌────────┴─────────┐
│              │     │ Device DB      │      │  Redis           │
│              │     │ (PostgreSQL)   │      │  (sliding TTL)   │
│              │     └────────────────┘      ├──────────────────┤
│              │                             │  Telemetry DB    │
│              │     ┌──────────────────┐     │  (PostgreSQL)    │
│              │────▶│ Temperature API  │◀────│                  │
│              │     │ (Go / stub)      │     └──────────────────┘
│              │     │ :8081            │
└──────────────┘     └──────────────────┘
```

## Микросервисы

| Сервис | Язык | Стек | БД | Роль |
|---|---|---|---|---|
| **app** (монолит) | Go | Gin + pgx | PostgreSQL (`sensors`) | Основное API, CRUD сенсоров |
| **temperature-api** | Go | net/http | — | Заглушка температуры (рандом) |
| **telemetry-service** | Python | FastAPI + asyncpg + redis | Telemetry DB + Redis | Кеширование + история температуры |
| **device-service** | Java | Javalin + HikariCP + JDBC | Device DB (PostgreSQL) | Управление устройствами (To-Be) |

## Стратегия миграции

Функциональность **постепенно** переносится из монолита в микросервисы:

1. **Telemetry** — монолит больше не хранит температуру, все запросы идут через telemetry-service
2. **Devices** — монолит читает данные устройств через device-service (GET /devices). CRUD сенсоров пока остаётся в монолите
3. **Температурное API** — монолит для реальных данных ходит в telemetry-service
4. **События** — заложена шина событий (Event Publisher/Consumer stubs), готовая к подключению Kafka/RabbitMQ

## Запуск

### Docker Compose (рекомендуется)

```bash
./init.sh
```

Скрипт соберёт все сервисы, дождётся их готовности и покажет информацию.

### Вручную

```bash
docker compose up --build -d
```

### Доступ к сервисам

| Сервис | URL |
|---|---|
| Smart Home API (монолит) | http://localhost:8080 |
| Temperature API (заглушка) | http://localhost:8081 |
| Monitoring Service | http://localhost:8082 |
| Device Management Service | http://localhost:8083 |

## API

### Монолит (smart_home) — http://localhost:8080/api/v1

- `GET /sensors` — список сенсоров (с реальной температурой из telemetry-service)
- `GET /sensors/:id` — сенсор по ID
- `POST /sensors` — создать сенсор
- `PUT /sensors/:id` — обновить сенсор
- `DELETE /sensors/:id` — удалить сенсор
- `PATCH /sensors/:id/value` — обновить показания
- `GET /sensors/temperature/:location` — температура по локации
- `GET /devices` — список устройств (через device-service)
- `GET /devices/:id` — устройство по ID (через device-service)

### Device Service — http://localhost:8083

- `GET /health` — liveness
- `GET /devices` — все устройства
- `GET /devices/{deviceId}` — устройство по UUID
- `PATCH /devices/{deviceId}/state` — обновить состояние (status, placement, firmwareVersion, lastSeenAt)
- `GET /device-types` — типы устройств (справочник)

### Monitoring Service — http://localhost:8082

- `GET /health` — liveness
- `GET /locations/{locationId}/temperature/current?source=auto|cache|external_api`
- `GET /sensors/{sensorId}/temperature/current` (legacy, для монолита)
- `POST /events/device` — приём DeviceRegistered / DeviceUpdated / DeviceRemoved

### Temperature API (stub) — http://localhost:8081

- `GET /health`
- `GET /temperature?location=...`

## Postman

Для ручного тестирования импортируйте `smarthome-api.postman_collection.json` в Postman.
