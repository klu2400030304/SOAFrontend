-- =====================================================================
-- CertiVerify PS028 - create all PostgreSQL databases
--
-- How to run (pick one):
--   pgAdmin : connect to your server, open Query Tool on the "postgres"
--             database, paste this file, press F5 (Execute script).
--   psql    : psql -U postgres -f database/create-databases.sql
--
-- Tables are created automatically by each service on its first start
-- (spring.jpa.hibernate.ddl-auto=update). You only create the databases.
-- If a database already exists, PostgreSQL shows an error for that line;
-- that is safe to ignore.
-- =====================================================================

-- Main databases (one per microservice)
CREATE DATABASE certiverify_auth;          -- Auth Service (8081): users, roles, account status
CREATE DATABASE certiverify_application;   -- Application Service (8082): certificate applications
CREATE DATABASE certiverify_certificate;   -- Certificate Service (8083): issued + signed certificates
CREATE DATABASE certiverify_verification;  -- Verification Service (8084): trusted copies, public keys, verification log

-- Test databases (used only by "mvnw test"; data is cleaned by the tests)
CREATE DATABASE certiverify_auth_test;
CREATE DATABASE certiverify_application_test;
CREATE DATABASE certiverify_certificate_test;
CREATE DATABASE certiverify_verification_test;
