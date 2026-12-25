# Running Dawaa with Docker

One command starts the whole system: MySQL, Eureka, the API Gateway, the user, catalog, prescription and order
services, the payment mock and the web app.

## Demo: one click (Dawaa.exe)

The demo PC needs **only Docker Desktop**. Double-click `Dawaa.exe` in the repository root: it starts Docker if needed,
builds everything inside Docker, waits until the services can reach each other, and opens http://localhost:3000.

- **Run it once on the demo PC while you have internet.** The first run downloads and builds everything. Later runs
  reuse what was built.
- Staff logins: `pharmacist@dawaa.local` / `Pharma-12345`, `admin@dawaa.local` / `Admin-12345`.
  These apply when the exe creates `.env`; an existing `.env` is left as it is.
- Stop: type `S` in its window, or run `Dawaa.exe stop`. Data is kept. For an empty database before the demo:
  `docker compose down -v`.
- Keep the exe inside the repository folder. If it is missing (the submitted archive does not include it), or after editing
  `launcher/DawaaLauncher.cs`, run `launcher\build.bat` to create it.

## What starts

| Container | Port on your PC | What it is |
|---|---|---|
| `frontend` | 3000 | The web app (nginx). **Open http://localhost:3000** |
| `api-gateway` | 8080 | Single entry point; checks the JWT |
| `eureka-server` | 8761 | Service registry dashboard: http://localhost:8761 |
| `user-service` | 8081 | Register, login, seeded staff accounts |
| `catalog-service` | 8082 | Drugs and stock |
| `prescription-service` | 8083 | Prescriptions and their audit log |
| `order-service` | 8084 | Cart, checkout, orders and their audit log |
| `payment-gateway` | 8085 | Mock payment gateway |
| `mysql` | 3307 | One MySQL server with four databases (3307, so it does not clash with a local MySQL on 3306) |

## First start (PowerShell, from the repository root)

```
mvn clean package -DskipTests
cd frontend
npm install
npm run build
cd ..
Copy-Item .env.example .env
```
Now open `.env` and change the values. The JWT secret must be Base64 text, so generate it with this PowerShell command and paste the result after `DAWAA_JWT_SECRET=` (no quotes, no spaces):
```
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```
For the other passwords use only letters, digits, `-` and `_`. Then:
```
docker compose up --build
```
The first start takes a few minutes. Wait until the logs calm down, then open http://localhost:3000.

- Customers register in the app (password of 8 or more characters).
- Staff log in with `pharmacist@dawaa.local` (password `DAWAA_PHARMACIST_PASSWORD`) and `admin@dawaa.local` (password `DAWAA_ADMIN_PASSWORD`).
- Docker Desktop needs about 6 GB of memory for the nine containers.

## Everyday commands

| Task | Command |
|---|---|
| Start in the background | `docker compose up -d` |
| Stop (keep the data) | `docker compose down` |
| Stop and delete all data (databases and uploads) | `docker compose down -v` |
| See the log of one service | `docker compose logs -f order-service` |
| See which containers run | `docker compose ps` |
| After changing Java code | `mvn clean package -DskipTests`, then `docker compose up --build -d order-service` |
| After changing the frontend | `cd frontend`, `npm run build`, `cd ..`, then `docker compose up --build -d frontend` |
| Open a MySQL shell | `docker compose exec mysql mysql -uroot -p` |

The SQL helpers for the test checklist are in `docs/sql/test-helpers.sql`.

## Settings used by the test checklist

Environment variables go into the `environment:` block of the service in `docker-compose.yml`; then run `docker compose up -d <service>`.

| Test | Change |
|---|---|
| Payment fails (NFR-06) | In `.env` set `GATEWAY_FAILURE_RATE=1.0` (or 0.5), then `docker compose up -d payment-gateway` |
| Switch off the prescription rule | order-service: `DAWAA_REGULATION_PRESCRIPTION_ENABLED: "false"` |
| Switch off the dispensing limit | order-service: `DAWAA_REGULATION_DISPENSING_LIMIT_ENABLED: "false"` |
| Switch off compliance auditing | order-service: `DAWAA_REGULATION_COMPLIANCE_AUDIT_ENABLED: "false"` |
| Slow-method log (NFR-08) | any service: `DAWAA_PERFORMANCE_THRESHOLD_MS: "1"` |

## How it works (the parts that are not in the labs)

- **Dockerfile:** `docker/Dockerfile` is the Lab 10 recipe (Java 17 base image, copy the jar, `java -jar`). Instead of seven copies, one file is used for every service; `SERVICE` is a build argument that picks the module's jar. That is why `mvn clean package` must run first (same rule as Lab 10).
- **docker-compose.yml:** describes all containers in one file. Containers reach each other by service name on a private network (for example the gateway reaches `eureka-server` and `mysql`), so no IP addresses are written anywhere.
- **Settings without code changes:** Spring Boot lets an environment variable replace a property, e.g. `SPRING_DATASOURCE_URL` replaces `spring.datasource.url`, and `DB_USER` / `DB_PASSWORD` fill the placeholders of the catalog, prescription and order services. The user service has its own names (`DAWAA_USER_DB_URL`, ...).
- **MySQL:** `docker/mysql/` holds the start-up scripts. The official MySQL image runs every `.sql` and `.sh` file in `/docker-entrypoint-initdb.d`, once, on an empty data volume: `01-create-databases.sql` creates the four databases, `02-create-users.sh` creates one user per service that can use only its own database (the order service cannot read the user database). The tables are created by the services themselves (`ddl-auto=update`). To run the scripts again, delete the data with `docker compose down -v`.
- **Start order:** the services wait until MySQL answers over the network (`healthcheck`) and until the Eureka container has started. `restart: on-failure` retries a service that started too early.
- **Eureka:** each service registers with its container IP (`EUREKA_INSTANCE_PREFER_IP_ADDRESS`), because the default (the container's host name) may not be reachable from other containers.
- **Web app:** `npm run build` makes static files in `frontend/dist` (`frontend/.env.production` turns mock mode off). nginx serves them and forwards `/api/...` to the gateway, the same job the Vite proxy does during development.
- **Uploads:** prescription images are stored in the `prescription-uploads` volume, so they survive a restart.

## Troubleshooting

| Problem | Cause and fix |
|---|---|
| `Set DB_PASSWORD in .env` (or another variable) | The variable is missing in `.env`. Copy it from `.env.example`. |
| `COPY failed: no source files` for a service | The jar is missing. Run `mvn clean package -DskipTests` in the repository root. |
| `COPY failed` for the frontend | `frontend/dist` is missing. Run `npm run build` in `frontend`. |
| The web app shows "mock data" | The build used mock mode. Make sure `frontend/.env.production` exists, rebuild, and rebuild the image. |
| `user-service` and `api-gateway` restart with `Illegal base64 character` | `DAWAA_JWT_SECRET` in `.env` is not valid Base64 (for example it contains hyphens). Generate one with the command above, then `docker compose up -d`. |
| A service keeps restarting | `docker compose logs <service>`. Usually a wrong password in `.env` after changing it: run `docker compose down -v` and start again. |
| `port is already allocated` | Another program uses that port (often 8080). Stop it, or change the left number of the port mapping. |
| Login works but pages show errors | Wait a minute: services need time to register in Eureka. Check http://localhost:8761. |

If something else fails, read the output of `docker compose logs <service>` first: the first error line usually names the cause.