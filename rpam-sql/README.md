# RPAM-SQL

Postgres 16: plan accounts for the downstream system.

Database schema for **rpam-plan-service**, managed with Flyway. The service never creates tables itself
(Hibernate / SQLAlchemy only read and write).

- `migrations/V<n>__<name>.sql`: add a new file for every change, never edit an applied one.
- `Dockerfile`: a Flyway image with these migrations.
- `helm/rpam-sql`: a Kubernetes Job that runs the migration. CI deploys it **before** the service.
- Flyway connects as the owner user; the service uses the least-privilege `${app_user}`.

Local: `cd ../local-dev && docker compose up rpam-sql-migrate` (see `../local-dev/docker-compose.yml`).
