#!/bin/bash

# Exit on any error
set -e

cd "$(dirname "$0")"

echo "Starting the Smart Home Sensor API..."
echo "Building and starting containers..."
docker compose up --build -d

echo "Waiting for services to be ready..."

# Wait for PostgreSQL to be ready
for i in {1..30}; do
  if docker exec smarthome-postgres pg_isready -U postgres -d smarthome > /dev/null 2>&1; then
    echo "PostgreSQL is ready!"
    break
  fi
  echo "Waiting for PostgreSQL to start... ($i/30)"
  sleep 1
done

# Check if PostgreSQL is ready
if ! docker exec smarthome-postgres pg_isready -U postgres -d smarthome > /dev/null 2>&1; then
  echo "Error: PostgreSQL did not start within the expected time."
  exit 1
fi

for i in {1..30}; do
  if curl -fsS http://localhost:8081/health > /dev/null 2>&1; then
    echo "Temperature API is ready!"
    break
  fi
  echo "Waiting for Temperature API to start... ($i/30)"
  sleep 1
done

if ! curl -fsS http://localhost:8081/health > /dev/null 2>&1; then
  echo "Error: Temperature API did not start within the expected time."
  exit 1
fi

for i in {1..30}; do
  if curl -fsS http://localhost:8082/health > /dev/null 2>&1; then
    echo "Telemetry Service is ready!"
    break
  fi
  echo "Waiting for Telemetry Service to start... ($i/30)"
  sleep 1
done

if ! curl -fsS http://localhost:8082/health > /dev/null 2>&1; then
  echo "Error: Telemetry Service did not start within the expected time."
  exit 1
fi

for i in {1..30}; do
  if curl -fsS http://localhost:8080/health > /dev/null 2>&1; then
    echo "Smart Home API is ready!"
    break
  fi
  echo "Waiting for Smart Home API to start... ($i/30)"
  sleep 1
done

if ! curl -fsS http://localhost:8080/health > /dev/null 2>&1; then
  echo "Error: Smart Home API did not start within the expected time."
  exit 1
fi

for i in {1..30}; do
  if curl -fsS http://localhost:8083/health > /dev/null 2>&1; then
    echo "Device Service is ready!"
    break
  fi
  echo "Waiting for Device Service to start... ($i/30)"
  sleep 1
done

if ! curl -fsS http://localhost:8083/health > /dev/null 2>&1; then
  echo "Error: Device Service did not start within the expected time."
  exit 1
fi

echo "All services are up and running!"
echo "The API is available at http://localhost:8080"
echo "The Temperature API is available at http://localhost:8081"
echo "The Telemetry Service is available at http://localhost:8082"
echo "The Device Service is available at http://localhost:8083"
echo ""
echo "To view logs, run: docker compose logs -f"
echo "To stop the services, run: docker compose down"