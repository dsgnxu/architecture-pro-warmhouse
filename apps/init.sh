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
  if curl -kfsS --resolve api.warmhouse.local:443:127.0.0.1 https://api.warmhouse.local/health > /dev/null 2>&1; then
    echo "Local HTTPS gateway is ready!"
    break
  fi
  echo "Waiting for local HTTPS gateway to start... ($i/30)"
  sleep 1
done

if ! curl -kfsS --resolve api.warmhouse.local:443:127.0.0.1 https://api.warmhouse.local/health > /dev/null 2>&1; then
  echo "Error: Local HTTPS gateway did not start within the expected time."
  exit 1
fi

echo "All services are up and running!"
echo "The API is available at http://localhost:8080"
echo "The local HTTPS API is available at https://api.warmhouse.local"
echo "The Temperature API is available at http://localhost:8081"
echo ""
echo "If api.warmhouse.local is not resolved, add this line to /etc/hosts:"
echo "127.0.0.1 api.warmhouse.local"
echo ""
echo "To view logs, run: docker compose logs -f"
echo "To stop the services, run: docker compose down"