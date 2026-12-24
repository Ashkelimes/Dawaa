#!/bin/bash
# Runs once, right after 01-create-databases.sql. It creates one MySQL user per service that may use ONLY its own
# database, so for example the order service cannot read the user database. The password comes from the DB_PASSWORD
# environment variable (set in .env), which is why this is a script and not a plain .sql file.
mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE USER IF NOT EXISTS 'user_svc'@'%'         IDENTIFIED BY '${DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'catalog_svc'@'%'      IDENTIFIED BY '${DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'prescription_svc'@'%' IDENTIFIED BY '${DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'order_svc'@'%'        IDENTIFIED BY '${DB_PASSWORD}';

GRANT ALL PRIVILEGES ON dawaa_user.*         TO 'user_svc'@'%';
GRANT ALL PRIVILEGES ON dawaa_catalog.*      TO 'catalog_svc'@'%';
GRANT ALL PRIVILEGES ON dawaa_prescription.* TO 'prescription_svc'@'%';
GRANT ALL PRIVILEGES ON dawaa_order.*        TO 'order_svc'@'%';
FLUSH PRIVILEGES;
SQL