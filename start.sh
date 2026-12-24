#!/usr/bin/env bash
# Mac / Linux equivalent of Dawaa.exe.   ./start.sh         start everything
#                                        ./start.sh stop    stop, keeping the data
set -eu
cd "$(dirname "$0")"
compose() { docker compose -f docker-compose.yml -f docker-compose.demo.yml "$@"; }

docker info >/dev/null 2>&1 || { echo "Docker is not running. Start Docker, then run ./start.sh again."; exit 1; }

if [ ! -f .env ]; then
  secret=$(head -c 48 /dev/urandom | base64 | tr -d '\n')
  cat > .env <<ENV
MYSQL_ROOT_PASSWORD=dawaa-demo-root
DB_PASSWORD=dawaa-demo-db
DAWAA_JWT_SECRET=$secret
DAWAA_PHARMACIST_PASSWORD=Pharma-12345
DAWAA_ADMIN_PASSWORD=Admin-12345
GATEWAY_FAILURE_RATE=0.0
ENV
  echo "Created .env with the demo passwords."
fi

if [ "${1:-}" = "stop" ]; then compose down; echo "Stopped. Your data is kept."; exit 0; fi

env_value() { sed -n "s/^$1=//p" .env | tr -d '\r' | head -n 1; }
pharmacist=$(env_value DAWAA_PHARMACIST_PASSWORD)
admin=$(env_value DAWAA_ADMIN_PASSWORD)

echo "Building and starting. The first run downloads and builds everything (several minutes, needs internet)."
if ! compose up -d --build; then
  echo "WARNING: the build failed (no internet?). Trying the images built last time..."
  compose up -d --no-build
fi

echo "Waiting for all services to be ready..."
ready=""
for _ in $(seq 1 60); do
  sleep 5
  apps=$(curl -s -m 5 http://localhost:8761/eureka/apps || true)
  missing=""
  for s in API-GATEWAY USER-SERVICE CATALOG-SERVICE PRESCRIPTION-SERVICE ORDER-SERVICE PAYMENT-GATEWAY; do
    case "$apps" in *"<name>$s</name>"*) ;; *) missing="$missing $s" ;; esac
  done
  [ -n "$missing" ] && continue
  token=$(curl -s -m 5 -X POST http://localhost:3000/api/auth/login -H 'Content-Type: application/json' \
      -d "{\"email\":\"pharmacist@dawaa.local\",\"password\":\"$pharmacist\"}" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p' || true)
  [ -n "$token" ] || continue
  curl -sf -m 5 -o /dev/null -H "Authorization: Bearer $token" http://localhost:3000/api/drugs || continue
  ready=yes; break
done

if [ -z "$ready" ]; then
  compose ps
  compose logs --tail 30 user-service api-gateway catalog-service
  echo "Not ready after 5 minutes. If the log shows a password error, .env does not match the existing database:"
  echo "copy the old .env here, or run 'docker compose down -v' (ERASES local Dawaa data) and start again."
  exit 1
fi

echo "Letting the services find each other (20 seconds)..."
sleep 20
echo
echo "Dawaa is ready:       http://localhost:3000"
echo "Service registry:     http://localhost:8761"
echo "Pharmacist login:     pharmacist@dawaa.local  /  $pharmacist"
echo "Administrator login:  admin@dawaa.local  /  $admin"
echo "Customers register in the app.   Stop with: ./start.sh stop"
