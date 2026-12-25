# Dawaa: Online Pharmacy

Dawaa ("medicine" in Arabic) is an online pharmacy built with **service-oriented** and **aspect-oriented**
development on the Spring Framework (CSE447 & CSE434, Ain Shams University).

Customers buy medicines, pharmacists review prescriptions, and administrators manage the catalog and read the
compliance audit log. The pharmacy regulations (who may do what, which drugs need a prescription, how much of a
controlled drug a patient may buy, what must be recorded) are each written **once**, as an aspect.

![Architecture](docs/diagrams/architecture.png)

## Run it

You only need **[Docker Desktop](https://www.docker.com/products/docker-desktop/)** (or Docker Engine with Compose),
about 6 GB of free memory for Docker, and these free ports: 3000, 3307, 8080-8085, 8761.
No Java, Maven, Node or MySQL installation is needed.

Get the code:

```
git clone https://github.com/Ashkelimes/Dawaa.git
cd Dawaa
```

(or **Code > Download ZIP** on GitHub and unzip it). If you received the project as a `.7z` or zip archive, extract it and
open the `Dawaa` folder.

**Windows, submitted archive only:** the archive does not include `Dawaa.exe`, because file-sharing services may block programs.
Double-click `launcher\build.bat` once to create it in the `Dawaa` folder. It uses the C# compiler that comes with Windows,
so nothing needs to be installed.

| System | Start | Stop |
|---|---|---|
| Windows | double-click `Dawaa.exe` (if it is missing, run `launcher\build.bat` first) | type `S` in its window, or `Dawaa.exe stop` |
| Mac / Linux | `bash start.sh` | `bash start.sh stop` |

Then open **http://localhost:3000**. The Windows launcher opens it for you.

- **The first start needs internet and takes several minutes**: it downloads the base images and builds everything
  inside Docker. Later starts take about one to two minutes. Do the first start *before* a presentation.
- Windows may show "Windows protected your PC" because `Dawaa.exe` is not signed. Choose **More info > Run anyway**,
  or build it yourself with `launcher\build.bat`.
- Keep `Dawaa.exe` inside the project folder.

### Logins

| Role | Email | Password |
|---|---|---|
| Pharmacist | `pharmacist@dawaa.local` | `Pharma-12345` |
| Administrator | `admin@dawaa.local` | `Admin-12345` |
| Customer | register in the app | 8 or more characters |

These are local demo passwords, written to `.env` on the first start. Do not use them anywhere real.

## A five-minute demo

Every action shows **aspect labels** such as `Prescription: blocked`, so you can see which aspects ran.

1. **Customer:** register, open **Catalog**, add *Panadol*, check out. The labels show role, prescription, limit,
   retry and audit.
2. Add *Augmentin*: refused with `NO_PRESCRIPTION`.
3. Open **Prescriptions** and upload any JPG, PNG or PDF.
4. **Pharmacist:** open **Pending prescriptions**, view the image, tick *Augmentin* and *Tramadol*, choose a date,
   approve.
5. **Customer:** *Augmentin* can now be bought. Buy 15 *Tramadol*, then try 10 more: refused with `LIMIT_REACHED`
   (20 per 30 days).
6. **Admin:** open **Audit log**. The approval and each dispensing are listed.
7. **Payment failure:** set `GATEWAY_FAILURE_RATE=1.0` in `.env`, start Dawaa again, and check out. The payment is
   retried 3 times and the reserved stock is released. Set it back to `0.0` and start again.

## The aspects

| Order | Aspect | Advice | What it does |
|---|---|---|---|
| 0 | PerformanceMonitor | around | times every service method, logs slow ones |
| 1 | RoleAuthorization | before | stops callers without the required role |
| 2 | Prescription | before | requires an approved prescription for restricted drugs |
| 3 | DispensingLimit | before | limits controlled drugs per 30 days |
| 4 | PaymentRetry | around | retries a failed charge with a doubling delay |
| 6 | StockCompensation | after throwing | releases reserved stock when checkout fails |
| 8 | ComplianceAudit | after returning | appends an audit record |

A lower order number wraps a higher one. Spring's transaction advice sits at order 7, so the audit record is written
inside the checkout transaction. Each aspect can be switched off by configuration, for example
`DAWAA_REGULATION_DISPENSING_LIMIT_ENABLED: "false"` for the Order Service (see [docker/README.md](docker/README.md)).

## Project layout

| Folder | Contents |
|---|---|
| `dawaa-common` | custom annotations, shared aspects, aspect trace, audit record |
| `user-service`, `catalog-service`, `prescription-service`, `order-service` | the business services |
| `api-gateway`, `eureka-server` | single entry point and service registry |
| `payment-gateway-mock` | payment system that can be told to fail |
| `frontend` | React web app |
| `docker`, `docker-compose*.yml`, `launcher`, `start.sh` | running the system |
| `docs` | technical report, requirements, diagrams |
| `contracts` | the REST API agreed between services |

## Documentation

- [Technical report](docs/Dawaa_Technical_Report.pdf)
- [System requirements](docs/Dawaa_System_Requirements.pdf)
- [API contracts](contracts/api-contracts.md)
- [Docker details and test settings](docker/README.md)

## Development

Run the tests with JDK 17 or later and Maven:

```
mvn clean test
```

For the frontend alone (mock data, no backend): `cd frontend`, `npm install`, `npm run dev`.

## Troubleshooting

| Problem | Fix |
|---|---|
| "Docker is not installed" or not starting | install Docker Desktop, start it once, then run Dawaa again |
| `port is already allocated` | close the program using that port (often 8080 or 3000) |
| Password error after copying an old or new `.env` | the database keeps the first passwords: restore the old `.env`, or `docker compose down -v` (**erases local data**) |
| A service keeps restarting | `docker compose logs <service>` |

Empty database before a presentation: `docker compose down -v`, then start again.

## Team

| Member | Part |
|---|---|
| Omar Ahmad Ebrahim | platform: shared aspects, Eureka, API Gateway, User Service |
| Islam Elsaid Abdelrahman | Catalog Service and Prescription Service |
| Belal Anas | Order Service, payment gateway mock and order aspects |
| Youssef Mounir Shawky | web app and Docker setup |

Supervised by Dr. Wafaa Samy and Eng. Mariam Saied.
