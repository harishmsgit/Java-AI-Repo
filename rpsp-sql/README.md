# RPSP-SQL

Postgres 16 + pgvector: plans, document vectors (1024 dims) and AI chat memory.

Database schema for **rpsp-plan-domain-service**, managed with Flyway. The service never creates tables itself
(Hibernate / SQLAlchemy only read and write).

- `migrations/V<n>__<name>.sql`: add a new file for every change, never edit an applied one.
- `Dockerfile`: a Flyway image with these migrations.
- `helm/rpsp-sql`: a Kubernetes Job that runs the migration. CI deploys it **before** the service.
- Flyway connects as the owner user; the service uses the least-privilege `${app_user}`.

Local: `cd ../local-dev && docker compose up rpsp-sql-migrate` (see `../local-dev/docker-compose.yml`).
