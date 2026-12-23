# Dawaa API Gateway

Reactive Spring Cloud Gateway running on port 8080.

## Features

- Eureka-based service discovery and routing
- HS256 JWT signature and claims validation
- 60-minute token expiration enforcement
- Trusted X-User-Id and X-User-Role forwarding
- Removal of caller-supplied identity headers
- CORS for the React frontend
- Preservation of X-Aspect-Trace response headers

## Environment variables

- DAWAA_JWT_SECRET: same Base64-encoded secret used by User Service
- EUREKA_URL: defaults to http://localhost:8761/eureka/
- DAWAA_FRONTEND_ORIGIN: defaults to http://localhost:5173

## Routes

- /auth/register and /auth/login
- /drugs and drug management endpoints
- /prescriptions and supported prescription operations
- /cart, /checkout and /orders/mine
- /audit/prescriptions
- /audit/orders

The two audit routes are forwarded to /audit in their respective services.

Stock reservations, prescription coverage, dispensing history and
payment endpoints are internal service-to-service operations.

## Security

Registration, login and catalog browsing are public.
Protected endpoints require a valid Bearer token.

Downstream services trust the identity headers supplied by the gateway.
Their internal ports must not be exposed to untrusted clients.

## Build and test

    mvn -pl api-gateway -am clean package

## Run

    java -jar api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar

Start Eureka and the required downstream services first.
