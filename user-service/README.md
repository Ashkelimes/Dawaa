# Dawaa User Service

Spring Boot authentication service running on port 8081.

## Features

- Customer registration
- BCrypt password hashing
- JWT generation with 60-minute expiration
- Seeded pharmacist and administrator accounts
- Shared AOP infrastructure
- MySQL persistence

## Endpoints

- POST /auth/register
- POST /auth/login

## Required environment variables

- DAWAA_USER_DB_URL
- DAWAA_USER_DB_USERNAME
- DAWAA_USER_DB_PASSWORD
- DAWAA_JWT_SECRET
- DAWAA_PHARMACIST_PASSWORD
- DAWAA_ADMIN_PASSWORD

Default database URL:

    jdbc:mysql://localhost:3306/dawaa_user

Default seeded accounts:

- pharmacist@dawaa.local
- admin@dawaa.local

Seeded account passwords require at least 8 characters
and must not exceed 72 UTF-8 bytes.

The JWT secret must match the API Gateway secret.

## Build and test

    mvn -pl user-service -am clean install

Tests use an isolated H2 database.

## Run

    java -jar user-service/target/user-service-0.0.1-SNAPSHOT.jar

Start MySQL and Eureka before running the service.
