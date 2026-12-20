# Migration image: runs Flyway once against this service's database (Kubernetes Job / Helm hook).
FROM flyway/flyway:11
COPY migrations /flyway/sql
ENTRYPOINT ["flyway", "-connectRetries=10", "migrate"]
