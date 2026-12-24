-- Runs once, when the MySQL container starts with an empty data volume.
-- One database per service: each service owns its data (requirements, section 6).
CREATE DATABASE IF NOT EXISTS dawaa_user         CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS dawaa_catalog      CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS dawaa_prescription CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS dawaa_order        CHARACTER SET utf8mb4;
-- Tables are created by each service at start-up (spring.jpa.hibernate.ddl-auto=update).
-- Seed data also comes from the services: the drugs from the catalog service, the staff accounts from the user service.